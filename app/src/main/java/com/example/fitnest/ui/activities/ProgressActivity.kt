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
import androidx.lifecycle.lifecycleScope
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
    private var todayCalories: Int = 0
    private var weeklyCalorieHistory: List<Pair<String, Int>> = emptyList()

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
        loadProgressData()
    }

    private fun loadProgressData() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            val history = repo.getWeeklyCaloriesHistory()
            if (isFinishing || isDestroyed) return@launch
            weeklyCalorieHistory = history
            todayCalories = history.lastOrNull()?.second ?: 0
            currentProfile = profile
            bindWeightTrend(profile)
            applyPeriodData("Week")
        }
    }

    private fun bindWeightTrend(profile: UserProfile) {
        binding.tvWeightCurrent.text = if (profile.weightKg > 0.0) {
            String.format(Locale.US, "%.1f kg", profile.weightKg)
        } else {
            "-- kg"
        }
        val history = profile.weightHistory
        binding.tvWeightDelta.text = when {
            history.size >= 2 -> {
                val delta = history.last().weightKg - history.first().weightKg
                val sign = if (delta > 0) "+" else ""
                String.format(Locale.US, "%s%.1f kg", sign, delta)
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
                tv.text = String.format(Locale.US, "%.1f\n%s", entry.weightKg, entry.dayLabel)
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
        val labels = if (weeklyCalorieHistory.size == 7) {
            weeklyCalorieHistory.map { it.first }.toTypedArray()
        } else {
            arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        }
        val weekPoints = if (weeklyCalorieHistory.size == 7) {
            weeklyCalorieHistory.map { it.second.toFloat() }.toFloatArray()
        } else {
            FloatArray(7) { 0f }
        }
        val activeDays = weekPoints.filter { it > 0f }
        val avg = if (activeDays.isNotEmpty()) activeDays.average().roundToInt() else 0
        val maxVal = (weekPoints.maxOrNull() ?: 0f)
        val maxChart = maxOf(profile.dailyCalorieGoal.toFloat(), maxVal + 200f, 1500f)

        binding.tvAvgCalories.text = if (avg > 0) "Avg. $avg kcal" else "No calories logged yet"
        binding.progressChartView.setChartData(
            weekPoints,
            labels,
            0f,
            maxChart
        )

        val periodLabel = when (period) {
            "Month" -> "Logged (Current Week)"
            "Year" -> "Logged (Current Week)"
            else -> "This Week"
        }
        binding.tvWorkoutsCount.text = profile.weeklyWorkouts.toString()
        binding.tvWorkoutsPeriod.text = periodLabel
        binding.tvStepsCount.text = nf.format(profile.weeklySteps)
        binding.tvStepsPeriod.text = periodLabel
    }

    private fun showUpdateWeightDialog() {
        val profile = currentProfile ?: return
        val input = EditText(this).apply {
            hint = "Current weight (kg)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(profile.weightKg.toString())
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
                val weight = input.text.toString().toDoubleOrNull()
                if (weight == null || weight !in 25.0..300.0) {
                    input.error = "Enter a valid weight (25-300 kg)"
                    input.requestFocus()
                    return@setOnClickListener
                }
                dialog.dismiss()
                lifecycleScope.launch {
                    val updated = repo.updateBodyMetrics(weight, profile.heightCm)
                    if (isFinishing || isDestroyed) return@launch
                    currentProfile = updated
                    bindWeightTrend(updated)
                }
            }
        }
        dialog.show()
    }
}
