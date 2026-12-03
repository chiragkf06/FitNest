package com.example.fitnest.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnest.MainActivity
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.WorkoutCatalog
import com.example.fitnest.databinding.FragmentWorkoutBinding
import com.example.fitnest.ui.activities.NotificationsActivity
import com.example.fitnest.ui.activities.WorkoutExercisesActivity
import com.example.fitnest.ui.adapters.WorkoutCategoryAdapter
import kotlinx.coroutines.launch

class WorkoutFragment : Fragment() {

    private var _binding: FragmentWorkoutBinding? = null
    private val binding get() = _binding!!
    private lateinit var repo: FitNestRepository
    private lateinit var adapter: WorkoutCategoryAdapter
    private var hasAppliedInitialTab = false
    private var isHomeTabSelected = false
    private var completedWorkoutIds: Set<String> = emptySet()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWorkoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        repo = FitNestRepository.getInstance(requireContext())

        adapter = WorkoutCategoryAdapter(WorkoutCatalog.gymWorkouts) { category ->
            val intent = Intent(requireContext(), WorkoutExercisesActivity::class.java).apply {
                putExtra("CATEGORY_NAME", category.title)
            }
            startActivity(intent)
        }
        binding.rvWorkouts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvWorkouts.adapter = adapter
        setupTabs()

        binding.btnBack.setOnClickListener {
            (activity as? MainActivity)?.selectNavigationTab(R.id.nav_home)
        }

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repo.profileFlow.collect { profile ->
                    if (profile != null && _binding != null && isAdded) {
                        completedWorkoutIds = profile.completedWorkoutsToday.toSet()
                        adapter.updateCompletedWorkouts(completedWorkoutIds)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (_binding == null || !isAdded) return@launch
            completedWorkoutIds = profile.completedWorkoutsToday.toSet()
            if (!hasAppliedInitialTab) {
                hasAppliedInitialTab = true
                val pref = profile.workoutPreference.lowercase()
                if (pref.contains("home") && !pref.contains("both")) {
                    selectTab(binding.tabHome)
                } else {
                    selectTab(binding.tabGym)
                }
            } else {
                adapter.updateCompletedWorkouts(completedWorkoutIds)
            }
        }
    }

    private fun setupTabs() {
        binding.tabGym.setOnClickListener { selectTab(it) }
        binding.tabHome.setOnClickListener { selectTab(it) }
    }

    private fun selectTab(selectedTab: View) {
        val selectedBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_pill_green)
        val normalBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_pill_gray)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.white)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        isHomeTabSelected = selectedTab == binding.tabHome
        binding.tabGym.background = if (!isHomeTabSelected) selectedBg else normalBg
        binding.tabGym.setTextColor(if (!isHomeTabSelected) whiteColor else mutedColor)

        binding.tabHome.background = if (isHomeTabSelected) selectedBg else normalBg
        binding.tabHome.setTextColor(if (isHomeTabSelected) whiteColor else mutedColor)

        val categories = if (isHomeTabSelected) WorkoutCatalog.homeWorkouts else WorkoutCatalog.gymWorkouts
        adapter.updateData(categories, completedWorkoutIds)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
