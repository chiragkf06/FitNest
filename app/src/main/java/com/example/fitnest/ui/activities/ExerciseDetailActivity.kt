package com.example.fitnest.ui.activities

import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.R
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.data.WorkoutCatalog
import com.example.fitnest.databinding.ActivityExerciseDetailBinding
import com.example.fitnest.model.ExerciseDetail
import kotlinx.coroutines.launch

class ExerciseDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExerciseDetailBinding
    private lateinit var repo: FitNestRepository
    private lateinit var categoryDetail: ExerciseDetail
    private lateinit var exercises: List<ExerciseDetail>

    private var currentIndex = 0
    private var completedIds: Set<String> = emptySet()
    private var restTimer: CountDownTimer? = null
    private var isTimerRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExerciseDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        val category = intent.getStringExtra("CATEGORY_NAME")
        categoryDetail = WorkoutCatalog.getDetailForCategory(category)
        exercises = WorkoutCatalog.getExercisesForCategory(category)
        currentIndex = intent.getIntExtra("EXERCISE_INDEX", 0)
            .coerceIn(0, (exercises.size - 1).coerceAtLeast(0))

        binding.tvCategoryHeader.text = categoryDetail.categoryName
        bindExerciseDetails()
        checkCompletionStatus()

        binding.btnBack.setOnClickListener { finish() }

        binding.btnPrevExercise.setOnClickListener {
            if (currentIndex > 0) {
                currentIndex -= 1
                resetRestTimer()
                bindExerciseDetails()
            }
        }

        binding.btnNextExercise.setOnClickListener {
            if (currentIndex < exercises.lastIndex) {
                currentIndex += 1
                resetRestTimer()
                bindExerciseDetails()
            }
        }

        binding.btnRestTimer.setOnClickListener { toggleRestTimer() }

        binding.btnMarkCompleted.setOnClickListener {
            val exercise = currentExercise()
            if (isCurrentExerciseCompleted()) return@setOnClickListener
            binding.btnMarkCompleted.isEnabled = false
            lifecycleScope.launch {
                val updated = repo.completeExerciseInCategory(
                    exercise = exercise,
                    categoryDetail = categoryDetail,
                    categoryExercises = exercises
                )
                if (isFinishing || isDestroyed) return@launch
                completedIds = updated.completedWorkoutsToday.toSet()
                updateCompletedUi()
            }
        }
    }

    private fun currentExercise(): ExerciseDetail = exercises[currentIndex]

    private fun isCurrentExerciseCompleted(): Boolean {
        return completedIds.contains(categoryDetail.id) ||
            completedIds.contains(currentExercise().id)
    }

    private fun bindExerciseDetails() {
        val exercise = currentExercise()
        binding.ivExerciseBanner.setImageResource(exercise.imageRes)
        binding.tvExerciseTitle.text = exercise.title
        binding.tvMuscleTag.text = exercise.muscleTag
        binding.tvTypeTag.text = exercise.typeTag
        binding.tvSetsCount.text = exercise.sets
        binding.tvRepsCount.text = exercise.reps
        binding.tvRestSeconds.text = "${exercise.restSeconds}s"
        binding.tvRestLabel.text = "Rest (Tap)"

        if (exercises.size > 1) {
            binding.layoutExerciseStepper.visibility = View.VISIBLE
            binding.tvExerciseProgress.text = "Exercise ${currentIndex + 1} of ${exercises.size}"
            val hasPrev = currentIndex > 0
            val hasNext = currentIndex < exercises.lastIndex
            binding.btnPrevExercise.isEnabled = hasPrev
            binding.btnPrevExercise.alpha = if (hasPrev) 1f else 0.4f
            binding.btnNextExercise.isEnabled = hasNext
            binding.btnNextExercise.alpha = if (hasNext) 1f else 0.4f
        } else {
            binding.layoutExerciseStepper.visibility = View.GONE
        }

        val steps = exercise.instructions
        val stepViews = listOf(binding.tvStep1, binding.tvStep2, binding.tvStep3, binding.tvStep4)
        stepViews.forEachIndexed { index, tv ->
            val row = tv.parent as? View ?: tv
            if (index < steps.size) {
                row.visibility = View.VISIBLE
                tv.text = steps[index]
            } else {
                row.visibility = View.GONE
            }
        }

        updateCompletedUi()
    }

    private fun checkCompletionStatus() {
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (isFinishing || isDestroyed) return@launch
            completedIds = profile.completedWorkoutsToday.toSet()
            updateCompletedUi()
        }
    }

    private fun updateCompletedUi() {
        val exercise = currentExercise()
        val done = isCurrentExerciseCompleted()
        val allDone = WorkoutCatalog.isCategoryCompleted(categoryDetail.categoryName, completedIds)
        if (done) {
            binding.btnMarkCompleted.isEnabled = false
            binding.btnMarkCompleted.text = if (allDone) {
                "Workout Completed! 🎉"
            } else {
                "Exercise Completed ✓ (+${exercise.xpReward} XP)"
            }
            binding.btnMarkCompleted.setBackgroundColor(ContextCompat.getColor(this, R.color.primary_dark))
        } else {
            binding.btnMarkCompleted.isEnabled = true
            binding.btnMarkCompleted.text = "Mark as Completed (+${exercise.xpReward} XP)"
            binding.btnMarkCompleted.setBackgroundColor(ContextCompat.getColor(this, R.color.primary))
        }
    }

    private fun resetRestTimer() {
        restTimer?.cancel()
        isTimerRunning = false
    }

    private fun toggleRestTimer() {
        val exercise = currentExercise()
        if (isTimerRunning) {
            resetRestTimer()
            binding.tvRestSeconds.text = "${exercise.restSeconds}s"
            binding.tvRestLabel.text = "Rest (Tap)"
            return
        }

        isTimerRunning = true
        binding.tvRestLabel.text = "Resting..."
        restTimer = object : CountDownTimer(exercise.restSeconds * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvRestSeconds.text = "${(millisUntilFinished / 1000L) + 1}s"
            }

            override fun onFinish() {
                isTimerRunning = false
                binding.tvRestSeconds.text = "${exercise.restSeconds}s"
                binding.tvRestLabel.text = "Rest Done!"
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        restTimer?.cancel()
    }
}
