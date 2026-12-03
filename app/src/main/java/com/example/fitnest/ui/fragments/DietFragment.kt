package com.example.fitnest.ui.fragments

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnest.MainActivity
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.FragmentDietBinding
import com.example.fitnest.model.DailyMeal
import com.example.fitnest.model.UserProfile
import com.example.fitnest.ui.activities.MealScannerActivity
import com.example.fitnest.ui.adapters.DailyMealAdapter
import kotlinx.coroutines.launch

class DietFragment : Fragment() {

    private var _binding: FragmentDietBinding? = null
    private val binding get() = _binding!!

    private lateinit var repo: FitNestRepository
    private lateinit var mealAdapter: DailyMealAdapter
    private var dayOffset = 0
    private var minDayOffset = 0
    private var calorieGoal = 2000
    private var targetProtein = 100
    private var targetCarbs = 250
    private var targetFat = 55

    private val scannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            loadMealsForCurrentDay()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDietBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repo = FitNestRepository.getInstance(requireContext())

        mealAdapter = DailyMealAdapter(
            meals = mutableListOf(),
            onMealClick = { meal ->
                if (dayOffset == 0) {
                    val dateKey = FitNestRepository.dateKeyForOffset(dayOffset)
                    viewLifecycleOwner.lifecycleScope.launch {
                        repo.toggleMealCompletion(dateKey, meal)
                        if (_binding == null || !isAdded) return@launch
                        refreshNutritionSummary()
                    }
                } else {
                    showMealDetailsDialog(meal)
                }
            },
            onMealLongClick = { meal ->
                if (dayOffset == 0) {
                    showTodayMealOptionsDialog(meal)
                } else {
                    showMealDetailsDialog(meal)
                }
            }
        )

        binding.rvMeals.layoutManager = LinearLayoutManager(requireContext())
        binding.rvMeals.adapter = mealAdapter

        binding.btnBack.setOnClickListener {
            (activity as? MainActivity)?.selectNavigationTab(R.id.nav_home)
        }

        binding.btnLogMeal.setOnClickListener {
            if (dayOffset != 0) return@setOnClickListener
            val intent = Intent(requireContext(), MealScannerActivity::class.java).apply {
                putExtra(MealScannerActivity.EXTRA_DATE_KEY, FitNestRepository.todayDateKey())
            }
            scannerLauncher.launch(intent)
        }

        binding.btnPrevDay.setOnClickListener {
            if (dayOffset > minDayOffset) {
                dayOffset -= 1
                loadMealsForCurrentDay()
            }
        }

        binding.btnNextDay.setOnClickListener {
            if (dayOffset < 0) {
                dayOffset += 1
                loadMealsForCurrentDay()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadMealsForCurrentDay()
        val main = activity as? MainActivity
        val requestedMealType = main?.pendingMealType
        if (!requestedMealType.isNullOrBlank()) {
            main.pendingMealType = null
            dayOffset = 0
            val intent = Intent(requireContext(), MealScannerActivity::class.java).apply {
                putExtra(MealScannerActivity.EXTRA_DATE_KEY, FitNestRepository.todayDateKey())
                putExtra(MealScannerActivity.EXTRA_MEAL_TYPE, requestedMealType)
            }
            scannerLauncher.launch(intent)
        }
    }

    private fun loadMealsForCurrentDay() {
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (_binding == null || !isAdded) return@launch

            minDayOffset = FitNestRepository.dayOffsetFromDateKey(profile.registrationDate)
            dayOffset = dayOffset.coerceIn(minDayOffset, 0)

            val isToday = dayOffset == 0
            val dateKey = FitNestRepository.dateKeyForOffset(dayOffset)
            binding.tvCurrentDate.text = FitNestRepository.formatDisplayDate(dayOffset)
            binding.btnPrevDay.visibility = if (dayOffset > minDayOffset) View.VISIBLE else View.INVISIBLE
            binding.btnNextDay.visibility = if (dayOffset < 0) View.VISIBLE else View.INVISIBLE

            mealAdapter.allowCompletionToggle = isToday
            binding.btnLogMeal.isEnabled = isToday
            binding.btnLogMeal.alpha = if (isToday) 1.0f else 0.45f
            binding.btnLogMeal.text = if (isToday) "+ Log this Meal" else "Log Meal (Today Only)"

            calorieGoal = profile.dailyCalorieGoal.coerceAtLeast(1200)
            val macros = UserProfile.calculateRecommendedMacros(
                dailyCalories = calorieGoal,
                weightKg = profile.weightKg,
                fitnessGoal = profile.fitnessGoal
            )
            targetProtein = macros.first
            targetCarbs = macros.second
            targetFat = macros.third
            val meals = repo.getMealsForDate(dateKey)
            if (_binding == null || !isAdded) return@launch

            binding.tvEmptyMealsSubtitle.text = if (isToday) {
                "Tap '+ Log this Meal' below to scan or enter your meal."
            } else {
                "No scanned meals logged for this day."
            }

            currentMealsCache = meals
            mealAdapter.updateMeals(meals)
            binding.cardEmptyMeals.visibility = if (meals.isEmpty()) View.VISIBLE else View.GONE
            refreshNutritionSummary()
        }
    }

