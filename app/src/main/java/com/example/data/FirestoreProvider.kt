package com.example.data

import android.content.Context
import com.example.R
import com.example.util.DevicePerformanceProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

/**
 * Provides the singleton Firestore instance configured with a bounded persistent disk cache
 * (24 MB on 4 GB / low-RAM devices, 48 MB otherwise) so Firestore never bloats memory/storage.
 */
object FirestoreProvider {

    @Volatile
    private var configuredDbId: String? = null

    fun isFirebaseInitialized(context: Context): Boolean {
        val appCtx = context.applicationContext ?: context
        return runCatching {
            if (com.google.firebase.FirebaseApp.getApps(appCtx).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(appCtx)
            }
            com.google.firebase.FirebaseApp.getApps(appCtx).isNotEmpty()
        }.getOrDefault(false)
    }

    fun getDbOrNull(context: Context): FirebaseFirestore? {
        val appCtx = context.applicationContext ?: context
        if (!isFirebaseInitialized(appCtx)) {
            return null
        }
        val dbId = runCatching { appCtx.getString(R.string.firestore_database_id) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
        val db = runCatching {
            if (dbId != null) {
                runCatching { FirebaseFirestore.getInstance(dbId) }
                    .getOrElse { FirebaseFirestore.getInstance() }
            } else {
                FirebaseFirestore.getInstance()
            }
        }.getOrNull() ?: return null

        val cacheKey = dbId ?: "(default)"
        if (configuredDbId != cacheKey) {
            synchronized(this) {
                if (configuredDbId != cacheKey) {
                    val cacheBytes = if (DevicePerformanceProfile.isLowRamTier(appCtx)) {
                        24L * 1024L * 1024L
                    } else {
                        48L * 1024L * 1024L
                    }
                    runCatching {
                        val settings = FirebaseFirestoreSettings.Builder(db.firestoreSettings)
                            .setLocalCacheSettings(
                                PersistentCacheSettings.newBuilder()
                                    .setSizeBytes(cacheBytes)
                                    .build()
                            )
                            .build()
                        db.firestoreSettings = settings
                    }
                    configuredDbId = cacheKey
                }
            }
        }
        return db
    }

    fun getDb(context: Context): FirebaseFirestore {
        return getDbOrNull(context)
            ?: throw IllegalStateException("Firebase is not initialized (app/google-services.json missing).")
    }
}
