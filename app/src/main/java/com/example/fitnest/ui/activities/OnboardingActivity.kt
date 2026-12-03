package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.MainActivity
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityOnboardingBinding
import com.example.fitnest.utils.BackPressExitHelper
import kotlinx.coroutines.launch

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repo = FitNestRepository.getInstance(this)
        if (repo.isUserLoggedIn()) {
            lifecycleScope.launch {
                val profile = repo.getUserProfile()
                if (isFinishing || isDestroyed) return@launch
                val destination = if (profile.onboardingCompleted) {
                    MainActivity::class.java
                } else {
                    ProfileSetupActivity::class.java
                }
                startActivity(Intent(this@OnboardingActivity, destination))
                finish()
            }
            return
        }

        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        BackPressExitHelper.attachExitConfirmation(this)

        binding.btnGetStarted.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
