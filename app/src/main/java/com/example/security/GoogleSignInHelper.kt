package com.example.security

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "FlashMindAuth"

data class GoogleSignInErrorGuidance(
    val message: String,
    val showAddGoogleAccountAction: Boolean = false,
    val isCancellation: Boolean = false
)

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser?) : GoogleSignInOutcome
    data class Cancelled(val guidance: GoogleSignInErrorGuidance) : GoogleSignInOutcome
    data class Failure(val guidance: GoogleSignInErrorGuidance) : GoogleSignInOutcome
}

object GoogleSignInHelper {

    /**
     * Checks Google Play Services availability safely before invoking Credential Manager.
     * Returns null when ready, or a friendly guidance message if unavailable/outdated.
     */
    suspend fun checkPlayServicesReady(activity: Activity): GoogleSignInErrorGuidance? {
        return runCatching {
            val apiAvailability = GoogleApiAvailability.getInstance()
            val status = apiAvailability.isGooglePlayServicesAvailable(activity)
            if (status == ConnectionResult.SUCCESS) {
                null
            } else {
                val errorName = apiAvailability.getErrorString(status)
                if (apiAvailability.isUserResolvableError(status)) {
                    withContext(Dispatchers.Main) {
                        runCatching {
                            apiAvailability.getErrorDialog(activity, status, 9001)?.show()
                        }
                    }
                    GoogleSignInErrorGuidance(
                        message = "Google Play Services needs attention ($errorName). Please update/enable Google Play Services and tap Continue with Google again.",
                        showAddGoogleAccountAction = false,
                        isCancellation = false
                    )
                } else {
                    GoogleSignInErrorGuidance(
                        message = "Google Play Services is unavailable on this device ($errorName). You can still explore all local features using Explore as Guest.",
                        showAddGoogleAccountAction = false,
                        isCancellation = false
                    )
                }
            }
        }.getOrNull()
    }

