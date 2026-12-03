package com.example.fitnest.ui.fragments.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.fitnest.R
import com.example.fitnest.databinding.FragmentPlanGoalBinding

class PlanGoalFragment : Fragment() {

    private var _binding: FragmentPlanGoalBinding? = null
    private val binding get() = _binding!!

    private val host: PlanSetupHost?
        get() = activity as? PlanSetupHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanGoalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val setupHost = host ?: return

        val options = listOf(
            PlanOptionItem(
                card = binding.cardGoalLose,
                value = "Lose Weight",
                title = "Lose Weight",
                subtitle = "Burn fat with a balanced calorie deficit",
                iconRes = R.drawable.ic_fire
            ),
            PlanOptionItem(
                card = binding.cardGoalMuscle,
                value = "Build Muscle",
                title = "Build Muscle",
                subtitle = "Gain lean strength with progressive training",
                iconRes = R.drawable.ic_workout
            ),
            PlanOptionItem(
                card = binding.cardGoalMaintain,
                value = "Maintain Fitness",
                title = "Maintain Fitness",
                subtitle = "Stay active, healthy, and consistent",
                iconRes = R.drawable.ic_trending_up
            ),
            PlanOptionItem(
                card = binding.cardGoalStamina,
                value = "Improve Stamina",
                title = "Improve Stamina",
                subtitle = "Boost cardio endurance and daily energy",
                iconRes = R.drawable.ic_directions_walk
            )
        )

        fun updateNextState() {
            val ready = setupHost.draft.fitnessGoal.isNotBlank()
            binding.btnNextGoal.isEnabled = ready
            binding.btnNextGoal.alpha = if (ready) 1f else 0.5f
        }

        PlanSetupUi.bindSingleSelectCards(
            context = requireContext(),
            options = options,
            initialValue = setupHost.draft.fitnessGoal
        ) { value ->
            setupHost.draft.fitnessGoal = value
            updateNextState()
        }

        updateNextState()
        binding.btnNextGoal.setOnClickListener {
            setupHost.goToNextStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
