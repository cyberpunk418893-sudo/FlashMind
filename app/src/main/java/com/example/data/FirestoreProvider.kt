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

    fun getDb(context: Context): FirebaseFirestore {
        val appCtx = context.applicationContext ?: context
        runCatching {
            if (com.google.firebase.FirebaseApp.getApps(appCtx).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(appCtx)
            }
        }
        val dbId = runCatching { appCtx.getString(R.string.firestore_database_id) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
        val db = if (dbId != null) {
            runCatching { FirebaseFirestore.getInstance(dbId) }
                .getOrElse { FirebaseFirestore.getInstance() }
        } else {
            FirebaseFirestore.getInstance()
        }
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
}
