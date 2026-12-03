package com.example.fitnest.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.databinding.ItemChallengeBinding
import com.example.fitnest.model.ChallengeModel
import java.text.NumberFormat
import java.util.Locale

class ChallengesAdapter(
    private var items: List<ChallengeModel>,
    private val onActionClick: (ChallengeModel) -> Unit
) : RecyclerView.Adapter<ChallengesAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemChallengeBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChallengeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val nf = NumberFormat.getNumberInstance(Locale.US)
        holder.binding.tvChallengeTitle.text = item.title
        holder.binding.tvChallengeBadge.text = if (item.isCompleted) "Completed" else item.badgeText
        holder.binding.tvChallengeDescription.text = item.description
        holder.binding.progressChallenge.max = item.targetProgress.coerceAtLeast(1)
        holder.binding.progressChallenge.progress = item.currentProgress.coerceIn(0, item.targetProgress.coerceAtLeast(1))
        holder.binding.tvChallengeProgress.text =
            "${nf.format(item.currentProgress)} / ${nf.format(item.targetProgress)} ${item.unitLabel}"
        holder.binding.btnChallengeAction.text = item.actionLabel
        holder.binding.btnChallengeAction.isEnabled = true
        holder.binding.btnChallengeAction.setOnClickListener {
            onActionClick(item)
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<ChallengeModel>) {
        items = newItems
        notifyDataSetChanged()
    }
}
