package com.example.fitnest.ui.fragments.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.fitnest.R
import com.example.fitnest.databinding.FragmentPlanDietBinding

class PlanDietFragment : Fragment() {

    private var _binding: FragmentPlanDietBinding? = null
    private val binding get() = _binding!!

    private val host: PlanSetupHost?
        get() = activity as? PlanSetupHost

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlanDietBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val setupHost = host ?: return

        val options = listOf(
            PlanOptionItem(
                card = binding.cardDietVeg,
                value = "Veg",
                title = "Vegetarian",
                subtitle = "Plant-based & dairy meals, no meat or eggs",
                iconRes = R.drawable.ic_leaf
            ),
            PlanOptionItem(
                card = binding.cardDietNonVeg,
                value = "Non-Veg",
                title = "Non-Vegetarian",
                subtitle = "Includes poultry, fish, eggs & lean meat",
                iconRes = R.drawable.ic_food_plate
            ),
            PlanOptionItem(
                card = binding.cardDietVegan,
                value = "Vegan",
                title = "Vegan",
                subtitle = "100% plant-based, zero animal products",
                iconRes = R.drawable.ic_leaf
            )
        )

        fun updateNextState() {
            val ready = setupHost.draft.dietPreference.isNotBlank()
            binding.btnNextDiet.isEnabled = ready
            binding.btnNextDiet.alpha = if (ready) 1f else 0.5f
        }

        PlanSetupUi.bindSingleSelectCards(
            context = requireContext(),
            options = options,
            initialValue = setupHost.draft.dietPreference
        ) { value ->
            setupHost.draft.dietPreference = value
            updateNextState()
        }

        updateNextState()
        binding.btnNextDiet.setOnClickListener {
            setupHost.goToNextStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
