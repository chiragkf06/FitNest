package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityProgressBinding
import com.example.fitnest.model.UserProfile
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class ProgressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProgressBinding
    private lateinit var repo: FitNestRepository
    private var currentProfile: UserProfile? = null
    private var weeklyCalorieHistory: List<Pair<String, Int>> = emptyList()
    private var monthlyCalorieHistory: List<Pair<String, Int>> = emptyList()
    private var yearlyCalorieHistory: List<Pair<String, Int>> = emptyList()
    private var selectedPeriod: String = "Week"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProgressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnShare.setOnClickListener {
            val profile = currentProfile
            val workouts = profile?.weeklyWorkouts ?: 0
            val steps = NumberFormat.getNumberInstance(Locale.US).format(profile?.weeklySteps ?: 0)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "My FitNest Progress")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "I completed $workouts workouts and $steps steps this week on FitNest! (${profile?.xp ?: 0} XP)"
                )
            }
            try {
                startActivity(Intent.createChooser(shareIntent, "Share Progress"))
            } catch (_: Exception) {
                AlertDialog.Builder(this)
                    .setTitle("Share Progress")
                    .setMessage("No sharing app is available on this device.")
                    .setPositiveButton("OK", null)
                    .show()
            }
        }

        binding.cardWeightTrend.setOnClickListener {
            showUpdateWeightDialog()
        }

        setupTabs()

        // Immediately render cached snapshot so chart is visible without blocking on network
        currentProfile = repo.session.getCachedProfile() ?: UserProfile()
        weeklyCalorieHistory = repo.getCachedWeeklyCaloriesHistory()
        currentProfile?.let { bindWeightTrend(it) }
        applyPeriodData(selectedPeriod)

        observeRealtimeUpdates()
    }

    override fun onResume() {
        super.onResume()
        loadProgressData()
    }

    private fun observeRealtimeUpdates() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                repo.profileFlow.collect { liveProfile ->
                    if (liveProfile != null && !isFinishing && !isDestroyed) {
                        currentProfile = liveProfile
                        bindWeightTrend(liveProfile)
                        applyPeriodData(selectedPeriod)
                    }
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                repo.todayMealsFlow.collect { todayMeals ->
                    if (!isFinishing && !isDestroyed && weeklyCalorieHistory.isNotEmpty()) {
                        val todayKcal = todayMeals.filter { it.isCompleted }.sumOf { it.caloriesKcal }
                        val updatedWeekly = weeklyCalorieHistory.toMutableList()
                        val lastIdx = updatedWeekly.lastIndex
                        if (lastIdx >= 0 && updatedWeekly[lastIdx].second != todayKcal) {
                            updatedWeekly[lastIdx] = updatedWeekly[lastIdx].first to todayKcal
                            weeklyCalorieHistory = updatedWeekly
                            applyPeriodData(selectedPeriod)
                        }
                    }
                }
            }
        }
    }

    private fun loadProgressData() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (isFinishing || isDestroyed) return@launch
            currentProfile = profile
            bindWeightTrend(profile)
            applyPeriodData(selectedPeriod)

            val progress = repo.getCalorieProgressData()
            if (isFinishing || isDestroyed) return@launch
            weeklyCalorieHistory = progress.weekly
            monthlyCalorieHistory = progress.monthly
            yearlyCalorieHistory = progress.yearly
            applyPeriodData(selectedPeriod)
        }
    }

    private fun bindWeightTrend(profile: UserProfile) {
        val isImperial = repo.session.isImperialUnits()
        val unitLabel = if (isImperial) "lbs" else "kg"
        fun toDisplay(kg: Double): Double = if (isImperial) kg * 2.2046226 else kg

        binding.tvWeightCurrent.text = if (profile.weightKg > 0.0) {
            String.format(Locale.US, "%.1f %s", toDisplay(profile.weightKg), unitLabel)
        } else {
            "-- $unitLabel"
        }
        val history = profile.weightHistory
        binding.tvWeightDelta.text = when {
            history.size >= 2 -> {
                val delta = toDisplay(history.last().weightKg - history.first().weightKg)
                val sign = if (delta > 0) "+" else ""
                String.format(Locale.US, "%s%.1f %s", sign, delta, unitLabel)
            }
            history.size == 1 -> "Starting weight"
            else -> "No logs yet"
        }

        if (history.isEmpty()) {
            binding.layoutWeightDays.visibility = View.GONE
            return
        }
        binding.layoutWeightDays.visibility = View.VISIBLE

        val childCount = binding.layoutWeightDays.childCount
        for (i in 0 until childCount) {
            val tv = binding.layoutWeightDays.getChildAt(i) as? TextView ?: continue
            val entry = history.getOrNull(i)
            if (entry != null) {
                tv.visibility = View.VISIBLE
                tv.text = String.format(Locale.US, "%.1f\n%s", toDisplay(entry.weightKg), entry.dayLabel)
            } else {
                tv.visibility = View.INVISIBLE
            }
        }
    }

    private fun setupTabs() {
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.bg_pill_green)
        val normalBg = ContextCompat.getDrawable(this, R.drawable.bg_pill_gray)
        val whiteColor = ContextCompat.getColor(this, R.color.white)
        val mutedColor = ContextCompat.getColor(this, R.color.text_secondary)

        fun updateTabs(selectedTab: View, period: String) {
            selectedPeriod = period
            binding.tabWeek.background = if (selectedTab == binding.tabWeek) selectedBg else normalBg
            binding.tabWeek.setTextColor(if (selectedTab == binding.tabWeek) whiteColor else mutedColor)

            binding.tabMonth.background = if (selectedTab == binding.tabMonth) selectedBg else normalBg
            binding.tabMonth.setTextColor(if (selectedTab == binding.tabMonth) whiteColor else mutedColor)

            binding.tabYear.background = if (selectedTab == binding.tabYear) selectedBg else normalBg
            binding.tabYear.setTextColor(if (selectedTab == binding.tabYear) whiteColor else mutedColor)

            applyPeriodData(period)
        }

        binding.tabWeek.setOnClickListener { updateTabs(it, "Week") }
        binding.tabMonth.setOnClickListener { updateTabs(it, "Month") }
        binding.tabYear.setOnClickListener { updateTabs(it, "Year") }
    }

    private fun applyPeriodData(period: String) {
        val profile = currentProfile ?: UserProfile()
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val series = when (period) {
            "Month" -> monthlyCalorieHistory.ifEmpty {
                listOf("Wk 1" to 0, "Wk 2" to 0, "Wk 3" to 0, "Wk 4" to 0)
            }
            "Year" -> yearlyCalorieHistory.ifEmpty {
                monthlyCalorieHistory.ifEmpty {
                    listOf("Wk 1" to 0, "Wk 2" to 0, "Wk 3" to 0, "Wk 4" to 0)
                }
            }
            else -> weeklyCalorieHistory
        }
        val labels = if (series.isNotEmpty()) {
            series.map { it.first }.toTypedArray()
        } else {
            arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        }
        val points = if (series.isNotEmpty()) {
            series.map { it.second.toFloat() }.toFloatArray()
        } else {
            FloatArray(labels.size) { 0f }
        }
        val activeDays = points.filter { it > 0f }
        val avg = if (activeDays.isNotEmpty()) activeDays.average().roundToInt() else 0
        val maxVal = (points.maxOrNull() ?: 0f)
        val maxChart = maxOf(profile.dailyCalorieGoal.toFloat(), maxVal + 200f, 1500f)

        binding.tvAvgCalories.text = when {
            avg <= 0 -> "0 kcal (Log meals to track)"
            period == "Month" -> "4-Wk Avg. $avg kcal"
            period == "Year" -> "6-Mo Avg. $avg kcal"
            else -> "Avg. $avg kcal"
        }
        binding.progressChartView.setChartData(points, labels, 0f, maxChart)

        val periodLabel = when (period) {
            "Month" -> "Current Week / Month"
            "Year" -> "Current Week / Year"
            else -> "This Week"
        }
        binding.tvWorkoutsCount.text = profile.weeklyWorkouts.toString()
        binding.tvWorkoutsPeriod.text = periodLabel
        binding.tvStepsCount.text = nf.format(profile.weeklySteps)
        binding.tvStepsPeriod.text = periodLabel
    }

    private fun showUpdateWeightDialog() {
        val profile = currentProfile ?: return
        val isImperial = repo.session.isImperialUnits()
        val unitLabel = if (isImperial) "lbs" else "kg"
        val displayWeight = if (isImperial) profile.weightKg * 2.2046226 else profile.weightKg
        val input = EditText(this).apply {
            hint = "Current weight ($unitLabel)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            if (profile.weightKg > 0.0) {
                setText(String.format(Locale.US, "%.1f", displayWeight))
            }
            setPadding(48, 28, 48, 16)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Log Today's Weight")
            .setView(input)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val entered = input.text.toString().toDoubleOrNull()
                val weightKg = if (entered != null && isImperial) entered * 0.45359237 else entered
                if (weightKg == null || weightKg !in 25.0..300.0) {
                    input.error = if (isImperial) "Enter a valid weight (55-660 lbs)" else "Enter a valid weight (25-300 kg)"
                    input.requestFocus()
                    return@setOnClickListener
                }
                dialog.dismiss()
                lifecycleScope.launch {
                    val updated = repo.updateBodyMetrics(weightKg, profile.heightCm)
                    if (isFinishing || isDestroyed) return@launch
                    currentProfile = updated
                    bindWeightTrend(updated)
                }
            }
        }
        dialog.show()
    }
}
