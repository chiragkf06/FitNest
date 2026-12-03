package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityChallengesBinding
import com.example.fitnest.model.UserProfile
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class ChallengesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChallengesBinding
    private lateinit var repo: FitNestRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChallengesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        binding.btnLogSteps.setOnClickListener {
            binding.btnLogSteps.isEnabled = false
            lifecycleScope.launch {
                val updated = repo.logSteps(1000)
                if (isFinishing || isDestroyed) return@launch
                bindProfile(updated)
                binding.btnLogSteps.isEnabled = true
            }
        }

        binding.btnJoinProteinChallenge.setOnClickListener {
            binding.btnJoinProteinChallenge.isEnabled = false
            lifecycleScope.launch {
                val updated = repo.joinChallenge("protein_14day")
                if (isFinishing || isDestroyed) return@launch
                bindProfile(updated)
            }
        }

        binding.btnRenewHydration.setOnClickListener {
            binding.btnRenewHydration.isEnabled = false
            lifecycleScope.launch {
                val updated = repo.logHydration(500)
                if (isFinishing || isDestroyed) return@launch
                bindProfile(updated)
                binding.btnRenewHydration.isEnabled = true
            }
        }

        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (!isFinishing && !isDestroyed) {
                bindProfile(profile)
            }
        }
    }

    private fun bindProfile(profile: UserProfile) {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val steps = profile.weeklySteps
        binding.progressStepsChallenge.max = 70000
        binding.progressStepsChallenge.progress = steps.coerceAtMost(70000)
        binding.tvStepsProgressText.text = "${nf.format(steps)} / 70,000"

        val proteinJoined = profile.joinedChallenges.contains("protein_14day")
        if (proteinJoined) {
            binding.btnJoinProteinChallenge.text = "Joined! 🔥"
            binding.btnJoinProteinChallenge.isEnabled = false
        }

        binding.tvHydrationSummary.text =
            "Drink 3L of water daily for 30 days. Today: ${profile.hydrationMl} / 3000 ml."
        binding.btnRenewHydration.text = "+ Log 500ml Water"
    }
}
