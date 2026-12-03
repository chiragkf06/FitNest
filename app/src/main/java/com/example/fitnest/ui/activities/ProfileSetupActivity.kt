package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.MainActivity
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityProfileSetupBinding
import com.example.fitnest.model.UserProfile
import com.example.fitnest.ui.fragments.setup.PlanActivityFragment
import com.example.fitnest.ui.fragments.setup.PlanDietFragment
import com.example.fitnest.ui.fragments.setup.PlanGoalFragment
import com.example.fitnest.ui.fragments.setup.PlanMetricsFragment
import com.example.fitnest.ui.fragments.setup.PlanSetupDraft
import com.example.fitnest.ui.fragments.setup.PlanSetupHost
import com.example.fitnest.ui.fragments.setup.PlanSummaryFragment
import com.example.fitnest.ui.fragments.setup.PlanWorkoutFragment
import com.example.fitnest.utils.BackPressExitHelper
import kotlinx.coroutines.launch

class ProfileSetupActivity : AppCompatActivity(), PlanSetupHost {

    private lateinit var binding: ActivityProfileSetupBinding
    private lateinit var repo: FitNestRepository

    override val draft = PlanSetupDraft()
    override var isEditMode: Boolean = false
        private set

    private var currentStep = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        isEditMode = intent.getBooleanExtra(EXTRA_EDIT_MODE, false)

