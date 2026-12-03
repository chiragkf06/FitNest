package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var repo: FitNestRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        val session = repo.session

        binding.btnBack.setOnClickListener { finish() }

        updateUnitsLabel()
        binding.rowUnits.setOnClickListener {
            val newImperial = !session.isImperialUnits()
            session.setImperialUnits(newImperial)
            updateUnitsLabel()
        }

        binding.rowNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        // Initialize Dark Mode switch BEFORE setting listener to prevent unintended recreation loop
        binding.switchDarkMode.isChecked = session.isDarkMode()
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked != session.isDarkMode()) {
                session.setDarkMode(isChecked)
                AppCompatDelegate.setDefaultNightMode(
                    if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                )
            }
        }

        binding.rowPrivacy.setOnClickListener {
            val firebaseStatus = if (repo.isFirebaseTemplatePlaceholder()) {
                "Status: Demo Mode (replace app/google-services.json with your Firebase Console file to sync live)"
            } else {
                "Status: Live Firebase Auth & Cloud Firestore Connected"
            }
            AlertDialog.Builder(this)
                .setTitle("FitNest Privacy & Firebase Status")
                .setMessage(
                    "$firebaseStatus\n\n" +
                        "Your workout logs, body metrics, and scanned meals are stored securely in your " +
                        "Firebase account and local app preferences. Meal photos analyzed by AI " +
                        "are never shared publicly."
                )
                .setPositiveButton("Close", null)
                .show()
        }

        binding.rowHelp.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Help & Support")
                .setMessage(
                    "• AI Food Scanner: Tap the camera or type any food to analyze nutrition.\n" +
                        "• Body Metrics: Tap Weight/Height in Profile to recalculate BMI.\n" +
                        "• Support: support@fitnest.app"
                )
                .setPositiveButton("Got it", null)
                .show()
        }

        binding.tvLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to sign out of FitNest?")
                .setPositiveButton("Logout") { _, _ ->
                    repo.signOut()
                    val intent = Intent(this, OnboardingActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun updateUnitsLabel() {
        binding.tvUnitsValue.text =
            if (repo.session.isImperialUnits()) "lbs / in / kcal" else "kg / cm / kcal"
    }
}
