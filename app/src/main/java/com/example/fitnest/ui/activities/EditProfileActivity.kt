package com.example.fitnest.ui.activities

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityEditProfileBinding
import com.example.fitnest.model.UserProfile
import kotlinx.coroutines.launch
import java.util.Locale

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var repo: FitNestRepository
    private var loadedProfile: UserProfile? = null
    private var isImperial: Boolean = false

    private val genderOptions = listOf("Male", "Female", "Other")
    private val goalOptions = listOf("Lose Weight", "Build Muscle", "Maintain Fitness", "Improve Stamina")
    private val activityOptions = listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active")
    private val dietOptions = listOf("Veg", "Non-Veg", "Vegan")
    private val workoutOptions = listOf("Gym", "Home Workout", "Both")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        isImperial = repo.session.isImperialUnits()

        binding.btnBack.setOnClickListener { finish() }

        setupSpinner(binding.spinnerGender, genderOptions)
        setupSpinner(binding.spinnerGoal, goalOptions)
        setupSpinner(binding.spinnerActivity, activityOptions)
        setupSpinner(binding.spinnerDiet, dietOptions)
        setupSpinner(binding.spinnerWorkout, workoutOptions)

        if (isImperial) {
            binding.tvWeightLabel.text = "Weight (lbs)"
            binding.tvHeightLabel.text = "Height (in)"
            binding.tvTargetWeightLabel.text = "Target (lbs)"
        } else {
            binding.tvWeightLabel.text = "Weight (kg)"
            binding.tvHeightLabel.text = "Height (cm)"
            binding.tvTargetWeightLabel.text = "Target (kg)"
        }

        binding.btnSaveProfile.setOnClickListener { saveChanges() }

        loadExistingProfile()
    }

    private fun setupSpinner(spinner: Spinner, options: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinner.adapter = adapter
    }

    private fun selectSpinnerValue(spinner: Spinner, options: List<String>, value: String) {
        val idx = options.indexOfFirst { it.equals(value, ignoreCase = true) }
        if (idx >= 0) spinner.setSelection(idx)
    }

    private fun loadExistingProfile() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (isFinishing || isDestroyed) return@launch
            loadedProfile = profile
            bindExisting(profile)
        }
    }

    private fun bindExisting(profile: UserProfile) {
        binding.etName.setText(profile.name)
        binding.tvEmailValue.text = profile.email.ifBlank { "Not available" }
        binding.etMobileNumber.setText(profile.mobileNumber)
        binding.etCity.setText(profile.city)
        binding.etAddress.setText(profile.address)
        if (profile.age > 0) {
            binding.etAge.setText(profile.age.toString())
        }
        if (profile.weightKg > 0.0) {
            val w = if (isImperial) profile.weightKg * 2.2046226 else profile.weightKg
            binding.etWeight.setText(String.format(Locale.US, "%.1f", w))
        }
        if (profile.heightCm > 0.0) {
            val h = if (isImperial) profile.heightCm / 2.54 else profile.heightCm
            binding.etHeight.setText(String.format(Locale.US, "%.1f", h))
        }
        if (profile.targetWeightKg > 0.0) {
            val tw = if (isImperial) profile.targetWeightKg * 2.2046226 else profile.targetWeightKg
            binding.etTargetWeight.setText(String.format(Locale.US, "%.1f", tw))
        }
        selectSpinnerValue(binding.spinnerGender, genderOptions, profile.gender)
        selectSpinnerValue(binding.spinnerGoal, goalOptions, profile.fitnessGoal)
        selectSpinnerValue(binding.spinnerActivity, activityOptions, profile.activityLevel)
        selectSpinnerValue(binding.spinnerDiet, dietOptions, profile.dietPreference)
        selectSpinnerValue(binding.spinnerWorkout, workoutOptions, profile.workoutPreference)
    }

    private fun saveChanges() {
        val name = binding.etName.text.toString().trim()
        if (name.length < 2) {
            binding.etName.error = "Enter at least 2 characters"
            binding.etName.requestFocus()
            return
        }

        val mobile = binding.etMobileNumber.text.toString().trim()
        if (mobile.isNotEmpty()) {
            val digitsOnly = mobile.filter { it.isDigit() }
            if (digitsOnly.length !in 7..15) {
                binding.etMobileNumber.error = "Enter a valid mobile number (7-15 digits)"
                binding.etMobileNumber.requestFocus()
                return
            }
        }

        val city = binding.etCity.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()

        val ageText = binding.etAge.text.toString().trim()
        val age = if (ageText.isEmpty()) {
            loadedProfile?.age ?: 0
        } else {
            val parsed = ageText.toIntOrNull()
            if (parsed == null || parsed !in 13..100) {
                binding.etAge.error = "Enter age between 13 and 100"
                binding.etAge.requestFocus()
                return
            }
            parsed
        }

        val weightText = binding.etWeight.text.toString().trim()
        val weightKg = if (weightText.isEmpty()) {
            loadedProfile?.weightKg ?: 0.0
        } else {
            val raw = weightText.toDoubleOrNull()
            val kg = if (raw != null && isImperial) raw * 0.45359237 else raw
            if (kg == null || kg !in 25.0..300.0) {
                binding.etWeight.error = if (isImperial) "55-660 lbs" else "25-300 kg"
                binding.etWeight.requestFocus()
                return
            }
            kg
        }

        val heightText = binding.etHeight.text.toString().trim()
        val heightCm = if (heightText.isEmpty()) {
            loadedProfile?.heightCm ?: 0.0
        } else {
            val raw = heightText.toDoubleOrNull()
            val cm = if (raw != null && isImperial) raw * 2.54 else raw
            if (cm == null || cm !in 90.0..250.0) {
                binding.etHeight.error = if (isImperial) "35-98 in" else "90-250 cm"
                binding.etHeight.requestFocus()
                return
            }
            cm
        }

        val targetText = binding.etTargetWeight.text.toString().trim()
        val targetWeightKg = if (targetText.isEmpty()) {
            loadedProfile?.targetWeightKg ?: 0.0
        } else {
            val raw = targetText.toDoubleOrNull()
            val kg = if (raw != null && isImperial) raw * 0.45359237 else raw
            if (kg == null || kg !in 25.0..300.0) {
                binding.etTargetWeight.error = if (isImperial) "55-660 lbs" else "25-300 kg"
                binding.etTargetWeight.requestFocus()
                return
            }
            kg
        }

        val gender = binding.spinnerGender.selectedItem?.toString().orEmpty()
        val goal = binding.spinnerGoal.selectedItem?.toString().orEmpty()
        val activity = binding.spinnerActivity.selectedItem?.toString().orEmpty()
        val diet = binding.spinnerDiet.selectedItem?.toString().orEmpty()
        val workout = binding.spinnerWorkout.selectedItem?.toString().orEmpty()

        binding.btnSaveProfile.isEnabled = false
        binding.progressSave.visibility = View.VISIBLE

        lifecycleScope.launch {
            repo.updateFullProfile(
                name = name,
                mobileNumber = mobile,
                city = city,
                address = address,
                age = age,
                gender = gender,
                weightKg = weightKg,
                heightCm = heightCm,
                targetWeightKg = targetWeightKg,
                fitnessGoal = goal,
                dietPreference = diet,
                workoutPreference = workout,
                activityLevel = activity
            )
            if (isFinishing || isDestroyed) return@launch
            binding.progressSave.visibility = View.GONE
            binding.btnSaveProfile.isEnabled = true
            Toast.makeText(this@EditProfileActivity, "Profile updated", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
