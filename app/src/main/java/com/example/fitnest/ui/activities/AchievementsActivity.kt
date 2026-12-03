package com.example.fitnest.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityAchievementsBinding
import com.example.fitnest.model.AchievementModel
import com.example.fitnest.model.UserProfile
import com.example.fitnest.ui.adapters.AchievementsAdapter
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class AchievementsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAchievementsBinding
    private lateinit var repo: FitNestRepository
    private lateinit var adapter: AchievementsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAchievementsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        binding.btnBack.setOnClickListener { finish() }

        adapter = AchievementsAdapter(emptyList())
        binding.rvAchievements.layoutManager = GridLayoutManager(this, 2)
        binding.rvAchievements.adapter = adapter

        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (!isFinishing && !isDestroyed) {
                adapter.updateList(buildAchievements(profile))
            }
        }
    }

    private fun buildAchievements(profile: UserProfile): List<AchievementModel> {
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val streakDone = profile.streakDays >= 7 || profile.unlockedAchievements.contains("streak_7")
        val earlyBirdDone = profile.unlockedAchievements.contains("early_bird")
        val consistencyDone = profile.weeklyWorkouts >= 5 || profile.unlockedAchievements.contains("consistency_king")
        val stepsDone = profile.weeklySteps >= 50000 || profile.unlockedAchievements.contains("marathon_prep")
        val warriorDone = profile.weeklyWorkouts >= 7 || profile.unlockedAchievements.contains("heavy_lifter")
        val aiDone = profile.mealsScanned >= 1 || profile.unlockedAchievements.contains("ai_scanner_pro")

        return listOf(
            AchievementModel(
                id = "streak_7",
                title = "7-Day Streak",
                description = "Stay active for 7 consecutive days.",
                iconRes = R.drawable.ic_fire,
                currentProgress = profile.streakDays.coerceAtMost(7),
                targetProgress = 7,
                progressLabel = if (streakDone) "✔ Unlocked" else "${profile.streakDays} / 7 days",
                isUnlocked = streakDone
            ),
            AchievementModel(
                id = "early_bird",
                title = "Early Bird",
                description = "Complete a workout before 9:00 AM.",
                iconRes = R.drawable.ic_emoji_events,
                currentProgress = if (earlyBirdDone) 1 else 0,
                targetProgress = 1,
                progressLabel = if (earlyBirdDone) "✔ Unlocked" else "Locked",
                isUnlocked = earlyBirdDone
            ),
            AchievementModel(
                id = "consistency_king",
                title = "Consistency King",
                description = "Complete 5 workouts in a single week.",
                iconRes = R.drawable.ic_workout,
                currentProgress = profile.weeklyWorkouts.coerceAtMost(5),
                targetProgress = 5,
                progressLabel = if (consistencyDone) "⭐ Unlocked" else "${profile.weeklyWorkouts} / 5 workouts",
                isUnlocked = consistencyDone
            ),
            AchievementModel(
                id = "marathon_prep",
                title = "Step Explorer",
                description = "Log 50,000 steps in a single week.",
                iconRes = R.drawable.ic_directions_walk,
                currentProgress = profile.weeklySteps.coerceAtMost(50000),
                targetProgress = 50000,
                progressLabel = if (stepsDone) "✔ Unlocked" else "${nf.format(profile.weeklySteps)} / 50k",
                isUnlocked = stepsDone
            ),
            AchievementModel(
                id = "heavy_lifter",
                title = "Workout Warrior",
                description = "Complete 7 workouts in a single week.",
                iconRes = R.drawable.ic_workout,
                currentProgress = profile.weeklyWorkouts.coerceAtMost(7),
                targetProgress = 7,
                progressLabel = if (warriorDone) "✔ Unlocked" else "${profile.weeklyWorkouts} / 7 workouts",
                isUnlocked = warriorDone
            ),
            AchievementModel(
                id = "ai_scanner_pro",
                title = "AI Scanner Pro",
                description = "Scan your first meal using AI Food Scanner.",
                iconRes = R.drawable.ic_camera,
                currentProgress = profile.mealsScanned.coerceAtMost(1),
                targetProgress = 1,
                progressLabel = if (aiDone) "✔ Unlocked" else "Locked",
                isUnlocked = aiDone
            )
        )
    }
}
