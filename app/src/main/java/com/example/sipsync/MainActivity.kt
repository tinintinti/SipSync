package com.example.sipsync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import com.example.sipsync.screens.auth.GetAccountSyncDialog
import com.example.sipsync.screens.auth.LoginScreen
import com.example.sipsync.screens.auth.RegisterStoreScreen
import com.example.sipsync.screens.auth.SplashScreen
import com.example.sipsync.screens.main.MainScreen
import com.example.sipsync.ui.components.backwardTransform
import com.example.sipsync.ui.components.fadeThroughTransform
import com.example.sipsync.ui.components.forwardTransform
import com.example.sipsync.ui.model.EmployeeInfo
import com.example.sipsync.ui.model.buildTxns
import com.example.sipsync.ui.model.toUi

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF087F70),
                    background = Color(0xFFF8F7F2)
                )
            ) {
                var splashDone by rememberSaveable { mutableStateOf(false) }
                var showRegister by rememberSaveable { mutableStateOf(false) }
                var showGetAccount by rememberSaveable { mutableStateOf(false) }

                val user by vm.user.collectAsState()
                val loginError by vm.loginError.collectAsState()
                val needsSetup by vm.needsSetup.collectAsState()
                val storeExists = needsSetup == false
                val isOwner = user?.role == "OWNER"

                val dbBeverages by vm.beverages.collectAsState()
                val dbTxns by vm.transactions.collectAsState()
                val pending by vm.pendingCount.collectAsState()
                val dbEmployees by vm.employees.collectAsState()
                val syncStatus by vm.syncStatus.collectAsState()
                val autoSync by vm.autoSync.collectAsState()

                val uiEmployees = remember(dbEmployees) {
                    dbEmployees.map { EmployeeInfo(it.id, it.fullName, it.username) }
                }
                val uiBeverages = remember(dbBeverages) {
                    dbBeverages.mapIndexed { index, beverage -> beverage.toUi(index) }
                }
                val uiTxns = remember(dbTxns, uiBeverages, user) {
                    buildTxns(dbTxns, uiBeverages, user)
                }

                // 0 = splash, 1 = login, 2 = register store, 3 = main app
                val stage = when {
                    !splashDone -> 0
                    user != null -> 3
                    showRegister -> 2
                    else -> 1
                }

                Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFEF4F0))) {
                    AnimatedContent(
                        targetState = stage,
                        transitionSpec = {
                            when {
                                initialState == 1 && targetState == 2 -> forwardTransform()  // Login -> Register
                                initialState == 2 && targetState == 1 -> backwardTransform() // Register -> Login
                                else -> fadeThroughTransform()                               // splash, login -> app
                            }
                        },
                        label = "root"
                    ) { currentStage ->
                        when (currentStage) {
                            0 -> SplashScreen(onFinished = { splashDone = true })

                            1 -> {
                                LoginScreen(
                                    loginError = loginError,
                                    storeExists = storeExists,
                                    onRegisterStore = { showRegister = true },
                                    onGetAccount = { showGetAccount = true },
                                    onLogin = { username, password, role ->
                                        vm.login(username, password, role)
                                    }
                                )
                                if (showGetAccount) {
                                    GetAccountSyncDialog(
                                        status = syncStatus,
                                        onStart = { vm.startSyncFromLogin() },
                                        onSyncNow = { vm.syncNow() },
                                        onStop = { vm.stopSync() },
                                        onClose = { showGetAccount = false }
                                    )
                                }
                            }

                            2 -> RegisterStoreScreen(
                                replacing = storeExists,
                                onBack = { showRegister = false },
                                onRegister = { storeName, ownerName, username, password, onResult ->
                                    vm.registerOwner(
                                        storeName = storeName,
                                        ownerName = ownerName,
                                        username = username,
                                        password = password,
                                        replaceExisting = storeExists
                                    ) { error ->
                                        if (error == null) showRegister = false
                                        onResult(error)
                                    }
                                }
                            )

                            else -> MainScreen(
                                isOwner = isOwner,
                                userName = user?.fullName.orEmpty(),
                                beverages = uiBeverages,
                                transactions = uiTxns,
                                pendingCount = pending,
                                onRecordStock = { key, qty -> vm.recordStock(key, qty) },
                                onAddBeverage = { n, c, p, m, s -> vm.addBeverage(n, c, p, m, s) },
                                onDeleteBeverage = { vm.deleteBeverage(it) },
                                onAddEmployee = { n, u, p, done -> vm.createEmployee(n, u, p, done) },
                                deviceId = vm.repo.deviceId,
                                onUpdateName = { vm.updateName(it) },
                                onChangePassword = { current, newPassword, done ->
                                    vm.changePassword(current, newPassword, done)
                                },
                                onLogout = { vm.logout() },
                                employees = uiEmployees,
                                onDeleteEmployee = { vm.deleteEmployee(it) },
                                syncStatus = syncStatus,
                                onSyncStart = { vm.startSync() },
                                onSyncNow = { vm.syncNow() },
                                onSyncStop = { vm.stopSync() },
                                autoSync = autoSync,
                                onAutoSyncChange = { vm.setAutoSync(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}