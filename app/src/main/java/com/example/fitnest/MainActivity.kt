package com.example.fitnest

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityMainBinding
import com.example.fitnest.ui.activities.OnboardingActivity
import com.example.fitnest.ui.activities.ProfileSetupActivity
import com.example.fitnest.ui.fragments.DietFragment
import com.example.fitnest.ui.fragments.HomeFragment
import com.example.fitnest.ui.fragments.LeaderboardFragment
import com.example.fitnest.ui.fragments.ProfileFragment
import com.example.fitnest.ui.fragments.WorkoutFragment
import com.example.fitnest.utils.BackPressExitHelper
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repo: FitNestRepository
    private var selectedTabId: Int = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = FitNestRepository.getInstance(this)
        if (!repo.isUserLoggedIn()) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo.startRealtimeSync()
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (!isFinishing && !isDestroyed && !profile.onboardingCompleted) {
                startActivity(Intent(this@MainActivity, ProfileSetupActivity::class.java))
                finish()
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavigationView) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                systemBars.bottom
            )
            insets
        }

        selectedTabId = savedInstanceState?.getInt(KEY_SELECTED_TAB, R.id.nav_home) ?: R.id.nav_home

        if (savedInstanceState == null) {
            switchFragment(selectedTabId)
        }

        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            selectedTabId = item.itemId
            switchFragment(item.itemId)
            true
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (selectedTabId != R.id.nav_home) {
                    selectNavigationTab(R.id.nav_home)
                } else {
                    BackPressExitHelper.showExitDialog(this@MainActivity)
                }
            }
        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SELECTED_TAB, selectedTabId)
    }

    private fun switchFragment(menuItemId: Int) {
        val tag = "tab_$menuItemId"
        val fm = supportFragmentManager
        val existing = fm.findFragmentByTag(tag)
        val fragment: Fragment = existing ?: when (menuItemId) {
            R.id.nav_workout -> WorkoutFragment()
            R.id.nav_diet -> DietFragment()
            R.id.nav_leaderboard -> LeaderboardFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> HomeFragment()
        }

        fm.beginTransaction()
            .replace(R.id.fragmentContainer, fragment, tag)
            .commit()
    }

    var pendingMealType: String? = null

    fun selectNavigationTab(menuItemId: Int) {
        binding.bottomNavigationView.selectedItemId = menuItemId
    }

    fun openDietForMealType(mealType: String) {
        pendingMealType = mealType
        selectNavigationTab(R.id.nav_diet)
    }

    companion object {
        private const val KEY_SELECTED_TAB = "selected_tab"
    }
}