        binding.tvSetupHeader.text = if (isEditMode) "Update Fitness Plan" else "Personalize Your Plan"

        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentStep > 0) {
                    goToPreviousStep()
                } else if (isEditMode) {
                    finish()
                } else {
                    BackPressExitHelper.showExitDialog(this@ProfileSetupActivity)
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        if (savedInstanceState != null) {
            restoreState(savedInstanceState)
            updateStepChrome()
        } else {
            if (isEditMode) {
                repo.session.getCachedProfile()?.let { applyProfileToDraft(it) }
                showStep(step = 0, forward = true, addToContainer = true)
                prefillFromRemoteProfile()
            } else {
                showStep(step = 0, forward = true, addToContainer = true)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_STEP, currentStep)
        outState.putString(KEY_GOAL, draft.fitnessGoal)
        outState.putString(KEY_DIET, draft.dietPreference)
        outState.putString(KEY_WORKOUT, draft.workoutPreference)
        outState.putInt(KEY_FREQ, draft.workoutFrequencyPerWeek)
        outState.putString(KEY_ACTIVITY, draft.activityLevel)
        outState.putString(KEY_GENDER, draft.gender)
        outState.putInt(KEY_AGE, draft.age)
        outState.putDouble(KEY_HEIGHT, draft.heightCm)
        outState.putDouble(KEY_WEIGHT, draft.weightKg)
        outState.putDouble(KEY_TARGET_WEIGHT, draft.targetWeightKg)
    }

    private fun restoreState(state: Bundle) {
        currentStep = state.getInt(KEY_STEP, 0).coerceIn(0, TOTAL_STEPS - 1)
        draft.fitnessGoal = state.getString(KEY_GOAL, "")
        draft.dietPreference = state.getString(KEY_DIET, "")
        draft.workoutPreference = state.getString(KEY_WORKOUT, "")
        draft.workoutFrequencyPerWeek = state.getInt(KEY_FREQ, 0)
        draft.activityLevel = state.getString(KEY_ACTIVITY, "")
        draft.gender = state.getString(KEY_GENDER, "")
        draft.age = state.getInt(KEY_AGE, 0)
        draft.heightCm = state.getDouble(KEY_HEIGHT, 0.0)
        draft.weightKg = state.getDouble(KEY_WEIGHT, 0.0)
        draft.targetWeightKg = state.getDouble(KEY_TARGET_WEIGHT, 0.0)
    }

    private fun prefillFromRemoteProfile() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (isFinishing || isDestroyed) return@launch
            val hadGoal = draft.fitnessGoal.isNotBlank()
            applyProfileToDraft(profile)
            if (!hadGoal && currentStep == 0) {
                showStep(step = 0, forward = true, addToContainer = true)
            }
        }
    }

    private fun applyProfileToDraft(profile: UserProfile) {
        if (draft.fitnessGoal.isBlank()) draft.fitnessGoal = profile.fitnessGoal
        if (draft.dietPreference.isBlank()) draft.dietPreference = profile.dietPreference
        if (draft.workoutPreference.isBlank()) draft.workoutPreference = profile.workoutPreference
        if (draft.workoutFrequencyPerWeek == 0 && profile.workoutFrequencyPerWeek in 2..7) {
            draft.workoutFrequencyPerWeek = profile.workoutFrequencyPerWeek
        }
        if (draft.activityLevel.isBlank()) draft.activityLevel = profile.activityLevel
        if (draft.gender.isBlank()) draft.gender = profile.gender
        if (draft.age == 0 && profile.age > 0) draft.age = profile.age
        if (draft.heightCm == 0.0 && profile.heightCm > 0.0) draft.heightCm = profile.heightCm
        if (draft.weightKg == 0.0 && profile.weightKg > 0.0) draft.weightKg = profile.weightKg
        if (draft.targetWeightKg == 0.0 && profile.targetWeightKg > 0.0) {
            draft.targetWeightKg = profile.targetWeightKg
        }
    }

    override fun goToNextStep() {
        if (currentStep < TOTAL_STEPS - 1) {
            showStep(step = currentStep + 1, forward = true, addToContainer = false)
        }
    }

    private fun goToPreviousStep() {
        if (currentStep > 0) {
            showStep(step = currentStep - 1, forward = false, addToContainer = false)
        }
    }

    private fun showStep(step: Int, forward: Boolean, addToContainer: Boolean) {
        currentStep = step.coerceIn(0, TOTAL_STEPS - 1)
        updateStepChrome()

        val fragment: Fragment = when (currentStep) {
            0 -> PlanGoalFragment()
            1 -> PlanDietFragment()
            2 -> PlanWorkoutFragment()
            3 -> PlanActivityFragment()
            4 -> PlanMetricsFragment()
            else -> PlanSummaryFragment()
        }

        val tx = supportFragmentManager.beginTransaction()
        if (!addToContainer) {
            if (forward) {
                tx.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
            } else {
                tx.setCustomAnimations(R.anim.slide_in_left, R.anim.slide_out_right)
            }
        }
        tx.replace(R.id.setupFragmentContainer, fragment, "step_$currentStep")
        tx.commit()
    }

    private fun updateStepChrome() {
        binding.tvStepBadge.text = "${currentStep + 1} / $TOTAL_STEPS"
        val progressPercent = ((currentStep + 1) * 100) / TOTAL_STEPS
        binding.progressSetup.setProgressCompat(progressPercent, true)
        binding.btnBack.visibility = if (currentStep > 0 || isEditMode) View.VISIBLE else View.INVISIBLE
    }

    override fun submitPlan(onError: () -> Unit) {
        val calorieGoal = UserProfile.calculateRecommendedCalories(
            age = draft.age,
            gender = draft.gender,
            weightKg = draft.weightKg,
            heightCm = draft.heightCm,
            activityLevel = draft.activityLevel,
            fitnessGoal = draft.fitnessGoal
        )

        lifecycleScope.launch {
            try {
                repo.completeProfileSetup(
                    fitnessGoal = draft.fitnessGoal,
                    dietPreference = draft.dietPreference,
                    workoutPreference = draft.workoutPreference,
                    workoutFrequencyPerWeek = draft.workoutFrequencyPerWeek,
                    activityLevel = draft.activityLevel,
                    gender = draft.gender,
                    age = draft.age,
                    weightKg = draft.weightKg,
                    heightCm = draft.heightCm,
                    targetWeightKg = draft.targetWeightKg,
                    dailyCalorieGoal = calorieGoal
                )
                if (isFinishing || isDestroyed) return@launch

                if (isEditMode) {
                    finish()
                } else {
                    val intent = Intent(this@ProfileSetupActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finishAffinity()
                }
            } catch (e: Exception) {
                if (!isFinishing && !isDestroyed) {
                    AlertDialog.Builder(this@ProfileSetupActivity)
                        .setTitle("Could Not Save Plan")
                        .setMessage(e.localizedMessage ?: "Failed to save plan. Please try again.")
                        .setPositiveButton("OK", null)
                        .show()
                    onError()
                }
            }
        }
    }

    companion object {
        const val EXTRA_EDIT_MODE = "extra_edit_mode"
        private const val TOTAL_STEPS = 6

        private const val KEY_STEP = "step"
        private const val KEY_GOAL = "goal"
        private const val KEY_DIET = "diet"
        private const val KEY_WORKOUT = "workout"
        private const val KEY_FREQ = "freq"
        private const val KEY_ACTIVITY = "activity"
        private const val KEY_GENDER = "gender"
        private const val KEY_AGE = "age"
        private const val KEY_HEIGHT = "height"
        private const val KEY_WEIGHT = "weight"
        private const val KEY_TARGET_WEIGHT = "target_weight"
    }
}
