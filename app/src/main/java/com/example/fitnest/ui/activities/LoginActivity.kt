package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.MainActivity
import com.example.fitnest.data.AuthResultState
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityLoginBinding
import com.example.fitnest.utils.BackPressExitHelper
import com.example.fitnest.utils.EmailValidator
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var repo: FitNestRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)

        binding.etEmail.doAfterTextChanged { binding.etEmail.error = null }
        binding.etPassword.doAfterTextChanged { binding.etPassword.error = null }

        binding.btnLogin.setOnClickListener {
            if (validateLoginForm()) {
                val email = binding.etEmail.text.toString().trim()
                val password = binding.etPassword.text.toString().trim()
                performLogin(email, password)
            }
        }

        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        binding.tvSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }

        BackPressExitHelper.attachExitConfirmation(this)
    }

    private fun performLogin(email: String, password: String) {
        setLoading(true)
        lifecycleScope.launch {
            when (val result = repo.signIn(email, password)) {
                is AuthResultState.Success -> {
                    setLoading(false)
                    val targetActivity = if (result.profile.onboardingCompleted) {
                        MainActivity::class.java
                    } else {
                        ProfileSetupActivity::class.java
                    }
                    val intent = Intent(this@LoginActivity, targetActivity).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                is AuthResultState.Error -> {
                    setLoading(false)
                    when {
                        result.message.contains("No account found", ignoreCase = true) ||
                            result.message.contains("email", ignoreCase = true) -> {
                            binding.etEmail.error = result.message
                            binding.etEmail.requestFocus()
                        }
                        result.message.contains("password", ignoreCase = true) -> {
                            binding.etPassword.error = result.message
                            binding.etPassword.requestFocus()
                        }
                        else -> {
                            AlertDialog.Builder(this@LoginActivity)
                                .setTitle("Sign In Failed")
                                .setMessage(result.message)
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "Signing In..." else "Sign In"
        binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun validateLoginForm(): Boolean {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        val emailCheck = EmailValidator.validate(email)
        if (!emailCheck.isValid) {
            binding.etEmail.error = emailCheck.errorMessage
            binding.etEmail.requestFocus()
            return false
        }

        if (password.isEmpty()) {
            binding.etPassword.error = "Password is required"
            binding.etPassword.requestFocus()
            return false
        }

        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            binding.etPassword.requestFocus()
            return false
        }

        return true
    }
}
