package com.example.fitnest.utils

import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * Attaches a consistent exit confirmation dialog when the user presses Back
 * on root/pre-login screens so the app never closes abruptly without asking.
 */
object BackPressExitHelper {

    fun attachExitConfirmation(
        activity: AppCompatActivity,
        onlyIfTaskRoot: Boolean = false
    ) {
        var activeDialog: AlertDialog? = null
        activity.onBackPressedDispatcher.addCallback(
            activity,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (onlyIfTaskRoot && !activity.isTaskRoot) {
                        activity.finish()
                        return
                    }
                    if (activeDialog?.isShowing == true) return
                    activeDialog = showExitDialog(activity)
                }
            }
        )
    }

    fun showExitDialog(activity: AppCompatActivity): AlertDialog {
        return AlertDialog.Builder(activity)
            .setTitle("Exit FitNest")
            .setMessage("Are you sure you want to exit FitNest?")
            .setPositiveButton("Exit") { _, _ -> activity.finishAffinity() }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
