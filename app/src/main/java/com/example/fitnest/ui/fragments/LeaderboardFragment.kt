package com.example.fitnest.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnest.MainActivity
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.FragmentLeaderboardBinding
import com.example.fitnest.model.LeaderboardUser
import com.example.fitnest.ui.activities.NotificationsActivity
import com.example.fitnest.ui.adapters.LeaderboardAdapter
import kotlinx.coroutines.launch

class LeaderboardFragment : Fragment() {

    private var _binding: FragmentLeaderboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var repo: FitNestRepository
    private lateinit var leaderboardAdapter: LeaderboardAdapter
    private var showingFriends = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeaderboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repo = FitNestRepository.getInstance(requireContext())

        leaderboardAdapter = LeaderboardAdapter(emptyList()) { user ->
            handleFriendAction(user)
        }
        binding.rvLeaderboard.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLeaderboard.adapter = leaderboardAdapter

        binding.tabGlobal.setOnClickListener {
            showingFriends = false
            loadLeaderboard()
        }

        binding.tabFriends.setOnClickListener {
            showingFriends = true
            loadLeaderboard()
        }

        binding.btnBrowseGlobal.setOnClickListener {
            showingFriends = false
            loadLeaderboard()
        }

        binding.btnBack.setOnClickListener {
            (activity as? MainActivity)?.selectNavigationTab(R.id.nav_home)
        }

        binding.btnLeaderboardNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadLeaderboard()
    }

    private fun loadLeaderboard() {
        updateTabStyles()
        viewLifecycleOwner.lifecycleScope.launch {
            val rankedUsers = repo.getLeaderboard(friendsOnly = showingFriends)
            if (_binding == null || !isAdded) return@launch

            if (rankedUsers.isNotEmpty()) {
                val p1 = rankedUsers[0]
                binding.layoutPodium1.visibility = View.VISIBLE
                binding.tvPodium1Avatar.text = cleanInitial(p1.name)
                binding.tvPodium1Name.text = p1.name
                binding.tvPodium1XP.text = p1.xp
                bindPodiumFriendButton(binding.tvPodium1Friend, p1)
            } else {
                binding.layoutPodium1.visibility = View.INVISIBLE
            }
            if (rankedUsers.size > 1) {
                val p2 = rankedUsers[1]
                binding.layoutPodium2.visibility = View.VISIBLE
                binding.tvPodium2Avatar.text = cleanInitial(p2.name)
                binding.tvPodium2Name.text = p2.name
                binding.tvPodium2XP.text = p2.xp
                bindPodiumFriendButton(binding.tvPodium2Friend, p2)
            } else {
                binding.layoutPodium2.visibility = View.INVISIBLE
            }
            if (rankedUsers.size > 2) {
                val p3 = rankedUsers[2]
                binding.layoutPodium3.visibility = View.VISIBLE
                binding.tvPodium3Avatar.text = cleanInitial(p3.name)
                binding.tvPodium3Name.text = p3.name
                binding.tvPodium3XP.text = p3.xp
                bindPodiumFriendButton(binding.tvPodium3Friend, p3)
            } else {
                binding.layoutPodium3.visibility = View.INVISIBLE
            }

            val remaining = if (rankedUsers.size > 3) rankedUsers.drop(3) else emptyList()
            leaderboardAdapter.updateList(remaining)
            binding.cardNoFriends.visibility =
                if (showingFriends && rankedUsers.size <= 1) View.VISIBLE else View.GONE
        }
    }

    private fun bindPodiumFriendButton(button: TextView, user: LeaderboardUser) {
        if (user.isCurrentUser) {
            button.visibility = View.GONE
            button.setOnClickListener(null)
            return
        }
        button.visibility = View.VISIBLE
        if (user.isFriend) {
            button.text = "Friend ✓"
            button.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_badge_green)
            button.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
        } else if (user.isPendingRequest) {
            button.text = "Requested"
            button.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_pill_gray)
            button.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        } else {
            button.text = "+ Add"
            button.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_pill_green)
            button.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        }
        button.setOnClickListener {
            handleFriendAction(user)
        }
    }

    private fun handleFriendAction(user: LeaderboardUser) {
        if (user.isCurrentUser || user.uid.isBlank()) return
        if (user.isFriend) {
            AlertDialog.Builder(requireContext())
                .setTitle("Remove Friend")
                .setMessage("Remove ${user.name} from your Friends leaderboard?")
                .setPositiveButton("Remove") { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        repo.removeFriend(user.uid)
                        if (_binding == null || !isAdded) return@launch
                        Toast.makeText(requireContext(), "Removed ${user.name}", Toast.LENGTH_SHORT).show()
                        loadLeaderboard()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else if (user.isPendingRequest) {
            AlertDialog.Builder(requireContext())
                .setTitle("Friend Request Pending")
                .setMessage("Cancel your friend request to ${user.name}?")
                .setPositiveButton("Cancel Request") { _, _ ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        repo.cancelFriendRequest(user.uid)
                        if (_binding == null || !isAdded) return@launch
                        Toast.makeText(requireContext(), "Friend request cancelled", Toast.LENGTH_SHORT).show()
                        loadLeaderboard()
                    }
                }
                .setNegativeButton("Keep", null)
                .show()
        } else {
            viewLifecycleOwner.lifecycleScope.launch {
                val sent = repo.sendFriendRequest(user.uid, user.name)
                if (_binding == null || !isAdded) return@launch
                if (sent) {
                    Toast.makeText(
                        requireContext(),
                        "Friend request sent to ${user.name}!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                loadLeaderboard()
            }
        }
    }

    private fun cleanInitial(displayName: String): String {
        val clean = displayName.removePrefix("You (").removeSuffix(")").trim()
        return clean.take(1).uppercase().ifEmpty { "A" }
    }

    private fun updateTabStyles() {
        val selectedBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_pill_green)
        val normalBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_pill_gray)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.white)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        binding.tabGlobal.background = if (!showingFriends) selectedBg else normalBg
        binding.tabGlobal.setTextColor(if (!showingFriends) whiteColor else mutedColor)

        binding.tabFriends.background = if (showingFriends) selectedBg else normalBg
        binding.tabFriends.setTextColor(if (showingFriends) whiteColor else mutedColor)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
