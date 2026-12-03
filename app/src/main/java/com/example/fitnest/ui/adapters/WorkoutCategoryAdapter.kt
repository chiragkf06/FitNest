package com.example.fitnest.ui.adapters

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.R
import com.example.fitnest.data.WorkoutCatalog
import com.example.fitnest.databinding.ItemWorkoutCategoryBinding
import com.example.fitnest.model.WorkoutCategory

class WorkoutCategoryAdapter(
    private var categories: List<WorkoutCategory>,
    private var completedWorkoutIds: Set<String> = emptySet(),
    private val onItemClick: (WorkoutCategory) -> Unit
) : RecyclerView.Adapter<WorkoutCategoryAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemWorkoutCategoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemWorkoutCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = categories[position]
        val context = holder.itemView.context
        val isCompleted = WorkoutCatalog.isCategoryCompleted(item.title, completedWorkoutIds)
        val totalExercises = WorkoutCatalog.getExercisesForCategory(item.title).size
        val doneExercises = WorkoutCatalog.completedExerciseCount(item.title, completedWorkoutIds)

        holder.binding.tvCategoryTitle.text = item.title
        holder.binding.tvCategorySubtitle.text = when {
            isCompleted -> "${item.subtitle} • Completed"
            doneExercises in 1 until totalExercises -> "${item.subtitle} • $doneExercises/$totalExercises done"
            else -> item.subtitle
        }
        holder.binding.ivCategoryIcon.setImageResource(
            if (isCompleted) R.drawable.ic_check_circle else item.iconRes
        )
        ImageViewCompat.setImageTintList(
            holder.binding.ivCategoryIcon,
            ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    if (isCompleted) R.color.primary_accent else R.color.primary
                )
            )
        )

        holder.binding.root.setOnClickListener {
            onItemClick(item)
        }
    }

    fun updateData(newCategories: List<WorkoutCategory>, completedIds: Set<String>) {
        categories = newCategories
        completedWorkoutIds = completedIds
        notifyDataSetChanged()
    }

    fun updateCompletedWorkouts(completedIds: Set<String>) {
        completedWorkoutIds = completedIds
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = categories.size
}
