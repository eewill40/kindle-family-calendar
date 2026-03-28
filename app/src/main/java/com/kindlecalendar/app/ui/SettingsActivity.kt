package com.kindlecalendar.app.ui

import android.os.Bundle
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.kindlecalendar.app.R
import com.kindlecalendar.app.databinding.ActivitySettingsBinding
import com.kindlecalendar.app.data.model.Account
import com.kindlecalendar.app.data.repository.AccountRepository
import com.kindlecalendar.app.data.local.AppDatabase
import com.kindlecalendar.app.util.PreferenceManager
import com.kindlecalendar.app.work.SyncWorker
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()
    private lateinit var accountRepository: AccountRepository
    private lateinit var preferenceManager: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.title_settings)

        accountRepository = AccountRepository(
            AppDatabase.getDatabase(this).calendarDao(),
            this
        )

        setupViews()
        loadSettings()
    }

    private fun setupViews() {
        binding.btnAddAccount.setOnClickListener {
            showAddAccountDialog()
        }

        binding.btnSyncNow.setOnClickListener {
            SyncWorker.enqueueImmediateSync(this)
            showToast(getString(R.string.sync_in_progress))
        }

        binding.switchKioskMode.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.kioskMode = isChecked
        }

        binding.etSyncInterval.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val value = binding.etSyncInterval.text.toString().toIntOrNull() ?: 5
                preferenceManager.syncIntervalMinutes = value
            }
        }

        binding.etAutoReturn.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val value = binding.etAutoReturn.text.toString().toIntOrNull() ?: 30
                preferenceManager.autoReturnSeconds = value
            }
        }
    }

    private fun loadSettings() {
        // Load current settings
        binding.etSyncInterval.setText(preferenceManager.syncIntervalMinutes.toString())
        binding.etAutoReturn.setText(preferenceManager.autoReturnSeconds.toString())
        binding.switchKioskMode.isChecked = preferenceManager.kioskMode

        // Load accounts list
        viewModel.accounts.observe(this) { accounts ->
            updateAccountsList(accounts)
        }

        viewModel.loadAccounts()
    }

    private fun updateAccountsList(accounts: List<Account>) {
        // In production, use a RecyclerView with an adapter
        binding.tvAccountsCount.text = "${accounts.size} account(s) configured"
    }

    private fun showAddAccountDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_account, null)
        val emailInput = dialogView.findViewById<android.widget.EditText>(R.id.et_email)
        val passwordInput = dialogView.findViewById<android.widget.EditText>(R.id.et_password)
        val displayNameInput = dialogView.findViewById<android.widget.EditText>(R.id.et_display_name)

        AlertDialog.Builder(this)
            .setTitle(R.string.settings_add_account)
            .setView(dialogView)
            .setPositiveButton(R.string.event_save) { _, _ ->
                val email = emailInput.text.toString().trim()
                val password = passwordInput.text.toString()
                val displayName = displayNameInput.text.toString().trim()

                if (validateAccountInput(email, password)) {
                    val account = Account(
                        email = email,
                        password = password, // Will be encrypted by repository
                        displayName = displayName.ifEmpty { email },
                        primaryCalendarColor = R.color.md_primary
                    )
                    viewModel.addAccount(account)
                    showToast(getString(R.string.msg_account_added))
                }
            }
            .setNegativeButton(R.string.event_cancel, null)
            .show()
    }

    private fun validateAccountInput(email: String, password: String): Boolean {
        if (email.isEmpty()) {
            showToast(getString(R.string.msg_error_invalid_email))
            return false
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showToast(getString(R.string.msg_error_invalid_email))
            return false
        }
        if (password.isEmpty()) {
            showToast(getString(R.string.settings_account_password))
            return false
        }
        return true
    }

    private fun showRemoveAccountDialog(account: Account) {
        AlertDialog.Builder(this)
            .setTitle(R.string.settings_remove_account)
            .setMessage("Are you sure you want to remove ${account.email}? This will delete all associated calendars and events.")
            .setPositiveButton(R.string.event_delete) { _, _ ->
                viewModel.removeAccount(account)
                showToast(getString(R.string.msg_account_removed))
            }
            .setNegativeButton(R.string.event_cancel, null)
            .show()
    }

    private fun showToast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
