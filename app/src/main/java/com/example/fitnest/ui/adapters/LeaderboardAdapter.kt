package com.example.fitnest.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.R
import com.example.fitnest.databinding.ItemLeaderboardBinding
import com.example.fitnest.model.LeaderboardUser

class LeaderboardAdapter(
    private var users: List<LeaderboardUser>,
    private val onFriendActionClick: (LeaderboardUser) -> Unit = {}
) : RecyclerView.Adapter<LeaderboardAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemLeaderboardBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLeaderboardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]
        val context = holder.binding.root.context

        holder.binding.tvRankNumber.text = user.rank.toString()
        holder.binding.tvLeaderboardName.text = user.name
        holder.binding.tvLeaderboardXP.text = user.xp
        val cleanName = user.name.removePrefix("You (").removeSuffix(")").trim()
        holder.binding.tvAvatarInitial.text = cleanName.take(1).uppercase().ifEmpty { "A" }

        if (user.isCurrentUser) {
            holder.binding.layoutLeaderboardItem.background =
                ContextCompat.getDrawable(context, R.drawable.bg_user_highlight)
            holder.binding.tvLeaderboardName.setTextColor(
                ContextCompat.getColor(context, R.color.primary)
            )
            holder.binding.tvRankNumber.setTextColor(
                ContextCompat.getColor(context, R.color.primary)
            )
            holder.binding.btnFriendAction.visibility = View.GONE
            holder.binding.btnFriendAction.setOnClickListener(null)
        } else {
            holder.binding.layoutLeaderboardItem.background =
                ContextCompat.getDrawable(context, R.drawable.bg_pill_white)
            holder.binding.tvLeaderboardName.setTextColor(
                ContextCompat.getColor(context, R.color.text_main)
            )
            holder.binding.tvRankNumber.setTextColor(
                ContextCompat.getColor(context, R.color.text_secondary)
            )
            holder.binding.btnFriendAction.visibility = View.VISIBLE
            if (user.isFriend) {
                holder.binding.btnFriendAction.text = "Friend ✓"
                holder.binding.btnFriendAction.background =
                    ContextCompat.getDrawable(context, R.drawable.bg_badge_green)
                holder.binding.btnFriendAction.setTextColor(
                    ContextCompat.getColor(context, R.color.primary)
                )
            } else if (user.isPendingRequest) {
                holder.binding.btnFriendAction.text = "Requested"
                holder.binding.btnFriendAction.background =
                    ContextCompat.getDrawable(context, R.drawable.bg_pill_gray)
                holder.binding.btnFriendAction.setTextColor(
                    ContextCompat.getColor(context, R.color.text_secondary)
                )
            } else {
                holder.binding.btnFriendAction.text = "+ Add"
                holder.binding.btnFriendAction.background =
                    ContextCompat.getDrawable(context, R.drawable.bg_pill_green)
                holder.binding.btnFriendAction.setTextColor(
                    ContextCompat.getColor(context, R.color.white)
                )
            }
            holder.binding.btnFriendAction.setOnClickListener {
                onFriendActionClick(user)
            }
        }
    }

    override fun getItemCount(): Int = users.size

    fun updateList(newUsers: List<LeaderboardUser>) {
        users = newUsers
        notifyDataSetChanged()
    }
}
