package com.example.fitnest.ui.fragments.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.fitnest.R
import com.example.fitnest.databinding.FragmentPlanWorkoutBinding

class PlanWorkoutFragment : Fragment() {

    private var _binding: FragmentPlanWorkoutBinding? = null
    private val binding get() = _binding!!

    private val host: PlanSetupHost?
        get() = activity as? PlanSetupHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanWorkoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val setupHost = host ?: return

        fun updateNextState() {
            val ready = setupHost.draft.workoutPreference.isNotBlank() &&
                setupHost.draft.workoutFrequencyPerWeek in 1..7
            binding.btnNextWorkout.isEnabled = ready
            binding.btnNextWorkout.alpha = if (ready) 1f else 0.5f
        }

        val workoutOptions = listOf(
            PlanOptionItem(
                card = binding.cardWorkoutGym,
                value = "Gym",
                title = "Gym",
                subtitle = "Weights, machines & structured strength splits",
                iconRes = R.drawable.ic_workout
            ),
            PlanOptionItem(
                card = binding.cardWorkoutHome,
                value = "Home Workout",
                title = "Home Workout",
                subtitle = "Bodyweight & minimal-gear routines anywhere",
                iconRes = R.drawable.ic_home
            ),
            PlanOptionItem(
                card = binding.cardWorkoutBoth,
                value = "Both",
                title = "Both (Gym & Home)",
                subtitle = "Flexible mix depending on your schedule",
                iconRes = R.drawable.ic_workout
            )
        )

        PlanSetupUi.bindSingleSelectCards(
            context = requireContext(),
            options = workoutOptions,
            initialValue = setupHost.draft.workoutPreference
        ) { value ->
            setupHost.draft.workoutPreference = value
            updateNextState()
        }

        val freqOptions = listOf(
            binding.optFreq2 to 2,
            binding.optFreq3 to 3,
            binding.optFreq4 to 4,
            binding.optFreq5 to 5,
            binding.optFreq6 to 6,
            binding.optFreq7 to 7
        )
        val freqViews = freqOptions.map { it.first }

        val initialFreqMatch = freqOptions.firstOrNull { it.second == setupHost.draft.workoutFrequencyPerWeek }
        if (initialFreqMatch != null) {
            PlanSetupUi.applyPillSelection(requireContext(), freqViews, initialFreqMatch.first)
            binding.tvSelectedFrequency.text = "${initialFreqMatch.second} days / week"
        }

        freqOptions.forEach { (pillView, days) ->
            pillView.setOnClickListener {
                setupHost.draft.workoutFrequencyPerWeek = days
                binding.tvSelectedFrequency.text = "$days days / week"
                PlanSetupUi.applyPillSelection(requireContext(), freqViews, pillView)
                updateNextState()
            }
        }

        updateNextState()
        binding.btnNextWorkout.setOnClickListener {
            if (setupHost.draft.activityLevel.isBlank()) {
                setupHost.draft.activityLevel = when {
                    setupHost.draft.workoutFrequencyPerWeek <= 2 -> "Lightly Active"
                    setupHost.draft.workoutFrequencyPerWeek <= 5 -> "Moderately Active"
                    else -> "Very Active"
                }
            }
            setupHost.goToNextStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
