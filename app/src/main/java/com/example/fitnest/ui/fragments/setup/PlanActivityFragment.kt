package com.example.fitnest.ui.fragments.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.fitnest.R
import com.example.fitnest.databinding.FragmentPlanActivityBinding

class PlanActivityFragment : Fragment() {

    private var _binding: FragmentPlanActivityBinding? = null
    private val binding get() = _binding!!

    private val host: PlanSetupHost?
        get() = activity as? PlanSetupHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanActivityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val setupHost = host ?: return

        val options = listOf(
            PlanOptionItem(
                card = binding.cardActivitySedentary,
                value = "Sedentary",
                title = "Sedentary",
                subtitle = "Mostly sitting, desk job, minimal daily walking",
                iconRes = R.drawable.ic_home
            ),
            PlanOptionItem(
                card = binding.cardActivityLight,
                value = "Lightly Active",
                title = "Lightly Active",
                subtitle = "Light daily movement or workouts 1–2 days/week",
                iconRes = R.drawable.ic_directions_walk
            ),
            PlanOptionItem(
                card = binding.cardActivityModerate,
                value = "Moderately Active",
                title = "Moderately Active",
                subtitle = "On your feet often or training 3–5 days/week",
                iconRes = R.drawable.ic_trending_up
            ),
            PlanOptionItem(
                card = binding.cardActivityVery,
                value = "Very Active",
                title = "Very Active",
                subtitle = "Physically demanding routine or training 6–7 days/week",
                iconRes = R.drawable.ic_fire
            )
        )

        fun updateNextState() {
            val ready = setupHost.draft.activityLevel.isNotBlank()
            binding.btnNextActivity.isEnabled = ready
            binding.btnNextActivity.alpha = if (ready) 1f else 0.5f
        }

        PlanSetupUi.bindSingleSelectCards(
            context = requireContext(),
            options = options,
            initialValue = setupHost.draft.activityLevel
        ) { value ->
            setupHost.draft.activityLevel = value
            updateNextState()
        }

        updateNextState()
        binding.btnNextActivity.setOnClickListener {
            setupHost.goToNextStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
