package com.kindlecalendar.app.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.kindlecalendar.app.R
import com.kindlecalendar.app.databinding.ActivityMainBinding
import com.kindlecalendar.app.util.PreferenceManager
import com.kindlecalendar.app.work.SyncWorker
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

    private val handler = Handler(Looper.getMainLooper())
    private val autoReturnRunnable = Runnable {
        navigateToToday()
    }

    private var kioskMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        setupObservers()
        loadSettings()
        scheduleInitialSync()
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNav.setupWithNavController(navController)

        // Set up Today button
        binding.btnToday.setOnClickListener {
            navigateToToday()
        }
    }

    private fun setupObservers() {
        viewModel.autoReturnTimeout.observe(this) { timeoutSeconds ->
            Timber.d("Auto-return timeout set to: $timeoutSeconds seconds")
        }
    }

    private fun loadSettings() {
        // Load settings from EncryptedSharedPreferences
        // This would be done through a proper repository in production
        kioskMode = false // Load from preferences
    }

    private fun scheduleInitialSync() {
        SyncWorker.scheduleSync(this)
    }

    private fun navigateToToday() {
        val navController = findNavController(R.id.nav_host_fragment)
        navController.navigate(R.id.action_global_to_today)
        resetAutoReturnTimer()
    }

    override fun onBackPressed() {
        if (kioskMode) {
            // In kiosk mode, don't allow back navigation
            // Could show a confirmation dialog or do nothing
            return
        }
        super.onBackPressed()
    }

    override fun onResume() {
        super.onResume()
        resetAutoReturnTimer()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(autoReturnRunnable)
    }

    private fun resetAutoReturnTimer() {
        handler.removeCallbacks(autoReturnRunnable)

        val timeoutSeconds = viewModel.getAutoReturnTimeout()
        if (timeoutSeconds > 0) {
            handler.postDelayed(autoReturnRunnable, timeoutSeconds * 1000L)
        }
    }

    fun showSettings() {
        val intent = android.content.Intent(this, SettingsActivity::class.java)
        startActivity(intent)
    }
}
