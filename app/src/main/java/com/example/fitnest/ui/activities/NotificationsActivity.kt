package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityNotificationsBinding
import com.example.fitnest.model.NotificationModel
import com.example.fitnest.ui.adapters.NotificationsAdapter
import kotlinx.coroutines.launch

class NotificationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNotificationsBinding
    private lateinit var repo: FitNestRepository
    private lateinit var adapter: NotificationsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        binding.btnBack.setOnClickListener { finish() }

        adapter = NotificationsAdapter(
            items = emptyList(),
            onNotificationClick = { item -> handleNotificationClick(item) },
            onFriendRequestAction = { item, accept -> handleFriendRequestResponse(item, accept) }
        )
        binding.rvNotifications.layoutManager = LinearLayoutManager(this)
        binding.rvNotifications.adapter = adapter

        loadNotifications()
    }

    private fun loadNotifications() {
        lifecycleScope.launch {
            val list = repo.getNotifications()
            if (isFinishing || isDestroyed) return@launch
            binding.tvEmptyNotifications.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            adapter.updateList(list)
            repo.markAllNotificationsRead()
        }
    }

    private fun handleFriendRequestResponse(item: NotificationModel, accept: Boolean) {
        lifecycleScope.launch {
            repo.respondToFriendRequest(
                requestId = item.requestId,
                senderUid = item.relatedUid,
                senderName = item.relatedName,
                accept = accept
            )
            if (isFinishing || isDestroyed) return@launch
            val msg = if (accept) {
                "Accepted ${item.relatedName.ifBlank { "friend" }}'s request!"
            } else {
                "Declined ${item.relatedName.ifBlank { "friend" }}'s request."
            }
            Toast.makeText(this@NotificationsActivity, msg, Toast.LENGTH_SHORT).show()
            loadNotifications()
        }
    }

    private fun handleNotificationClick(item: NotificationModel) {
        when (item.type) {
            "workout" -> startActivity(Intent(this, ExerciseDetailActivity::class.java))
            "achievement" -> startActivity(Intent(this, AchievementsActivity::class.java))
            "meal" -> startActivity(Intent(this, MealScannerActivity::class.java))
            "hydration" -> {
                lifecycleScope.launch {
                    val updated = repo.logHydration(250)
                    if (isFinishing || isDestroyed) return@launch
                    Toast.makeText(
                        this@NotificationsActivity,
                        "Logged +250 ml (Total today: ${updated.hydrationMl} ml)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            else -> finish()
        }
    }
}
