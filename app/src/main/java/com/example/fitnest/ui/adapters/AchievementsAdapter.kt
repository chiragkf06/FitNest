package com.example.fitnest.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.R
import com.example.fitnest.databinding.ItemAchievementBinding
import com.example.fitnest.model.AchievementModel

class AchievementsAdapter(
    private var items: List<AchievementModel>
) : RecyclerView.Adapter<AchievementsAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAchievementBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAchievementBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val ctx = holder.itemView.context
        holder.binding.ivBadgeIcon.setImageResource(item.iconRes)
        holder.binding.tvBadgeTitle.text = item.title
        holder.binding.tvBadgeDescription.text = item.description
        holder.binding.tvBadgeStatus.text = item.progressLabel

        if (item.isUnlocked) {
            holder.binding.tvBadgeStatus.background =
                ContextCompat.getDrawable(ctx, R.drawable.bg_badge_green)
            holder.binding.tvBadgeStatus.setTextColor(
                ContextCompat.getColor(ctx, R.color.primary)
            )
            holder.binding.layoutBadgeIcon.alpha = 1f
        } else {
            holder.binding.tvBadgeStatus.background =
                ContextCompat.getDrawable(ctx, R.drawable.bg_pill_gray)
            holder.binding.tvBadgeStatus.setTextColor(
                ContextCompat.getColor(ctx, R.color.text_muted)
            )
            holder.binding.layoutBadgeIcon.alpha = 0.6f
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<AchievementModel>) {
        items = newItems
        notifyDataSetChanged()
    }
}