    private var currentMealsCache: List<DailyMeal> = emptyList()

    private fun refreshNutritionSummary() {
        if (_binding == null) return
        val completed = currentMealsCache.filter { it.isCompleted }
        val kcal = completed.sumOf { it.caloriesKcal }
        val protein = completed.sumOf { it.proteinGrams }
        val carbs = completed.sumOf { it.carbsGrams }
        val fat = completed.sumOf { it.fatGrams }

        binding.tvDietCaloriesSummary.text = "$kcal / $calorieGoal kcal"
        binding.progressDietCalories.max = calorieGoal
        binding.progressDietCalories.progress = kcal.coerceAtMost(calorieGoal)
        binding.tvDietMacrosSummary.text =
            "Protein: $protein/${targetProtein}g  •  Carbs: $carbs/${targetCarbs}g  •  Fat: $fat/${targetFat}g"
    }

    private fun showTodayMealOptionsDialog(meal: DailyMeal) {
        val options = arrayOf("View Macros & Micros", "Remove Meal")
        AlertDialog.Builder(requireContext())
            .setTitle(meal.mealType)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showMealDetailsDialog(meal)
                    1 -> confirmDeleteMeal(meal)
                }
            }
            .show()
    }

    private fun showMealDetailsDialog(meal: DailyMeal) {
        val details = buildString {
            append("${meal.description}\n")
            if (meal.items.isNotEmpty()) {
                append("Items: ${meal.items.joinToString(", ")}\n")
            }
            append("\nCalories: ${meal.caloriesKcal} kcal\n")
            append("Macros: Protein ${meal.proteinGrams}g • Carbs ${meal.carbsGrams}g • Fat ${meal.fatGrams}g\n")
            append(
                "Micros: Fiber ${meal.fiberGrams}g • Sugar ${meal.sugarGrams}g • " +
                    "Sodium ${meal.sodiumMg}mg • Potassium ${meal.potassiumMg}mg • " +
                    "Calcium ${meal.calciumMg}mg • Iron ${meal.ironMg}mg • Vit C ${meal.vitaminCMg}mg"
            )
            if (meal.aiConfidence != null) {
                append("\n\nAI Confidence: ${meal.aiConfidence}%")
            }
            if (!meal.aiAdvice.isNullOrBlank()) {
                append("\nAI Insight: ${meal.aiAdvice}")
            }
        }
        AlertDialog.Builder(requireContext())
            .setTitle("${meal.mealType} Nutrition")
            .setMessage(details)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun confirmDeleteMeal(meal: DailyMeal) {
        AlertDialog.Builder(requireContext())
            .setTitle("Remove Meal")
            .setMessage("Remove \"${meal.description}\" from this day's log?")
            .setPositiveButton("Remove") { _, _ ->
                val dateKey = FitNestRepository.dateKeyForOffset(dayOffset)
                viewLifecycleOwner.lifecycleScope.launch {
                    repo.deleteMeal(dateKey, meal.id)
                    if (_binding == null || !isAdded) return@launch
                    loadMealsForCurrentDay()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
