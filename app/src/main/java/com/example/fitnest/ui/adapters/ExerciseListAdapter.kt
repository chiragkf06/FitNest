package com.example.fitnest.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.databinding.ItemExerciseBinding
import com.example.fitnest.model.ExerciseDetail

class ExerciseListAdapter(
    private val exercises: List<ExerciseDetail>,
    private var completedIds: Set<String> = emptySet(),
    private var categoryCompleted: Boolean = false,
    private val onExerciseClick: (Int, ExerciseDetail) -> Unit
) : RecyclerView.Adapter<ExerciseListAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemExerciseBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemExerciseBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = exercises[position]
        val isDone = categoryCompleted || completedIds.contains(item.id)
        val metric = item.displayMetric.ifBlank { "${item.sets} sets × ${item.reps}" }

        holder.binding.ivExerciseThumb.setImageResource(item.imageRes)
        holder.binding.tvExerciseName.text = item.title.uppercase()
        holder.binding.tvExerciseMeta.text = if (isDone) "$metric • Done" else metric
        holder.binding.ivExerciseDone.visibility = if (isDone) View.VISIBLE else View.GONE
        holder.binding.dividerExercise.visibility =
            if (position == exercises.lastIndex) View.GONE else View.VISIBLE

        holder.binding.root.setOnClickListener {
            onExerciseClick(position, item)
        }
    }

    fun updateCompleted(newCompletedIds: Set<String>, isWholeCategoryDone: Boolean) {
        completedIds = newCompletedIds
        categoryCompleted = isWholeCategoryDone
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = exercises.size
}
