package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.data.AuthResultState
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivitySignUpBinding
import com.example.fitnest.utils.BackPressExitHelper
import com.example.fitnest.utils.EmailValidator
import kotlinx.coroutines.launch

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var repo: FitNestRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        BackPressExitHelper.attachExitConfirmation(this, onlyIfTaskRoot = true)

        binding.btnBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        binding.etFullName.doAfterTextChanged { binding.etFullName.error = null }
        binding.etEmail.doAfterTextChanged { binding.etEmail.error = null }
        binding.etEmail.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val raw = binding.etEmail.text.toString().trim()
                if (raw.isNotEmpty()) {
                    val check = EmailValidator.validate(raw)
                    if (!check.isValid) {
                        binding.etEmail.error = check.errorMessage
                    }
                }
            }
        }
        binding.etPassword.doAfterTextChanged { binding.etPassword.error = null }
        binding.etConfirmPassword.doAfterTextChanged { binding.etConfirmPassword.error = null }

        binding.btnSignUp.setOnClickListener {
            if (validateSignUpForm()) {
                val fullName = binding.etFullName.text.toString().trim()
                val email = binding.etEmail.text.toString().trim()
                val password = binding.etPassword.text.toString().trim()
                performSignUp(fullName, email, password)
            }
        }

        binding.tvSignIn.setOnClickListener { finish() }
    }

    private fun performSignUp(fullName: String, email: String, password: String) {
        binding.btnSignUp.isEnabled = false
        binding.btnSignUp.text = "Creating Account..."

        lifecycleScope.launch {
            when (val result = repo.signUp(fullName, email, password)) {
                is AuthResultState.Success -> {
                    binding.btnSignUp.isEnabled = true
                    binding.btnSignUp.text = "Create Account"
                    val intent = Intent(this@SignUpActivity, ProfileSetupActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finishAffinity()
                }
                is AuthResultState.Error -> {
                    binding.btnSignUp.isEnabled = true
                    binding.btnSignUp.text = "Create Account"
                    if (result.message.contains("email", ignoreCase = true)) {
                        binding.etEmail.error = result.message
                        binding.etEmail.requestFocus()
                    } else if (result.message.contains("password", ignoreCase = true)) {
                        binding.etPassword.error = result.message
                        binding.etPassword.requestFocus()
                    } else {
                        AlertDialog.Builder(this@SignUpActivity)
                            .setTitle("Registration Failed")
                            .setMessage(result.message)
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun validateSignUpForm(): Boolean {
        val fullName = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        if (fullName.isEmpty()) {
            binding.etFullName.error = "Full name is required"
            binding.etFullName.requestFocus()
            return false
        }

        if (fullName.length < 3) {
            binding.etFullName.error = "Name must be at least 3 characters"
            binding.etFullName.requestFocus()
            return false
        }

        val emailCheck = EmailValidator.validate(email)
        if (!emailCheck.isValid) {
            binding.etEmail.error = emailCheck.errorMessage
            binding.etEmail.requestFocus()
            emailCheck.suggestedEmail?.let { suggestion ->
                AlertDialog.Builder(this)
                    .setTitle("Check Email Address")
                    .setMessage("Did you mean $suggestion?")
                    .setPositiveButton("Use $suggestion") { _, _ ->
                        binding.etEmail.setText(suggestion)
                        binding.etEmail.setSelection(suggestion.length)
                        binding.etEmail.error = null
                    }
                    .setNegativeButton("Edit", null)
                    .show()
            }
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

        if (confirmPassword.isEmpty()) {
            binding.etConfirmPassword.error = "Please confirm your password"
            binding.etConfirmPassword.requestFocus()
            return false
        }

        if (password != confirmPassword) {
            binding.etConfirmPassword.error = "Passwords do not match"
            binding.etConfirmPassword.requestFocus()
            return false
        }

        return true
    }
}
