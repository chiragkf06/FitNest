package com.example.fitnest.ui.activities

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.PasswordResetState
import com.example.fitnest.databinding.ActivityForgotPasswordBinding
import com.example.fitnest.network.OtpVerificationStatus
import com.example.fitnest.network.SmtpOtpMailer
import com.example.fitnest.utils.BackPressExitHelper
import com.example.fitnest.utils.EmailValidator
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {

    private enum class ResetStage {
        EMAIL,
        VERIFY_OTP,
        NEW_PASSWORD
    }

    private lateinit var binding: ActivityForgotPasswordBinding
    private lateinit var repo: FitNestRepository

    private var currentStage: ResetStage = ResetStage.EMAIL
    private var targetEmail: String = ""
    private var expectedOtp: String = ""
    private var otpExpiresAtMillis: Long = 0L
    private var otpVerified: Boolean = false
    private var failedAttempts: Int = 0
    private var resendTimer: CountDownTimer? = null
    private var canResendOtp: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (currentStage) {
                    ResetStage.NEW_PASSWORD -> switchStage(ResetStage.VERIFY_OTP)
                    ResetStage.VERIFY_OTP -> switchStage(ResetStage.EMAIL)
                    ResetStage.EMAIL -> {
                        if (isTaskRoot) {
                            BackPressExitHelper.showExitDialog(this@ForgotPasswordActivity)
                        } else {
                            finish()
                        }
                    }
                }
            }
        })

        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.tvSignIn.setOnClickListener { finish() }

        binding.etEmail.doAfterTextChanged { binding.etEmail.error = null }
        binding.etOtp.doAfterTextChanged { binding.etOtp.error = null }
        binding.etNewPassword.doAfterTextChanged { binding.etNewPassword.error = null }
        binding.etConfirmNewPassword.doAfterTextChanged { binding.etConfirmNewPassword.error = null }

        binding.btnResetPassword.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val emailCheck = EmailValidator.validate(email)
            if (!emailCheck.isValid) {
                binding.etEmail.error = emailCheck.errorMessage
                binding.etEmail.requestFocus()
            } else {
                sendResetOtp(email)
            }
        }

        binding.btnVerifyOtp.setOnClickListener { verifyEnteredOtp() }

        binding.tvResendOtp.setOnClickListener {
            if (canResendOtp && targetEmail.isNotBlank()) {
                sendResetOtp(targetEmail)
            }
        }

        binding.tvChangeEmail.setOnClickListener {
            switchStage(ResetStage.EMAIL)
        }

        binding.btnUpdatePassword.setOnClickListener { submitNewPassword() }

        if (savedInstanceState != null) {
            targetEmail = savedInstanceState.getString(KEY_EMAIL, "")
            expectedOtp = savedInstanceState.getString(KEY_OTP, "")
            otpExpiresAtMillis = savedInstanceState.getLong(KEY_EXPIRES_AT, 0L)
            otpVerified = savedInstanceState.getBoolean(KEY_VERIFIED, false)
            failedAttempts = savedInstanceState.getInt(KEY_FAILED_ATTEMPTS, 0)
            val savedStageName = savedInstanceState.getString(KEY_STAGE, ResetStage.EMAIL.name)
            val restoredStage = runCatching { ResetStage.valueOf(savedStageName) }.getOrDefault(ResetStage.EMAIL)
            switchStage(restoredStage)
        } else {
            switchStage(ResetStage.EMAIL)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_STAGE, currentStage.name)
        outState.putString(KEY_EMAIL, targetEmail)
        outState.putString(KEY_OTP, expectedOtp)
        outState.putLong(KEY_EXPIRES_AT, otpExpiresAtMillis)
        outState.putBoolean(KEY_VERIFIED, otpVerified)
        outState.putInt(KEY_FAILED_ATTEMPTS, failedAttempts)
    }

    private fun switchStage(stage: ResetStage) {
        currentStage = stage
        binding.layoutStepEmail.visibility = if (stage == ResetStage.EMAIL) View.VISIBLE else View.GONE
        binding.layoutStepOtp.visibility = if (stage == ResetStage.VERIFY_OTP) View.VISIBLE else View.GONE
        binding.layoutStepNewPassword.visibility = if (stage == ResetStage.NEW_PASSWORD) View.VISIBLE else View.GONE

        when (stage) {
            ResetStage.EMAIL -> {
                otpVerified = false
                binding.tvForgotTitle.text = "Forgot Password"
                val useResetLink = !repo.isFirebaseTemplatePlaceholder()
                binding.tvForgotSubtitle.text = if (useResetLink) {
                    "Enter your registered email address and we will send a password reset link to your inbox."
                } else {
                    "Enter your registered email address and we will send a 6-digit verification OTP to your inbox."
                }
                binding.btnResetPassword.text = if (useResetLink) "Send Reset Link" else "Send Verification OTP"
            }
            ResetStage.VERIFY_OTP -> {
                otpVerified = false
                binding.tvForgotTitle.text = "Verify OTP"
                binding.tvForgotSubtitle.text =
                    "Enter the 6-digit verification code sent to your email address."
                binding.tvOtpTargetInfo.text = "Verification OTP sent to $targetEmail"
                binding.etOtp.setText("")
                binding.etOtp.error = null
                binding.etOtp.requestFocus()
            }
            ResetStage.NEW_PASSWORD -> {
                binding.tvForgotTitle.text = "Set New Password"
                binding.tvForgotSubtitle.text =
                    "Your email is verified. Choose a new password for $targetEmail."
                binding.etNewPassword.setText("")
                binding.etConfirmNewPassword.setText("")
                binding.etNewPassword.error = null
                binding.etConfirmNewPassword.error = null
                binding.etNewPassword.requestFocus()
            }
        }
    }

    private fun setSendingState(sending: Boolean) {
        val useResetLink = !repo.isFirebaseTemplatePlaceholder()
        binding.btnResetPassword.isEnabled = !sending
        binding.btnResetPassword.text = when {
            sending && useResetLink -> "Sending Reset Link..."
            sending -> "Sending OTP..."
            useResetLink -> "Send Reset Link"
            else -> "Send Verification OTP"
        }
        binding.btnVerifyOtp.isEnabled = !sending
        binding.tvResendOtp.isEnabled = !sending && canResendOtp
        binding.progressReset.visibility = if (sending) View.VISIBLE else View.GONE
    }

    private fun sendResetOtp(email: String) {
        setSendingState(true)
        lifecycleScope.launch {
            val state = repo.sendPasswordReset(email)
            if (isFinishing || isDestroyed) return@launch
            setSendingState(false)

            when (state) {
                is PasswordResetState.EmailSent -> {
                    AlertDialog.Builder(this@ForgotPasswordActivity)
                        .setTitle("Reset Link Sent")
                        .setMessage(state.message)
                        .setPositiveButton("Back to Sign In") { _, _ -> finish() }
                        .setCancelable(false)
                        .show()
                }
                is PasswordResetState.OtpSent -> {
                    targetEmail = state.email
                    expectedOtp = state.verificationCode
                    otpExpiresAtMillis = state.expiresAtMillis
                    failedAttempts = 0
                    otpVerified = false
                    switchStage(ResetStage.VERIFY_OTP)
                    startResendCooldown()
                    Toast.makeText(
                        this@ForgotPasswordActivity,
                        "OTP sent to ${state.email}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is PasswordResetState.Error -> {
                    if (currentStage == ResetStage.EMAIL &&
                        state.message.contains("email address", ignoreCase = true) &&
                        !state.message.contains("No account", ignoreCase = true)
                    ) {
                        binding.etEmail.error = state.message
                        binding.etEmail.requestFocus()
                    } else if (state.message.contains("No account", ignoreCase = true)) {
                        binding.etEmail.error = state.message
                        binding.etEmail.requestFocus()
                        AlertDialog.Builder(this@ForgotPasswordActivity)
                            .setTitle("Email Not Registered")
                            .setMessage(state.message)
                            .setPositiveButton("OK", null)
                            .show()
                    } else {
                        AlertDialog.Builder(this@ForgotPasswordActivity)
                            .setTitle("Password Reset Failed")
                            .setMessage(state.message)
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun verifyEnteredOtp() {
        val entered = binding.etOtp.text.toString().trim()
        if (entered.length != 6) {
            binding.etOtp.error = "Enter the 6-digit OTP"
            binding.etOtp.requestFocus()
            return
        }

        if (expectedOtp.isBlank()) {
            binding.etOtp.error = "Please request a new OTP"
            return
        }

        when (SmtpOtpMailer.verifyOtp(entered, expectedOtp, otpExpiresAtMillis)) {
            OtpVerificationStatus.VALID -> {
                otpVerified = true
                switchStage(ResetStage.NEW_PASSWORD)
            }
            OtpVerificationStatus.EXPIRED -> {
                expectedOtp = ""
                binding.etOtp.error = "OTP expired. Tap Resend OTP for a new code."
                binding.etOtp.requestFocus()
            }
            OtpVerificationStatus.INVALID -> {
                failedAttempts++
                if (failedAttempts >= MAX_OTP_ATTEMPTS) {
                    expectedOtp = ""
                    binding.etOtp.error = "Too many wrong attempts. Tap Resend OTP."
                } else {
                    binding.etOtp.error = "Invalid OTP. Please check your email and try again."
                }
                binding.etOtp.requestFocus()
            }
        }
    }

    private fun submitNewPassword() {
        if (!otpVerified || targetEmail.isBlank()) {
            switchStage(ResetStage.VERIFY_OTP)
            return
        }

        val newPass = binding.etNewPassword.text.toString().trim()
        val confirmPass = binding.etConfirmNewPassword.text.toString().trim()

        if (newPass.length < 6) {
            binding.etNewPassword.error = "Password must be at least 6 characters"
            binding.etNewPassword.requestFocus()
            return
        }
        if (newPass != confirmPass) {
            binding.etConfirmNewPassword.error = "Passwords do not match"
            binding.etConfirmNewPassword.requestFocus()
            return
        }

        binding.btnUpdatePassword.isEnabled = false
        binding.progressReset.visibility = View.VISIBLE
        lifecycleScope.launch {
            val result = repo.completePasswordReset(targetEmail, newPass)
            if (isFinishing || isDestroyed) return@launch
            binding.progressReset.visibility = View.GONE
            binding.btnUpdatePassword.isEnabled = true

            result.fold(
                onSuccess = { successMsg ->
                    expectedOtp = ""
                    otpVerified = false
                    AlertDialog.Builder(this@ForgotPasswordActivity)
                        .setTitle("Password Changed")
                        .setMessage(successMsg)
                        .setPositiveButton("Back to Sign In") { _, _ -> finish() }
                        .setCancelable(false)
                        .show()
                },
                onFailure = { err ->
                    AlertDialog.Builder(this@ForgotPasswordActivity)
                        .setTitle("Password Reset Incomplete")
                        .setMessage(err.message ?: "Could not update password for $targetEmail.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            )
        }
    }

    private fun startResendCooldown() {
        resendTimer?.cancel()
        canResendOtp = false
        binding.tvResendOtp.alpha = 0.5f
        resendTimer = object : CountDownTimer(RESEND_COOLDOWN_MS, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secs = (millisUntilFinished / 1000L) + 1
                binding.tvResendOtp.text = "Resend in ${secs}s"
            }

            override fun onFinish() {
                canResendOtp = true
                binding.tvResendOtp.alpha = 1.0f
                binding.tvResendOtp.text = "Resend OTP"
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        resendTimer?.cancel()
    }

    companion object {
        private const val MAX_OTP_ATTEMPTS = 5
        private const val RESEND_COOLDOWN_MS = 30_000L
        private const val KEY_STAGE = "stage"
        private const val KEY_EMAIL = "email"
        private const val KEY_OTP = "otp"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_VERIFIED = "verified"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
    }
}
