package com.example.fitnest

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.SessionManager
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class FitNestApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // Apply saved theme preference before any Activity renders
        val session = SessionManager(this)
        FitNestRepository.getInstance(this).seedDummyAccountsIfNeeded()
        AppCompatDelegate.setDefaultNightMode(
            if (session.isDarkMode()) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )

        // Safely initialize Firebase & enable Firestore offline persistence
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            FirebaseFirestore.getInstance().firestoreSettings = settings
        } catch (_: Exception) {
            // Do not crash on startup if Firebase config is incomplete
        }
    }
}
