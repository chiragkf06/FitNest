package com.example.fitnest.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.R
import com.example.fitnest.databinding.ItemDailyMealBinding
import com.example.fitnest.model.DailyMeal

class DailyMealAdapter(
    private val meals: MutableList<DailyMeal>,
    private val onMealClick: (DailyMeal) -> Unit,
    private val onMealLongClick: ((DailyMeal) -> Unit)? = null
) : RecyclerView.Adapter<DailyMealAdapter.ViewHolder>() {

    var allowCompletionToggle: Boolean = true

    inner class ViewHolder(val binding: ItemDailyMealBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDailyMealBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val meal = meals[position]
        holder.binding.tvMealType.text = meal.mealType
        holder.binding.tvMealDescription.text = meal.description
        holder.binding.tvMealCalories.text = if (meal.proteinGrams > 0) {
            "${meal.calories} • ${meal.proteinGrams}g protein"
        } else {
            meal.calories
        }

        holder.binding.ivMealIcon.setImageResource(meal.iconRes)

        if (meal.isCompleted) {
            holder.binding.ivMealStatus.setImageResource(R.drawable.ic_check_circle)
        } else {
            holder.binding.ivMealStatus.setImageResource(R.drawable.ic_radio_unchecked)
        }

        holder.binding.root.setOnClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos == RecyclerView.NO_POSITION) return@setOnClickListener
            val clickedMeal = meals[adapterPos]
            if (allowCompletionToggle) {
                clickedMeal.isCompleted = !clickedMeal.isCompleted
                notifyItemChanged(adapterPos)
            }
            onMealClick(clickedMeal)
        }

        holder.binding.root.setOnLongClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos == RecyclerView.NO_POSITION) return@setOnLongClickListener false
            onMealLongClick?.invoke(meals[adapterPos])
            onMealLongClick != null
        }
    }

    override fun getItemCount(): Int = meals.size

    fun updateMeals(newMeals: List<DailyMeal>) {
        meals.clear()
        meals.addAll(newMeals)
        notifyDataSetChanged()
    }
}
