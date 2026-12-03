package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityAchievementsBinding
import com.example.fitnest.model.UserProfile
import kotlinx.coroutines.launch

class AchievementsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAchievementsBinding
    private lateinit var repo: FitNestRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAchievementsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        lifecycleScope.launch {
            bindAchievements(repo.getUserProfile())
        }
    }

    private fun bindAchievements(profile: UserProfile) {
        val unlockedColor = ContextCompat.getColor(this, R.color.primary_accent)
        val mutedColor = ContextCompat.getColor(this, R.color.text_secondary)

        val streakDone = profile.streakDays >= 7 || profile.unlockedAchievements.contains("streak_7")
        binding.tvBadgeStreakStatus.text = if (streakDone) "✔ Unlocked" else "${profile.streakDays} / 7 days"
        binding.tvBadgeStreakStatus.setTextColor(if (streakDone) unlockedColor else mutedColor)

        val earlyBirdDone = profile.unlockedAchievements.contains("early_bird")
        binding.tvBadgeEarlyBirdStatus.text = if (earlyBirdDone) "✔ Unlocked" else "Locked"
        binding.tvBadgeEarlyBirdStatus.setTextColor(if (earlyBirdDone) unlockedColor else mutedColor)

        val consistencyDone = profile.weeklyWorkouts >= 5 || profile.unlockedAchievements.contains("consistency_king")
        binding.tvBadgeConsistencyStatus.text =
            if (consistencyDone) "⭐ Badge Unlocked" else "${profile.weeklyWorkouts} / 5 workouts"

        val km = (profile.weeklySteps * 0.00075).toInt().coerceAtMost(42)
        val marathonDone = km >= 42 || profile.unlockedAchievements.contains("marathon_prep")
        binding.tvBadgeMarathonStatus.text = if (marathonDone) "✔ Unlocked (42 km)" else "$km / 42 km"
        binding.tvBadgeMarathonStatus.setTextColor(if (marathonDone) unlockedColor else mutedColor)

        val lifterProgress = (profile.weeklyWorkouts * 150).coerceAtMost(1000)
        val lifterDone = lifterProgress >= 1000 || profile.unlockedAchievements.contains("heavy_lifter")
        binding.tvBadgeLifterStatus.text = if (lifterDone) "✔ Unlocked" else "$lifterProgress / 1000 kg"
        binding.tvBadgeLifterStatus.setTextColor(if (lifterDone) unlockedColor else mutedColor)

        val aiScannerDone = profile.mealsScanned >= 1 || profile.unlockedAchievements.contains("ai_scanner_pro")
        if (aiScannerDone) {
            binding.tvBadgeAiStatus.text = "✔ Unlocked"
            binding.tvBadgeAiStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_badge_green)
            binding.tvBadgeAiStatus.setTextColor(ContextCompat.getColor(this, R.color.primary))
        } else {
            binding.tvBadgeAiStatus.text = "Locked"
            binding.tvBadgeAiStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_pill_gray)
            binding.tvBadgeAiStatus.setTextColor(ContextCompat.getColor(this, R.color.text_muted))
        }
    }
}
