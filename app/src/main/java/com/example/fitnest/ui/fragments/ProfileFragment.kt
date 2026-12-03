package com.example.fitnest.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.FragmentProfileBinding
import com.example.fitnest.model.UserProfile
import com.example.fitnest.ui.activities.AchievementsActivity
import com.example.fitnest.ui.activities.ChallengesActivity
import com.example.fitnest.ui.activities.ProgressActivity
import com.example.fitnest.ui.activities.SettingsActivity
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var repo: FitNestRepository
    private var currentProfile: UserProfile? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repo = FitNestRepository.getInstance(requireContext())

        binding.cardBodyMetrics.setOnClickListener {
            showEditMetricsDialog()
        }

        binding.tvProfileName.setOnClickListener {
            showEditNameDialog()
        }

        binding.menuProgress.tvMenuTitle.text = "Progress"
        binding.menuProgress.ivMenuIcon.setImageResource(R.drawable.ic_trending_up)
        binding.menuProgress.root.setOnClickListener {
            startActivity(Intent(requireContext(), ProgressActivity::class.java))
        }

        binding.menuChallenges.tvMenuTitle.text = "Active Challenges"
        binding.menuChallenges.ivMenuIcon.setImageResource(R.drawable.ic_flag)
        binding.menuChallenges.root.setOnClickListener {
            startActivity(Intent(requireContext(), ChallengesActivity::class.java))
        }

        binding.menuAchievements.tvMenuTitle.text = "My Achievements"
        binding.menuAchievements.ivMenuIcon.setImageResource(R.drawable.ic_emoji_events)
        binding.menuAchievements.root.setOnClickListener {
            startActivity(Intent(requireContext(), AchievementsActivity::class.java))
        }

        binding.menuSettings.tvMenuTitle.text = "Settings"
        binding.menuSettings.ivMenuIcon.setImageResource(R.drawable.ic_settings)
        binding.menuSettings.root.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        binding.menuHelp.tvMenuTitle.text = "Help & Support"
        binding.menuHelp.ivMenuIcon.setImageResource(R.drawable.ic_help)
        binding.menuHelp.root.setOnClickListener {
            val versionName = try {
                requireContext().packageManager
                    .getPackageInfo(requireContext().packageName, 0).versionName ?: "1.0"
            } catch (_: Exception) {
                "1.0"
            }
            AlertDialog.Builder(requireContext())
                .setTitle("FitNest Support")
                .setMessage("Need assistance with workouts, Firebase sync, or the AI Food Scanner?\n\nEmail: support@fitnest.app\nVersion: $versionName")
                .setPositiveButton("OK", null)
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repo.profileFlow.collect { liveProfile ->
                    if (liveProfile != null && _binding != null && isAdded) {
                        currentProfile = liveProfile
                        bindProfile(liveProfile)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun loadProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (_binding == null || !isAdded) return@launch
            currentProfile = profile
            bindProfile(profile)
        }
    }

    private fun bindProfile(profile: UserProfile) {
        binding.tvProfileInitial.text = profile.name.take(1).uppercase().ifEmpty { "A" }
        binding.tvProfileName.text = profile.name
        val level = profile.calculateLevel()
        val targetXp = profile.currentLevelTargetXp()
        binding.tvProfileLevel.text = "Level $level"
        binding.progressLevelXp.max = targetXp
        binding.progressLevelXp.progress = profile.currentLevelProgressXp()
        binding.tvLevelXpText.text = "${profile.xp} / $targetXp XP"

        if (profile.weightKg <= 0.0 || profile.heightCm <= 0.0) {
            binding.tvProfileWeight.text = if (profile.weightKg > 0.0) String.format(Locale.US, "%.1f kg", profile.weightKg) else "--"
            binding.tvProfileHeight.text = if (profile.heightCm > 0.0) "${profile.heightCm.roundToInt()} cm" else "--"
            binding.tvProfileBmi.text = "--"
            binding.tvProfileBmiCategory.text = "BMI (Not Set)"
            return
        }

        val useImperial = repo.session.isImperialUnits()
        if (useImperial) {
            val lbs = (profile.weightKg * 2.20462).roundToInt()
            val inches = (profile.heightCm / 2.54).roundToInt()
            binding.tvProfileWeight.text = "$lbs lbs"
            binding.tvProfileHeight.text = "$inches in"
        } else {
            binding.tvProfileWeight.text = String.format(Locale.US, "%.1f kg", profile.weightKg)
            binding.tvProfileHeight.text = "${profile.heightCm.roundToInt()} cm"
        }

        binding.tvProfileBmi.text = String.format(Locale.US, "%.1f", profile.calculateBmi())
        binding.tvProfileBmiCategory.text = "BMI (${profile.bmiCategory()})"
    }

    private fun showEditMetricsDialog() {
        val profile = currentProfile ?: return
        val isImperial = repo.session.isImperialUnits()
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 24, 56, 8)
        }

        val displayWeight = if (isImperial) profile.weightKg * 2.2046226 else profile.weightKg
        val displayHeight = if (isImperial) profile.heightCm / 2.54 else profile.heightCm

        val etWeight = EditText(requireContext()).apply {
            hint = if (isImperial) "Weight (lbs)" else "Weight (kg)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            if (profile.weightKg > 0.0) {
                setText(String.format(Locale.US, "%.1f", displayWeight))
            }
        }
        val etHeight = EditText(requireContext()).apply {
            hint = if (isImperial) "Height (in)" else "Height (cm)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            if (profile.heightCm > 0.0) {
                setText(String.format(Locale.US, "%.1f", displayHeight))
            }
        }

        container.addView(etWeight)
        container.addView(etHeight)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Update Body Metrics")
            .setView(container)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val enteredWeight = etWeight.text.toString().toDoubleOrNull()
                val enteredHeight = etHeight.text.toString().toDoubleOrNull()
                val weightKg = if (enteredWeight != null && isImperial) enteredWeight * 0.45359237 else enteredWeight
                val heightCm = if (enteredHeight != null && isImperial) enteredHeight * 2.54 else enteredHeight
                if (weightKg == null || weightKg !in 25.0..300.0) {
                    etWeight.error = if (isImperial) "Enter weight (55-660 lbs)" else "Enter weight (25-300 kg)"
                    etWeight.requestFocus()
                    return@setOnClickListener
                }
                if (heightCm == null || heightCm !in 90.0..250.0) {
                    etHeight.error = if (isImperial) "Enter height (35-98 in)" else "Enter height (90-250 cm)"
                    etHeight.requestFocus()
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    val updated = repo.updateBodyMetrics(weightKg, heightCm)
                    if (_binding == null || !isAdded) return@launch
                    currentProfile = updated
                    bindProfile(updated)
                }
            }
        }
        dialog.show()
    }

    private fun showEditNameDialog() {
        val profile = currentProfile ?: return
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 24, 56, 8)
        }

        val etName = EditText(requireContext()).apply {
            hint = "Full Name"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            setText(profile.name)
        }
        container.addView(etName)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Edit Display Name")
            .setView(container)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text.toString().trim()
                if (name.length < 2) {
                    etName.error = "Enter at least 2 characters"
                    etName.requestFocus()
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    val updated = repo.updateProfileName(name)
                    if (_binding == null || !isAdded) return@launch
                    currentProfile = updated
                    bindProfile(updated)
                }
            }
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
