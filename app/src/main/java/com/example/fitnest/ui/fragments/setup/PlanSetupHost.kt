package com.example.fitnest.ui.fragments.setup

import android.content.Context
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.fitnest.R
import com.example.fitnest.databinding.ItemPlanOptionCardBinding

data class PlanSetupDraft(
    var fitnessGoal: String = "",
    var dietPreference: String = "",
    var workoutPreference: String = "",
    var workoutFrequencyPerWeek: Int = 0,
    var activityLevel: String = "",
    var gender: String = "",
    var age: Int = 0,
    var heightCm: Double = 0.0,
    var weightKg: Double = 0.0,
    var targetWeightKg: Double = 0.0
)

interface PlanSetupHost {
    val draft: PlanSetupDraft
    val isEditMode: Boolean
    fun goToNextStep()
    fun submitPlan(onError: () -> Unit)
}

data class PlanOptionItem(
    val card: ItemPlanOptionCardBinding,
    val value: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int
)

object PlanSetupUi {

    fun bindSingleSelectCards(
        context: Context,
        options: List<PlanOptionItem>,
        initialValue: String,
        onSelect: (String) -> Unit
    ) {
        options.forEach { item ->
            item.card.tvOptionTitle.text = item.title
            item.card.tvOptionSubtitle.text = item.subtitle
            item.card.ivOptionIcon.setImageResource(item.iconRes)
            item.card.cardRoot.setOnClickListener {
                updateCardSelection(context, options, item.value)
                onSelect(item.value)
            }
        }
        updateCardSelection(context, options, initialValue)
    }

    private fun updateCardSelection(
        context: Context,
        options: List<PlanOptionItem>,
        selectedValue: String
    ) {
        val selectedBg = ContextCompat.getDrawable(context, R.drawable.bg_option_card_selected)
        val unselectedBg = ContextCompat.getDrawable(context, R.drawable.bg_option_card_unselected)
        options.forEach { item ->
            val isSelected = item.value.equals(selectedValue, ignoreCase = true)
            item.card.cardRoot.background = if (isSelected) selectedBg else unselectedBg
            item.card.ivOptionCheck.setImageResource(
                if (isSelected) R.drawable.ic_check_circle else R.drawable.ic_radio_unchecked
            )
        }
    }

    fun applyPillSelection(context: Context, views: List<TextView>, selectedView: TextView?) {
        val selectedBg = ContextCompat.getDrawable(context, R.drawable.bg_pill_green)
        val normalBg = ContextCompat.getDrawable(context, R.drawable.bg_pill_gray)
        val white = ContextCompat.getColor(context, R.color.white)
        val muted = ContextCompat.getColor(context, R.color.text_secondary)

        views.forEach { tv ->
            val isSelected = tv == selectedView
            tv.background = if (isSelected) selectedBg else normalBg
            tv.setTextColor(if (isSelected) white else muted)
        }
    }
}
