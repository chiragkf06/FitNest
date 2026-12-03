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
            AlertDialog.Builder(requireContext())
                .setTitle("FitNest Support")
                .setMessage("Need assistance with workouts, Firebase sync, or the AI Food Scanner?\n\nEmail: support@fitnest.app\nVersion: 1.0")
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
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 24, 56, 8)
        }

        val etWeight = EditText(requireContext()).apply {
            hint = "Weight (kg)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(profile.weightKg.toString())
        }
        val etHeight = EditText(requireContext()).apply {
            hint = "Height (cm)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(profile.heightCm.toString())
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
                val weight = etWeight.text.toString().toDoubleOrNull()
                val height = etHeight.text.toString().toDoubleOrNull()
                if (weight == null || weight !in 25.0..300.0) {
                    etWeight.error = "Enter weight (25-300 kg)"
                    etWeight.requestFocus()
                    return@setOnClickListener
                }
                if (height == null || height !in 90.0..250.0) {
                    etHeight.error = "Enter height (90-250 cm)"
                    etHeight.requestFocus()
                    return@setOnClickListener
                }
                dialog.dismiss()
                viewLifecycleOwner.lifecycleScope.launch {
                    val updated = repo.updateBodyMetrics(weight, height)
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