    /**
     * Resilient Credential Manager Google Sign-In flow:
     * 1. Pre-validates Google Play Services.
     * 2. Tries primary single-option GetSignInWithGoogleOption request.
     * 3. On provider/no-credential/interrupted errors, clears stale credential state and
     *    retries with separate single-option GetGoogleIdOption(filterByAuthorizedAccounts = false),
     *    then filterByAuthorizedAccounts = true if needed.
     * 4. Exchanges the Google ID token with Firebase Auth and classifies any error cleanly.
     */
    suspend fun signInWithGoogle(
        activity: Activity,
        credentialManager: CredentialManager,
        serverClientId: String,
        preferSilentAuthorizedFirst: Boolean = false
    ): GoogleSignInOutcome {
        val playServicesIssue = checkPlayServicesReady(activity)
        if (playServicesIssue != null) {
            return GoogleSignInOutcome.Failure(playServicesIssue)
        }

        return try {
            var credential = if (preferSilentAuthorizedFirst) {
                runCatching {
                    val silentOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(true)
                        .setServerClientId(serverClientId)
                        .setAutoSelectEnabled(true)
                        .build()
                    val silentRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(silentOption)
                        .build()
                    credentialManager.getCredential(activity, silentRequest).credential
                }.getOrNull()
            } else {
                null
            }

            if (credential == null) {
                credential = requestGoogleCredentialWithFallback(
                    activity = activity,
                    credentialManager = credentialManager,
                    serverClientId = serverClientId
                )
            }

            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val user = authResult.user ?: runCatching { Firebase.auth.currentUser }.getOrNull()
                GoogleSignInOutcome.Success(user)
            } else {
                GoogleSignInOutcome.Failure(
                    GoogleSignInErrorGuidance(
                        message = "Unexpected Google credential response. Please try again or add your Google account in Settings.",
                        showAddGoogleAccountAction = true
                    )
                )
            }
        } catch (cancelled: GetCredentialCancellationException) {
            Log.w(TAG, "Credential Manager cancelled/dismissed: ${cancelled.message}", cancelled)
            GoogleSignInOutcome.Cancelled(classifyError(cancelled))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Log.e(TAG, "Google Sign-In failed: ${t::class.java.simpleName} - ${t.message}", t)
            GoogleSignInOutcome.Failure(classifyError(t))
        }
    }

    private suspend fun requestGoogleCredentialWithFallback(
        activity: Activity,
        credentialManager: CredentialManager,
        serverClientId: String
    ) = try {
        val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = serverClientId).build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(primaryOption)
            .build()
        credentialManager.getCredential(activity, primaryRequest).credential
    } catch (primaryErr: Throwable) {
        if (primaryErr is CancellationException || primaryErr is GetCredentialCancellationException) {
            throw primaryErr
        }
        val shouldRetryWithGoogleId = primaryErr is NoCredentialException ||
            primaryErr is GetCredentialUnsupportedException ||
            primaryErr is GetCredentialProviderConfigurationException ||
            primaryErr is GetCredentialInterruptedException ||
            primaryErr is GetCredentialCustomException ||
            primaryErr is GetCredentialUnknownException

        if (!shouldRetryWithGoogleId) {
            throw primaryErr
        }

        Log.w(
            TAG,
            "Primary GetSignInWithGoogleOption failed (${primaryErr::class.java.simpleName}); retrying with GetGoogleIdOption",
            primaryErr
        )
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }

        try {
            val allAccountsOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(false)
                .build()
            val allAccountsRequest = GetCredentialRequest.Builder()
                .addCredentialOption(allAccountsOption)
                .build()
            credentialManager.getCredential(activity, allAccountsRequest).credential
        } catch (secondaryErr: Throwable) {
            if (secondaryErr is CancellationException || secondaryErr is GetCredentialCancellationException) {
                throw secondaryErr
            }
            if (secondaryErr is NoCredentialException) {
                val authorizedOnlyOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(serverClientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val authorizedOnlyRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(authorizedOnlyOption)
                    .build()
                credentialManager.getCredential(activity, authorizedOnlyRequest).credential
            } else {
                throw secondaryErr
            }
        }
    }

    fun classifyError(throwable: Throwable): GoogleSignInErrorGuidance {
        val rawMsg = throwable.localizedMessage.orEmpty()
        val upper = rawMsg.uppercase()
        return when {
            throwable is GetCredentialCancellationException -> GoogleSignInErrorGuidance(
                message = "Google sign-in popup was cancelled or closed. Tap Continue with Google to retry (check Google Play Services & internet if it closes automatically), or tap Explore as Guest.",
                showAddGoogleAccountAction = false,
                isCancellation = true
            )

            throwable is NoCredentialException || upper.contains("NO CREDENTIAL") -> GoogleSignInErrorGuidance(
                message = "No active Google account credential was returned. Make sure at least one Google account is signed in on this phone, Google Play Services is enabled, and if this is a non-owner account check OAuth Consent Screen access.",
                showAddGoogleAccountAction = true
            )

            throwable is GetCredentialProviderConfigurationException ||
                throwable is GetCredentialUnsupportedException ||
                upper.contains("PROVIDER CONFIGURATION") ||
                upper.contains("UNSUPPORTED") -> GoogleSignInErrorGuidance(
                message = "Google Credential Provider is unavailable or outdated on this device. Update Google Play Services & Chrome, add a Google account in Settings, or use Explore as Guest.",
                showAddGoogleAccountAction = true
            )

            throwable is GetCredentialInterruptedException -> GoogleSignInErrorGuidance(
                message = "Google Sign-In was interrupted. Please tap Continue with Google again.",
                showAddGoogleAccountAction = false
            )

            throwable is FirebaseNetworkException ||
                upper.contains("NETWORK") ||
                upper.contains("TIMEOUT") ||
                upper.contains("UNABLE TO RESOLVE HOST") -> GoogleSignInErrorGuidance(
                message = "Network issue while connecting to Google Auth. Check your mobile data or Wi-Fi and try again.",
                showAddGoogleAccountAction = false
            )

            throwable is FirebaseAuthException -> GoogleSignInErrorGuidance(
                message = "Firebase Google login rejected (${throwable.errorCode}): check internet, device date/time, and Firebase SHA-1 / OAuth configuration.",
                showAddGoogleAccountAction = false
            )

            upper.contains("10:") || upper.contains("DEVELOPER_ERROR") -> GoogleSignInErrorGuidance(
                message = "Google OAuth configuration error (10 / SHA-1 mismatch). Re-download the latest signed APK from GitHub or use Explore as Guest.",
                showAddGoogleAccountAction = false
            )

            upper.contains("12500") || upper.contains("12501") || upper.contains("ACCESS_DENIED") -> GoogleSignInErrorGuidance(
                message = "Google blocked sign-in (Consent / Play Services error). Check Google Play Services, or ensure this Gmail is allowed in Google Cloud OAuth Consent Screen.",
                showAddGoogleAccountAction = true
            )

            else -> GoogleSignInErrorGuidance(
                message = rawMsg.ifBlank {
                    "Google Sign-In failed (${throwable::class.java.simpleName}). Check Google Play Services & internet, or try Explore as Guest."
                },
                showAddGoogleAccountAction = false
            )
        }
    }

    fun openAddGoogleAccountSettings(context: Context): Boolean {
        val intents = listOf(
            Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.ACTION_SYNC_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        for (intent in intents) {
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }
}
