package com.example.sipsync

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sipsync.data.AppDatabase
import com.example.sipsync.data.BeverageWithStock
import com.example.sipsync.data.PasswordHasher
import com.example.sipsync.data.Repository
import com.example.sipsync.data.TransactionEntity
import com.example.sipsync.data.UserEntity
import com.example.sipsync.sync.SyncStatus
import com.example.sipsync.sync.WifiDirectSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STORE_PREFS_NAME = "store"
private const val STORE_NAME_KEY = "storeName"

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = Repository(AppDatabase.get(app), app)

    // ---------- Wi-Fi Direct sync ----------
    private val sync = WifiDirectSync(app, repo)
    val syncStatus: StateFlow<SyncStatus> = sync.status

    // Auto sync: on = sync runs on every tab while the app is open, off = only on the Sync tab
    private val _autoSync = MutableStateFlow(repo.autoSyncEnabled)
    val autoSync: StateFlow<Boolean> = _autoSync

    fun setAutoSync(enabled: Boolean) {
        repo.autoSyncEnabled = enabled
        _autoSync.value = enabled
        if (enabled) startSync() else sync.stop()
    }

    // ---------- Auth & store setup state ----------
    private val _user = MutableStateFlow<UserEntity?>(null)
    val user: StateFlow<UserEntity?> = _user

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError

    // null = still checking, true = no store yet, false = a store exists
    private val _needsSetup = MutableStateFlow<Boolean?>(null)
    val needsSetup: StateFlow<Boolean?> = _needsSetup

    // ---------- Live data from the database ----------
    val beverages: StateFlow<List<BeverageWithStock>> =
        repo.beverages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Both the Owner and the Employee see every record (stock is shared, so the history is too)
    val transactions: StateFlow<List<TransactionEntity>> =
        _user.flatMapLatest { currentUser ->
            if (currentUser == null) flowOf(emptyList()) else repo.allTransactions
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCount: StateFlow<Int> =
        repo.pendingCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val employeeCount: StateFlow<Int> =
        repo.employeeCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val employees: StateFlow<List<UserEntity>> =
        repo.employees.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { _needsSetup.value = !repo.hasUsers() }
        // After a sync, sign out if the Owner removed this account
        viewModelScope.launch {
            sync.status.collect { status ->
                if (status is SyncStatus.Done) {
                    if (_user.value == null) {
                        _needsSetup.value = !repo.hasUsers()
                    } else {
                        signOutIfRemoved()
                    }
                }
            }
        }
    }

    // ---------- Login and store ----------
    fun login(username: String, password: String, role: String) {
        viewModelScope.launch {
            _loginError.value = null
            val locked = repo.loginLockedSeconds()
            if (locked > 0) {
                _loginError.value = "Too many wrong tries. Try again in $locked seconds"
                return@launch
            }
            val authenticated = repo.login(username, password)
            when {
                authenticated == null -> _loginError.value = "Wrong username or password"
                !authenticated.role.equals(role, ignoreCase = true) ->
                    _loginError.value = "This account is not an $role account"
                else -> _user.value = authenticated
            }
        }
    }

    fun registerOwner(
        storeName: String,
        ownerName: String,
        username: String,
        password: String,
        replaceExisting: Boolean,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            PasswordHasher.problem(password)?.let { onResult(it); return@launch }
            val exists = repo.hasUsers()
            if (exists && !replaceExisting) {
                onResult("A store is already registered on this phone")
                return@launch
            }
            if (exists) {
                withContext(Dispatchers.IO) {
                    AppDatabase.get(getApplication()).clearAllTables()
                }
            }
            if (!repo.createUser(username, password, ownerName, "OWNER")) {
                onResult("That username is already taken")
                return@launch
            }
            getApplication<Application>()
                .getSharedPreferences(STORE_PREFS_NAME, Context.MODE_PRIVATE)
                .edit { putString(STORE_NAME_KEY, storeName) }

            _loginError.value = null
            _needsSetup.value = false
            _user.value = repo.login(username.trim(), password)
            onResult(null)
        }
    }

    fun createEmployee(
        fullName: String,
        username: String,
        password: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            if (_user.value?.role != "OWNER") {
                onResult(false)
                return@launch
            }
            onResult(repo.createEmployee(username, password, fullName))
        }
    }

    fun deleteEmployee(id: String) {
        if (_user.value?.role != "OWNER") return
        viewModelScope.launch { repo.deleteEmployee(id) }
    }

    private suspend fun signOutIfRemoved() {
        val currentUser = _user.value ?: return
        if (repo.userById(currentUser.id) == null) {
            sync.stop()
            _loginError.value = "This account was removed by the Owner"
            _user.value = null
        }
    }

    fun updateName(newName: String) {
        val currentUser = _user.value ?: return
        if (currentUser.role != "OWNER") return
        viewModelScope.launch {
            repo.updateName(currentUser.id, newName)
            _user.value = repo.userById(currentUser.id)
        }
    }

    fun changePassword(current: String, newPassword: String, onResult: (Boolean) -> Unit) {
        val currentUser = _user.value ?: return
        viewModelScope.launch {
            val ok = repo.changePassword(currentUser, current, newPassword)
            if (ok) _user.value = repo.userById(currentUser.id)
            onResult(ok)
        }
    }

    fun logout() {
        sync.stop()
        _user.value = null
    }

    // ---------- Inventory actions ----------
    // signedQuantity: positive = Stock In, negative = Stock Out
    fun recordStock(beverageId: String, signedQuantity: Int) {
        val currentUser = _user.value ?: return
        viewModelScope.launch { repo.recordStock(beverageId, currentUser.id, signedQuantity) }
    }

    fun addBeverage(
        name: String,
        category: String,
        price: Double,
        minStock: Int,
        initialStock: Int
    ) {
        val currentUser = _user.value ?: return
        if (currentUser.role != "OWNER") return
        viewModelScope.launch {
            repo.addBeverage(name, category, price, minStock, initialStock, currentUser.id)
        }
    }

    fun deleteBeverage(id: String) {
        if (_user.value?.role != "OWNER") return
        viewModelScope.launch { repo.deleteBeverage(id) }
    }

    // ---------- Sync actions ----------
    fun startSync() {
        val currentUser = _user.value ?: return
        sync.start(currentUser.role)
    }

    fun syncNow() {
        sync.syncNow()
    }

    fun startSyncFromLogin() {
        sync.start("EMPLOYEE")
    }

    fun stopSync() {
        sync.stop()
    }

    override fun onCleared() {
        sync.close()
        super.onCleared()
    }
}