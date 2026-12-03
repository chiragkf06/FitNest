package com.example.fitnest.model

import kotlin.math.pow
import kotlin.math.roundToInt

data class WorkoutCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int
)

data class ExerciseDetail(
    val id: String,
    val categoryName: String,
    val title: String,
    val muscleTag: String,
    val typeTag: String,
    val sets: String,
    val reps: String,
    val restSeconds: Int,
    val caloriesBurned: Int,
    val xpReward: Int,
    val instructions: List<String>,
    val imageRes: Int = com.example.fitnest.R.drawable.ex_bench_press,
    val displayMetric: String = ""
)

data class DailyMeal(
    val id: String,
    val mealType: String,
    val description: String,
    val calories: String,
    var isCompleted: Boolean,
    val iconRes: Int,
    val caloriesKcal: Int = parseCaloriesInt(calories),
    val proteinGrams: Int = 0,
    val carbsGrams: Int = 0,
    val fatGrams: Int = 0,
    val fiberGrams: Int = 0,
    val sugarGrams: Int = 0,
    val sodiumMg: Int = 0,
    val potassiumMg: Int = 0,
    val calciumMg: Int = 0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Int = 0,
    val dateKey: String = "",
    val aiConfidence: Int? = null,
    val aiAdvice: String? = null,
    val items: List<String> = emptyList()
) {
    companion object {
        fun parseCaloriesInt(caloriesText: String): Int {
            val digits = Regex("\\d+").find(caloriesText)?.value
            return digits?.toIntOrNull() ?: 0
        }
    }
}

data class DetectedFoodItem(
    val name: String,
    val portion: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val fiberG: Int = 0,
    val sugarG: Int = 0,
    val sodiumMg: Int = 0,
    val potassiumMg: Int = 0,
    val calciumMg: Int = 0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Int = 0
)

data class FoodAnalysisResult(
    val mealName: String,
    val confidencePercent: Int,
    val items: List<DetectedFoodItem>,
    val totalCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val fiberGrams: Int,
    val healthScore: Int,
    val aiAdvice: String,
    val source: String,
    val isFoodFound: Boolean = true,
    val sugarGrams: Int = 0,
    val sodiumMg: Int = 0,
    val potassiumMg: Int = 0,
    val calciumMg: Int = 0,
    val ironMg: Double = 0.0,
    val vitaminCMg: Int = 0
)

data class LeaderboardUser(
    val rank: Int,
    val name: String,
    val xp: String,
    val isCurrentUser: Boolean = false,
    val uid: String = "",
    val xpValue: Int = parseXpInt(xp),
    val isFriend: Boolean = false,
    val isPendingRequest: Boolean = false
) {
    companion object {
        fun parseXpInt(xpText: String): Int {
            val digits = Regex("\\d+").find(xpText)?.value
            return digits?.toIntOrNull() ?: 0
        }
    }
}

data class FriendRequest(
    val id: String,
    val fromUid: String,
    val fromName: String,
    val toUid: String,
    val toName: String,
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis()
)

data class NotificationModel(
    val id: String,
    val title: String,
    val description: String,
    val time: String,
    val iconRes: Int,
    val type: String = "general",
    val timestamp: Long = System.currentTimeMillis(),
    val relatedUid: String = "",
    val relatedName: String = "",
    val requestId: String = "",
    val requestStatus: String = "",
    val isRead: Boolean = false
)

data class WeightEntry(
    val dateKey: String,
    val dayLabel: String,
    val weightKg: Double
)

