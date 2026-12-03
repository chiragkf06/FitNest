package com.example.fitnest.ui.activities

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.PasswordResetState
import com.example.fitnest.databinding.ActivityForgotPasswordBinding
import com.example.fitnest.utils.BackPressExitHelper
import com.example.fitnest.utils.EmailValidator
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private lateinit var repo: FitNestRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        BackPressExitHelper.attachExitConfirmation(this, onlyIfTaskRoot = true)

        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.etEmail.doAfterTextChanged { binding.etEmail.error = null }

        binding.btnResetPassword.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val emailCheck = EmailValidator.validate(email)
            if (!emailCheck.isValid) {
                binding.etEmail.error = emailCheck.errorMessage
                binding.etEmail.requestFocus()
            } else {
                sendReset(email)
            }
        }

        binding.tvSignIn.setOnClickListener { finish() }
    }

    private fun sendReset(email: String) {
        binding.btnResetPassword.isEnabled = false
        binding.progressReset.visibility = View.VISIBLE
        lifecycleScope.launch {
            val state = repo.sendPasswordReset(email)
            if (isFinishing || isDestroyed) return@launch
            binding.btnResetPassword.isEnabled = true
            binding.progressReset.visibility = View.GONE

            when (state) {
                is PasswordResetState.EmailSent -> {
                    AlertDialog.Builder(this@ForgotPasswordActivity)
                        .setTitle("Reset Link Sent")
                        .setMessage(state.message)
                        .setPositiveButton("Back to Sign In") { _, _ -> finish() }
                        .setCancelable(false)
                        .show()
                }
                is PasswordResetState.LocalResetReady -> {
                    showLocalResetDialog(state.email, state.verificationCode)
                }
                is PasswordResetState.Error -> {
                    binding.etEmail.error = state.message
                    binding.etEmail.requestFocus()
                }
            }
        }
    }

    private fun showLocalResetDialog(email: String, expectedCode: String) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 20, 56, 8)
        }
        val etCode = EditText(this).apply {
            hint = "Enter 6-digit code ($expectedCode)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val etNewPassword = EditText(this).apply {
            hint = "New password (min 6 chars)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val etConfirmPassword = EditText(this).apply {
            hint = "Confirm new password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        container.addView(etCode)
        container.addView(etNewPassword)
        container.addView(etConfirmPassword)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setMessage(
                "Account verified for $email.\n\n" +
                    "Note: Real email delivery requires replacing app/google-services.json with your Firebase Console config. " +
                    "You can reset your password right now using verification code: $expectedCode"
            )
            .setView(container)
            .setPositiveButton("Update Password", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val enteredCode = etCode.text.toString().trim()
                val newPass = etNewPassword.text.toString().trim()
                val confirmPass = etConfirmPassword.text.toString().trim()

                if (enteredCode != expectedCode) {
                    etCode.error = "Invalid verification code"
                    etCode.requestFocus()
                    return@setOnClickListener
                }
                if (newPass.length < 6) {
                    etNewPassword.error = "Password must be at least 6 characters"
                    etNewPassword.requestFocus()
                    return@setOnClickListener
                }
                if (newPass != confirmPass) {
                    etConfirmPassword.error = "Passwords do not match"
                    etConfirmPassword.requestFocus()
                    return@setOnClickListener
                }

                if (repo.resetLocalPassword(email, newPass)) {
                    dialog.dismiss()
                    AlertDialog.Builder(this@ForgotPasswordActivity)
                        .setTitle("Password Updated")
                        .setMessage("Your password for $email has been reset. You can now sign in with your new password.")
                        .setPositiveButton("Back to Sign In") { _, _ -> finish() }
                        .setCancelable(false)
                        .show()
                } else {
                    etNewPassword.error = "Unable to update password"
                    etNewPassword.requestFocus()
                }
            }
        }
        dialog.show()
    }
}
