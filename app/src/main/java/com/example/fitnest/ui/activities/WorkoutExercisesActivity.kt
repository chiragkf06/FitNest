package com.example.fitnest.ui.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.WorkoutCatalog
import com.example.fitnest.databinding.ActivityWorkoutExercisesBinding
import com.example.fitnest.model.ExerciseDetail
import com.example.fitnest.ui.adapters.ExerciseListAdapter
import kotlinx.coroutines.launch

class WorkoutExercisesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWorkoutExercisesBinding
    private lateinit var repo: FitNestRepository
    private lateinit var categoryName: String
    private lateinit var categoryDetail: ExerciseDetail
    private lateinit var exercises: List<ExerciseDetail>
    private lateinit var adapter: ExerciseListAdapter

    private var completedIds: Set<String> = emptySet()
    private var isWholeCategoryCompleted = false
    private var nextUncompletedIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWorkoutExercisesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        categoryName = intent.getStringExtra("CATEGORY_NAME") ?: "Chest & Triceps"
        categoryDetail = WorkoutCatalog.getDetailForCategory(categoryName)
        exercises = WorkoutCatalog.getExercisesForCategory(categoryName)

        bindHeader()

        adapter = ExerciseListAdapter(exercises) { index, _ ->
            openExerciseDetail(index)
        }
        binding.rvExercises.layoutManager = LinearLayoutManager(this)
        binding.rvExercises.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }

        binding.btnStartWorkout.setOnClickListener {
            openExerciseDetail(if (isWholeCategoryCompleted) 0 else nextUncompletedIndex)
        }

        binding.tvMarkQuickDone.setOnClickListener {
            if (isWholeCategoryCompleted) return@setOnClickListener
            binding.tvMarkQuickDone.isEnabled = false
            lifecycleScope.launch {
                val updated = repo.completeFullCategoryWorkout(categoryDetail, exercises)
                if (isFinishing || isDestroyed) return@launch
                applyCompletedIds(updated.completedWorkoutsToday.toSet())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkCompletionStatus()
    }

    private fun bindHeader() {
        binding.tvCategoryTitle.text = categoryDetail.categoryName
        binding.tvMuscleTag.text = categoryDetail.muscleTag
        binding.tvTypeTag.text = categoryDetail.typeTag
        val count = exercises.size
        binding.tvExerciseCount.text = if (count == 1) "1 exercise" else "$count exercises"
    }

    private fun checkCompletionStatus() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (isFinishing || isDestroyed) return@launch
            applyCompletedIds(profile.completedWorkoutsToday.toSet())
        }
    }

    private fun applyCompletedIds(newCompletedIds: Set<String>) {
        completedIds = newCompletedIds
        isWholeCategoryCompleted = WorkoutCatalog.isCategoryCompleted(categoryName, completedIds)
        val doneCount = WorkoutCatalog.completedExerciseCount(categoryName, completedIds)
        val totalCount = exercises.size
        val firstPending = exercises.indexOfFirst { !completedIds.contains(it.id) }
        nextUncompletedIndex = if (firstPending >= 0) firstPending else 0

        adapter.updateCompleted(completedIds, isWholeCategoryCompleted)

        binding.tvWorkoutMetaSummary.text = if (doneCount > 0) {
            "$doneCount / $totalCount Completed  •  ~${categoryDetail.caloriesBurned} kcal"
        } else {
            "$totalCount Exercises  •  ~${categoryDetail.caloriesBurned} kcal  •  +${categoryDetail.xpReward} XP"
        }

        if (isWholeCategoryCompleted) {
            binding.tvMarkQuickDone.text = "Completed ✓"
            binding.tvMarkQuickDone.isEnabled = false
            binding.tvMarkQuickDone.setTextColor(ContextCompat.getColor(this, R.color.primary_accent))
            binding.btnStartWorkout.text = "Practice Again"
        } else {
            binding.tvMarkQuickDone.text = "✓ Mark All Done"
            binding.tvMarkQuickDone.isEnabled = true
            binding.tvMarkQuickDone.setTextColor(ContextCompat.getColor(this, R.color.primary))
            binding.btnStartWorkout.text = if (doneCount > 0) {
                "Continue ($doneCount/$totalCount)"
            } else {
                "START"
            }
        }
    }

    private fun openExerciseDetail(index: Int) {
        val intent = Intent(this, ExerciseDetailActivity::class.java).apply {
            putExtra("CATEGORY_NAME", categoryDetail.categoryName)
            putExtra("EXERCISE_INDEX", index)
        }
        startActivity(intent)
    }
}
