package com.example.fitnest.ui.fragments.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.example.fitnest.databinding.FragmentPlanMetricsBinding

class PlanMetricsFragment : Fragment() {

    private var _binding: FragmentPlanMetricsBinding? = null
    private val binding get() = _binding!!

    private val host: PlanSetupHost?
        get() = activity as? PlanSetupHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanMetricsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val setupHost = host ?: return
        val draft = setupHost.draft

        fun updateNextState() {
            val ready = draft.gender.isNotBlank()
            binding.btnNextMetrics.isEnabled = ready
            binding.btnNextMetrics.alpha = if (ready) 1f else 0.5f
        }

        val genderOptions = listOf(
            binding.optGenderMale to "Male",
            binding.optGenderFemale to "Female",
            binding.optGenderOther to "Other"
        )
        val genderViews = genderOptions.map { it.first }
        val initialGender = genderOptions.firstOrNull { it.second.equals(draft.gender, ignoreCase = true) }
        PlanSetupUi.applyPillSelection(requireContext(), genderViews, initialGender?.first)
        updateNextState()

        genderOptions.forEach { (pillView, label) ->
            pillView.setOnClickListener {
                draft.gender = label
                PlanSetupUi.applyPillSelection(requireContext(), genderViews, pillView)
                updateNextState()
            }
        }

        if (draft.age > 0) binding.etAge.setText(draft.age.toString())
        if (draft.heightCm > 0.0) binding.etHeightCm.setText(draft.heightCm.toString())
        if (draft.weightKg > 0.0) binding.etWeightKg.setText(draft.weightKg.toString())
        if (draft.targetWeightKg > 0.0) binding.etTargetWeightKg.setText(draft.targetWeightKg.toString())

        binding.etAge.doAfterTextChanged { binding.etAge.error = null }
        binding.etHeightCm.doAfterTextChanged { binding.etHeightCm.error = null }
        binding.etWeightKg.doAfterTextChanged { binding.etWeightKg.error = null }
        binding.etTargetWeightKg.doAfterTextChanged { binding.etTargetWeightKg.error = null }

        binding.btnNextMetrics.setOnClickListener {
            val age = binding.etAge.text.toString().trim().toIntOrNull()
            if (age == null || age !in 13..100) {
                binding.etAge.error = "Enter age (13-100)"
                binding.etAge.requestFocus()
                return@setOnClickListener
            }

            val heightCm = binding.etHeightCm.text.toString().trim().toDoubleOrNull()
            if (heightCm == null || heightCm !in 90.0..250.0) {
                binding.etHeightCm.error = "Enter height (90-250 cm)"
                binding.etHeightCm.requestFocus()
                return@setOnClickListener
            }

            val weightKg = binding.etWeightKg.text.toString().trim().toDoubleOrNull()
            if (weightKg == null || weightKg !in 25.0..300.0) {
                binding.etWeightKg.error = "Enter weight (25-300 kg)"
                binding.etWeightKg.requestFocus()
                return@setOnClickListener
            }

            val targetRaw = binding.etTargetWeightKg.text.toString().trim()
            val targetWeightKg = if (targetRaw.isEmpty()) {
                weightKg
            } else {
                val parsed = targetRaw.toDoubleOrNull()
                if (parsed == null || parsed !in 25.0..300.0) {
                    binding.etTargetWeightKg.error = "Enter valid target weight (25-300 kg)"
                    binding.etTargetWeightKg.requestFocus()
                    return@setOnClickListener
                }
                parsed
            }

            draft.age = age
            draft.heightCm = heightCm
            draft.weightKg = weightKg
            draft.targetWeightKg = targetWeightKg

            setupHost.goToNextStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
