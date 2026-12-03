package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityChallengesBinding
import com.example.fitnest.model.ChallengeModel
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.UserProfile
import com.example.fitnest.ui.adapters.ChallengesAdapter
import kotlinx.coroutines.launch

class ChallengesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChallengesBinding
    private lateinit var repo: FitNestRepository
    private lateinit var adapter: ChallengesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChallengesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        binding.btnBack.setOnClickListener { finish() }

        adapter = ChallengesAdapter(emptyList()) { challenge ->
            handleChallengeAction(challenge)
        }
        binding.rvChallenges.layoutManager = LinearLayoutManager(this)
        binding.rvChallenges.adapter = adapter

        loadChallenges()
    }

    override fun onResume() {
        super.onResume()
        loadChallenges()
    }

    private fun loadChallenges() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            val meals = repo.getMealsForDate(FitNestRepository.todayDateKey())
            if (isFinishing || isDestroyed) return@launch
            adapter.updateList(buildChallenges(profile, meals))
        }
    }

    private fun buildChallenges(profile: UserProfile, todayMeals: List<DailyMeal>): List<ChallengeModel> {
        val proteinToday = todayMeals.filter { it.isCompleted }.sumOf { it.proteinGrams }
        val (proteinTarget, _, _) = UserProfile.calculateRecommendedMacros(
            dailyCalories = profile.dailyCalorieGoal,
            weightKg = profile.weightKg,
            fitnessGoal = profile.fitnessGoal
        )
        val proteinJoined = profile.joinedChallenges.contains("protein_14day")
        val workoutTarget = profile.workoutFrequencyPerWeek.coerceAtLeast(3)

        return listOf(
            ChallengeModel(
                id = "steps_70k",
                title = "7 Days Step Challenge",
                description = "Walk 70,000 steps this week to boost endurance and earn XP.",
                badgeText = "70k Goal",
                currentProgress = profile.weeklySteps,
                targetProgress = 70000,
                unitLabel = "steps",
                actionLabel = "+ Log Steps",
                isCompleted = profile.weeklySteps >= 70000,
                isJoined = true,
                type = "steps"
            ),
            ChallengeModel(
                id = "protein_14day",
                title = "Daily Protein Goal",
                description = "Hit your daily protein target ($proteinTarget g) with logged meals.",
                badgeText = if (proteinJoined) "Joined" else "Nutrition",
                currentProgress = proteinToday,
                targetProgress = proteinTarget,
                unitLabel = "g today",
                actionLabel = if (proteinJoined) "Log Meal" else "Join Challenge",
                isCompleted = proteinToday >= proteinTarget,
                isJoined = proteinJoined,
                type = "protein"
            ),
            ChallengeModel(
                id = "hydration_3l",
                title = "Daily Hydration Goal",
                description = "Drink 3,000 ml of water today to stay hydrated.",
                badgeText = "3L Goal",
                currentProgress = profile.hydrationMl,
                targetProgress = 3000,
                unitLabel = "ml today",
                actionLabel = "+ Log Water",
                isCompleted = profile.hydrationMl >= 3000,
                isJoined = true,
                type = "hydration"
            ),
            ChallengeModel(
                id = "weekly_workouts",
                title = "Weekly Workout Target",
                description = "Complete $workoutTarget workouts this week based on your plan.",
                badgeText = "${workoutTarget}x / wk",
                currentProgress = profile.weeklyWorkouts,
                targetProgress = workoutTarget,
                unitLabel = "workouts",
                actionLabel = "Go to Workouts",
                isCompleted = profile.weeklyWorkouts >= workoutTarget,
                isJoined = true,
                type = "workout"
            )
        )
    }

    private fun handleChallengeAction(challenge: ChallengeModel) {
        when (challenge.type) {
            "steps" -> showNumericLogDialog(
                title = "Log Steps",
                hint = "Enter steps (e.g. 2500)",
                defaultVal = "1000",
                min = 100,
                max = 50000
            ) { steps ->
                lifecycleScope.launch {
                    repo.logSteps(steps)
                    if (!isFinishing && !isDestroyed) loadChallenges()
                }
            }
            "hydration" -> showNumericLogDialog(
                title = "Log Water Intake",
                hint = "Enter ml (e.g. 250, 500)",
                defaultVal = "500",
                min = 50,
                max = 3000
            ) { ml ->
                lifecycleScope.launch {
                    repo.logHydration(ml)
                    if (!isFinishing && !isDestroyed) loadChallenges()
                }
            }
            "protein" -> {
                if (!challenge.isJoined) {
                    lifecycleScope.launch {
                        repo.joinChallenge("protein_14day")
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(this@ChallengesActivity, "Joined Protein Challenge!", Toast.LENGTH_SHORT).show()
                            loadChallenges()
                        }
                    }
                } else {
                    startActivity(Intent(this, MealScannerActivity::class.java))
                }
            }
            "workout" -> startActivity(Intent(this, WorkoutExercisesActivity::class.java))
        }
    }

    private fun showNumericLogDialog(
        title: String,
        hint: String,
        defaultVal: String,
        min: Int,
        max: Int,
        onConfirm: (Int) -> Unit
    ) {
        val input = EditText(this).apply {
            this.hint = hint
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(defaultVal)
            setPadding(48, 28, 48, 16)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Log", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = input.text.toString().toIntOrNull()
                if (value == null || value !in min..max) {
                    input.error = "Enter a value between $min and $max"
                    input.requestFocus()
                    return@setOnClickListener
                }
                dialog.dismiss()
                onConfirm(value)
            }
        }
        dialog.show()
    }
}
