package com.example.fitnest.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnest.databinding.ItemNotificationBinding
import com.example.fitnest.model.NotificationModel

class NotificationsAdapter(
    private var items: List<NotificationModel>,
    private val onNotificationClick: (NotificationModel) -> Unit,
    private val onFriendRequestAction: (NotificationModel, Boolean) -> Unit
) : RecyclerView.Adapter<NotificationsAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.tvNotifTitle.text = item.title
        holder.binding.tvNotifDescription.text = item.description
        holder.binding.tvNotifTime.text = item.time
        holder.binding.ivNotifIcon.setImageResource(item.iconRes)

        val isPendingFriendRequest =
            item.type == "friend_request" && item.requestStatus == "pending"

        holder.binding.layoutFriendRequestActions.visibility =
            if (isPendingFriendRequest) View.VISIBLE else View.GONE

        if (isPendingFriendRequest) {
            holder.binding.btnAcceptRequest.setOnClickListener {
                onFriendRequestAction(item, true)
            }
            holder.binding.btnRejectRequest.setOnClickListener {
                onFriendRequestAction(item, false)
            }
            holder.binding.root.setOnClickListener(null)
        } else {
            holder.binding.btnAcceptRequest.setOnClickListener(null)
            holder.binding.btnRejectRequest.setOnClickListener(null)
            holder.binding.root.setOnClickListener {
                onNotificationClick(item)
            }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateList(newItems: List<NotificationModel>) {
        items = newItems
        notifyDataSetChanged()
    }
}
