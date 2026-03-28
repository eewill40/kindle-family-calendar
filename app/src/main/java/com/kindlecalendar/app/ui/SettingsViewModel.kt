package com.kindlecalendar.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.kindlecalendar.app.data.local.AppDatabase
import com.kindlecalendar.app.data.model.Account
import com.kindlecalendar.app.data.repository.AccountRepository
import kotlinx.coroutines.launch
import timber.log.Timber

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val accountRepository: AccountRepository

    private val _accounts = MutableLiveData<List<Account>>()
    val accounts: LiveData<List<Account>> = _accounts

    init {
        val database = AppDatabase.getDatabase(application)
        accountRepository = AccountRepository(database.calendarDao(), application)
    }

    fun loadAccounts() {
        viewModelScope.launch {
            accountRepository.getAllAccounts().collect { accountList ->
                _accounts.value = accountList
            }
        }
    }

    fun addAccount(account: Account) {
        viewModelScope.launch {
            try {
                accountRepository.addAccount(account)
                Timber.d("Account added: ${account.email}")
            } catch (e: Exception) {
                Timber.e(e, "Error adding account")
            }
        }
    }

    fun removeAccount(account: Account) {
        viewModelScope.launch {
            try {
                accountRepository.removeAccount(account)
                Timber.d("Account removed: ${account.email}")
            } catch (e: Exception) {
                Timber.e(e, "Error removing account")
            }
        }
    }

    fun updateAccount(account: Account) {
        viewModelScope.launch {
            try {
                accountRepository.updateAccount(account)
                Timber.d("Account updated: ${account.email}")
            } catch (e: Exception) {
                Timber.e(e, "Error updating account")
            }
        }
    }
}