data class UserProfile(
    val uid: String = "",
    val name: String = "FitNest User",
    val email: String = "",
    val mobileNumber: String = "",
    val city: String = "",
    val address: String = "",
    val xp: Int = 0,
    val dailyCalorieGoal: Int = 2000,
    val weightKg: Double = 0.0,
    val heightCm: Double = 0.0,
    val targetWeightKg: Double = 0.0,
    val age: Int = 0,
    val gender: String = "",
    val fitnessGoal: String = "",
    val dietPreference: String = "",
    val workoutPreference: String = "",
    val workoutFrequencyPerWeek: Int = 0,
    val activityLevel: String = "",
    val onboardingCompleted: Boolean = false,
    val weeklySteps: Int = 0,
    val weeklyWorkouts: Int = 0,
    val hydrationMl: Int = 0,
    val hydrationDate: String = "",
    val weekStartDate: String = "",
    val streakDays: Int = 0,
    val lastActiveDate: String = "",
    val mealsScanned: Int = 0,
    val joinedChallenges: List<String> = emptyList(),
    val unlockedAchievements: List<String> = emptyList(),
    val isPremium: Boolean = false,
    val completedWorkoutsToday: List<String> = emptyList(),
    val completedWorkoutsDate: String = "",
    val weightHistory: List<WeightEntry> = emptyList(),
    val registrationDate: String = "",
    val friendUids: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun calculateLevel(): Int = 1 + (xp / 250).coerceAtLeast(0)

    fun currentLevelTargetXp(): Int = calculateLevel() * 250

    fun currentLevelProgressXp(): Int = xp.coerceAtMost(currentLevelTargetXp())

    fun calculateBmi(): Double {
        if (heightCm <= 0.0 || weightKg <= 0.0) return 0.0
        val heightMeters = heightCm / 100.0
        val raw = weightKg / heightMeters.pow(2)
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun bmiCategory(): String {
        val bmi = calculateBmi()
        return when {
            bmi <= 0.0 -> "Not Set"
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
    }

    companion object {
        fun calculateRecommendedCalories(
            age: Int,
            gender: String,
            weightKg: Double,
            heightCm: Double,
            activityLevel: String,
            fitnessGoal: String
        ): Int {
            if (age <= 0 || weightKg <= 0.0 || heightCm <= 0.0) return 2000
            val genderOffset = when {
                gender.equals("Female", ignoreCase = true) -> -161.0
                gender.equals("Male", ignoreCase = true) -> 5.0
                else -> -78.0
            }
            val bmr = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age) + genderOffset
            val multiplier = when (activityLevel) {
                "Sedentary" -> 1.2
                "Lightly Active" -> 1.375
                "Very Active" -> 1.725
                else -> 1.55 // Moderately Active
            }
            val tdee = bmr * multiplier
            val goalAdjusted = when (fitnessGoal) {
                "Lose Weight" -> tdee - 450.0
                "Build Muscle" -> tdee + 300.0
                "Improve Stamina" -> tdee + 150.0
                else -> tdee
            }
            return goalAdjusted.roundToInt().coerceIn(1300, 4500)
        }

        fun calculateRecommendedMacros(
            dailyCalories: Int,
            weightKg: Double,
            fitnessGoal: String
        ): Triple<Int, Int, Int> {
            val effectiveWeight = if (weightKg > 0.0) weightKg else 65.0
            val proteinPerKg = when (fitnessGoal) {
                "Build Muscle" -> 1.8
                "Lose Weight" -> 1.6
                else -> 1.4
            }
            val proteinG = (effectiveWeight * proteinPerKg).roundToInt()
                .coerceIn(50, (dailyCalories * 0.40 / 4.0).roundToInt())
            val fatG = ((dailyCalories * 0.25) / 9.0).roundToInt().coerceAtLeast(35)
            val remainingCal = (dailyCalories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(160)
            val carbsG = (remainingCal / 4.0).roundToInt()
            return Triple(proteinG, carbsG, fatG)
        }
    }
}

data class ChallengeModel(
    val id: String,
    val title: String,
    val description: String,
    val badgeText: String,
    val currentProgress: Int,
    val targetProgress: Int,
    val unitLabel: String,
    val actionLabel: String,
    val isCompleted: Boolean = false,
    val isJoined: Boolean = false,
    val type: String
)

data class AchievementModel(
    val id: String,
    val title: String,
    val description: String,
    val iconRes: Int,
    val currentProgress: Int,
    val targetProgress: Int,
    val progressLabel: String,
    val isUnlocked: Boolean
)
