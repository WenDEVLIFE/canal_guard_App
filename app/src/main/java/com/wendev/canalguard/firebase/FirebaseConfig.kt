package com.wendev.canalguard.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.wendev.canalguard.BuildConfig

object FirebaseConfig {
    fun initialize(context: Context): Boolean {
        if (FirebaseApp.getApps(context).isNotEmpty()) return true

        val autoInitialized = runCatching { FirebaseApp.initializeApp(context) }.getOrNull()
        if (autoInitialized != null) return true

        if (BuildConfig.FIREBASE_API_KEY.isBlank() || BuildConfig.FIREBASE_PROJECT_ID.isBlank() || BuildConfig.FIREBASE_APP_ID.isBlank()) {
            return false
        }

        return runCatching {
            val options = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .apply {
                    if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotBlank()) {
                        setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
                    }
                    if (BuildConfig.FIREBASE_MESSAGING_SENDER_ID.isNotBlank()) {
                        setGcmSenderId(BuildConfig.FIREBASE_MESSAGING_SENDER_ID)
                    }
                }
                .build()
            FirebaseApp.initializeApp(context, options)
            true
        }.getOrDefault(false)
    }
}
