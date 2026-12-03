package com.example.fitnest.ui.fragments

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.fitnest.MainActivity
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.WorkoutCatalog
import com.example.fitnest.databinding.FragmentHomeBinding
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.UserProfile
import com.example.fitnest.ui.activities.NotificationsActivity
import com.example.fitnest.ui.activities.ProgressActivity
import com.example.fitnest.ui.activities.WorkoutExercisesActivity
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Calendar

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var repo: FitNestRepository
    private var recommendedWorkoutCategory: String = "Chest & Triceps"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repo = FitNestRepository.getInstance(requireContext())
        repo.startRealtimeSync()

        binding.tvGreeting.text = greetingForTimeOfDay()

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }

        val openWorkoutDetail = View.OnClickListener {
            val intent = Intent(requireContext(), WorkoutExercisesActivity::class.java).apply {
                putExtra("CATEGORY_NAME", recommendedWorkoutCategory)
            }
            startActivity(intent)
        }
        binding.btnStartWorkout.setOnClickListener(openWorkoutDetail)
        binding.cardTodayWorkout.setOnClickListener(openWorkoutDetail)

        binding.tvWorkoutViewAll.setOnClickListener {
            (activity as? MainActivity)?.selectNavigationTab(R.id.nav_workout)
        }

        binding.cardQuickWorkouts.setOnClickListener {
            (activity as? MainActivity)?.selectNavigationTab(R.id.nav_workout)
        }

        binding.cardQuickHydration.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                repo.logHydration(250)
            }
        }

        binding.cardQuickStreak.setOnClickListener {
            startActivity(Intent(requireContext(), ProgressActivity::class.java))
        }

        binding.btnQuickBreakfast.setOnClickListener {
            (activity as? MainActivity)?.openDietForMealType("Breakfast")
        }
        binding.btnQuickLunch.setOnClickListener {
            (activity as? MainActivity)?.openDietForMealType("Lunch")
        }
        binding.btnQuickSnack.setOnClickListener {
            (activity as? MainActivity)?.openDietForMealType("Snack")
        }
        binding.btnQuickDinner.setOnClickListener {
            (activity as? MainActivity)?.openDietForMealType("Dinner")
        }

        observeDashboardRealtime()
    }

    override fun onResume() {
        super.onResume()
        refreshDashboardData()
    }

    private fun observeDashboardRealtime() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(repo.profileFlow, repo.todayMealsFlow) { profile, meals ->
                    profile to meals
                }.collect { (profile, meals) ->
                    if (profile != null && _binding != null && isAdded) {
                        renderDashboard(profile, meals)
                    }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repo.unreadNotificationsFlow.collect { hasUnread ->
                    if (_binding != null && isAdded) {
                        binding.viewNotifDot.visibility = if (hasUnread) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private fun refreshDashboardData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = repo.getUserProfile()
            val todayMeals = repo.getMealsForDate(FitNestRepository.todayDateKey())
            val hasUnread = repo.hasUnreadNotifications()
            if (_binding == null || !isAdded) return@launch
            binding.viewNotifDot.visibility = if (hasUnread) View.VISIBLE else View.GONE
            renderDashboard(profile, todayMeals)
        }
    }

    private fun renderDashboard(profile: UserProfile, todayMeals: List<DailyMeal>) {
        binding.tvGreeting.text = greetingForTimeOfDay()

        val firstName = profile.name.substringBefore(" ").ifBlank { profile.name }
        binding.tvUserName.text = "$firstName! 👋"
        binding.tvTotalPoints.text = "+ ${profile.xp}"

        val planParts = listOfNotNull(
            profile.fitnessGoal.takeIf { it.isNotBlank() },
            profile.dietPreference.takeIf { it.isNotBlank() },
            profile.workoutPreference.takeIf { it.isNotBlank() },
            if (profile.workoutFrequencyPerWeek > 0) "${profile.workoutFrequencyPerWeek}d/wk" else null
        )
        if (planParts.isNotEmpty()) {
            binding.tvPlanSummary.visibility = View.VISIBLE
            binding.tvPlanSummary.text = planParts.joinToString(" • ")
        } else {
            binding.tvPlanSummary.visibility = View.GONE
        }

        val freqTarget = profile.workoutFrequencyPerWeek.coerceAtLeast(1)
        binding.tvDashWorkouts.text = "${profile.weeklyWorkouts} / $freqTarget"
        binding.tvDashHydration.text = "${profile.hydrationMl} ml"
        binding.tvDashStreak.text = "${profile.streakDays} d"

        val completedMeals = todayMeals.filter { it.isCompleted }
        val consumedCalories = completedMeals.sumOf { it.caloriesKcal }
        val goalCalories = profile.dailyCalorieGoal.coerceAtLeast(1200)
        val progressPct = ((consumedCalories.toFloat() / goalCalories) * 100f).coerceIn(0f, 100f)

        binding.tvCaloriesRatio.text = "$consumedCalories / $goalCalories kcal"
        binding.circularProgressRing.setProgress(progressPct)
        binding.tvCalorieStatus.text = when {
            consumedCalories == 0 -> "0 kcal logged • Log your first meal"
            consumedCalories <= goalCalories -> "${goalCalories - consumedCalories} kcal left • On track"
            else -> "${consumedCalories - goalCalories} kcal over daily goal"
        }

        val protein = completedMeals.sumOf { it.proteinGrams }
        val carbs = completedMeals.sumOf { it.carbsGrams }
        val fat = completedMeals.sumOf { it.fatGrams }
        val (targetProtein, targetCarbs, targetFat) = UserProfile.calculateRecommendedMacros(
            dailyCalories = goalCalories,
            weightKg = profile.weightKg,
            fitnessGoal = profile.fitnessGoal
        )
        binding.tvProteinTotal.text = "$protein / $targetProtein g"
        binding.tvCarbsTotal.text = "$carbs / $targetCarbs g"
        binding.tvFatTotal.text = "$fat / $targetFat g"
        binding.progressProtein.max = targetProtein.coerceAtLeast(1)
        binding.progressProtein.progress = protein.coerceAtMost(targetProtein)
        binding.progressCarbs.max = targetCarbs.coerceAtLeast(1)
        binding.progressCarbs.progress = carbs.coerceAtMost(targetCarbs)
        binding.progressFat.max = targetFat.coerceAtLeast(1)
        binding.progressFat.progress = fat.coerceAtMost(targetFat)

        val recommended = WorkoutCatalog.recommendedWorkoutForProfile(profile)
        recommendedWorkoutCategory = recommended.categoryName
        val completedSet = profile.completedWorkoutsToday.toSet()
        val workoutDone = WorkoutCatalog.isCategoryCompleted(recommended.categoryName, completedSet)
        val totalEx = WorkoutCatalog.getExercisesForCategory(recommended.categoryName).size
        val doneEx = WorkoutCatalog.completedExerciseCount(recommended.categoryName, completedSet)
        binding.tvTodayWorkoutTitle.text = recommended.categoryName
        binding.btnStartWorkout.text = when {
            workoutDone -> "Completed ✓"
            doneEx > 0 -> "Continue ($doneEx/$totalEx)"
            else -> "Start Workout"
        }
        binding.tvTodayWorkoutMeta.text = when {
            workoutDone -> "Done today • ${recommended.caloriesBurned} kcal burned"
            doneEx > 0 -> "$doneEx/$totalEx exercises done • ~${recommended.caloriesBurned} kcal"
            else -> "$totalEx exercises • ~${recommended.caloriesBurned} kcal"
        }
        binding.ivTodayWorkoutIcon.setImageResource(
            if (workoutDone) R.drawable.ic_check_circle else R.drawable.ic_workout
        )
        ImageViewCompat.setImageTintList(
            binding.ivTodayWorkoutIcon,
            ColorStateList.valueOf(
                ContextCompat.getColor(
                    requireContext(),
                    if (workoutDone) R.color.primary_accent else R.color.primary
                )
            )
        )

        updateQuickMealStatus(todayMeals)
    }

    private fun updateQuickMealStatus(meals: List<DailyMeal>) {
        val mainColor = ContextCompat.getColor(requireContext(), R.color.text_main)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        fun applyStatus(type: String, iconView: ImageView, labelView: android.widget.TextView) {
            val done = meals.any { it.mealType.equals(type, ignoreCase = true) && it.isCompleted }
            iconView.setImageResource(if (done) R.drawable.ic_check_circle else R.drawable.ic_radio_unchecked)
            labelView.setTextColor(if (done) mainColor else mutedColor)
        }

        applyStatus("Breakfast", binding.ivMealBreakfast, binding.tvMealBreakfastLabel)
        applyStatus("Lunch", binding.ivMealLunch, binding.tvMealLunchLabel)
        applyStatus("Snack", binding.ivMealSnack, binding.tvMealSnackLabel)
        applyStatus("Dinner", binding.ivMealDinner, binding.tvMealDinnerLabel)

        val slotsDone = listOf("Breakfast", "Lunch", "Snack", "Dinner").count { slot ->
            meals.any { it.mealType.equals(slot, ignoreCase = true) && it.isCompleted }
        }
        binding.tvMealsCompletedCount.text = "$slotsDone/4 Completed"
    }

    private fun greetingForTimeOfDay(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good Morning,"
            in 12..16 -> "Good Afternoon,"
            else -> "Good Evening,"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
