package com.example.fitnest.ui.fragments.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.fitnest.databinding.FragmentPlanSummaryBinding
import com.example.fitnest.model.UserProfile
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

class PlanSummaryFragment : Fragment() {

    private var _binding: FragmentPlanSummaryBinding? = null
    private val binding get() = _binding!!

    private val host: PlanSetupHost?
        get() = activity as? PlanSetupHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val setupHost = host ?: return
        val draft = setupHost.draft

        val recommendedKcal = UserProfile.calculateRecommendedCalories(
            age = draft.age,
            gender = draft.gender,
            weightKg = draft.weightKg,
            heightCm = draft.heightCm,
            activityLevel = draft.activityLevel,
            fitnessGoal = draft.fitnessGoal
        )
        val (proteinG, carbsG, fatG) = UserProfile.calculateRecommendedMacros(
            dailyCalories = recommendedKcal,
            weightKg = draft.weightKg,
            fitnessGoal = draft.fitnessGoal
        )

        val bmi = if (draft.heightCm > 0.0 && draft.weightKg > 0.0) {
            (draft.weightKg / (draft.heightCm / 100.0).pow(2) * 10.0).roundToInt() / 10.0
        } else {
            0.0
        }
        val bmiCategory = when {
            bmi <= 0.0 -> "Not Set"
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val waterMl = (draft.weightKg * 35.0).roundToInt()
        val nf = NumberFormat.getIntegerInstance(Locale.US)

        binding.tvCalculatedCalories.text = "${nf.format(recommendedKcal)} kcal / day"
        val goalNote = when (draft.fitnessGoal) {
            "Lose Weight" -> "450 kcal deficit for steady fat loss"
            "Build Muscle" -> "300 kcal surplus for lean muscle growth"
            "Improve Stamina" -> "150 kcal boost to fuel endurance"
            else -> "maintenance balance for your daily energy"
        }
        binding.tvCalorieReasoning.text =
            "Based on ${draft.activityLevel} TDEE with $goalNote."

        binding.tvMacroProtein.text = "${proteinG}g"
        binding.tvMacroCarbs.text = "${carbsG}g"
        binding.tvMacroFat.text = "${fatG}g"

        binding.tvSummaryBmi.text = String.format(Locale.US, "%.1f", bmi)
        binding.tvSummaryBmiCategory.text = bmiCategory
        binding.tvSummaryWater.text = "${nf.format(waterMl)} ml"

        binding.tvSummaryGoal.text = "Goal: ${draft.fitnessGoal}"
        binding.tvSummaryDiet.text = "Diet: ${draft.dietPreference}"
        binding.tvSummaryWorkout.text =
            "Workout: ${draft.workoutPreference} • ${draft.workoutFrequencyPerWeek} days/week"
        binding.tvSummaryActivity.text = "Activity Level: ${draft.activityLevel}"
        binding.tvSummaryWeightGoal.text = String.format(
            Locale.US,
            "Weight: %.1f kg → Target: %.1f kg",
            draft.weightKg,
            draft.targetWeightKg
        )

        val defaultCta = if (setupHost.isEditMode) "Save Preferences" else "Save & Start Journey"
        binding.btnSavePlan.text = defaultCta
        binding.btnSavePlan.setOnClickListener {
            binding.btnSavePlan.isEnabled = false
            binding.btnSavePlan.text = "Saving Plan..."
            setupHost.submitPlan {
                if (_binding != null && isAdded) {
                    binding.btnSavePlan.isEnabled = true
                    binding.btnSavePlan.text = defaultCta
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
