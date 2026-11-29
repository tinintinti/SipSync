package com.example.sipsync.screens.main

import android.app.Activity
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.example.sipsync.data.MAX_EMPLOYEES
import com.example.sipsync.screens.auth.AddEmployeeScreen
import com.example.sipsync.screens.history.HistoryScreen
import com.example.sipsync.screens.inventory.AddBeverageScreen
import com.example.sipsync.screens.inventory.InventoryScreen
import com.example.sipsync.screens.inventory.StockFormScreen
import com.example.sipsync.screens.profile.ProfileScreen
import com.example.sipsync.screens.sync.SyncScreen
import com.example.sipsync.sync.SyncStatus
import com.example.sipsync.sync.WifiDirectSync
import com.example.sipsync.ui.components.backwardTransform
import com.example.sipsync.ui.components.fadeThroughTransform
import com.example.sipsync.ui.components.forwardTransform
import com.example.sipsync.ui.components.tabTransform
import com.example.sipsync.ui.model.Beverage
import com.example.sipsync.ui.model.EmployeeInfo
import com.example.sipsync.ui.model.Txn
import com.example.sipsync.ui.theme.AuthMuted
import com.example.sipsync.ui.theme.AuthPlum
import com.example.sipsync.ui.theme.AuthRaspberry
import com.example.sipsync.ui.theme.SipCream

@Composable
fun MainScreen(
    isOwner: Boolean,
    userName: String,
    beverages: List<Beverage>,
    transactions: List<Txn>,
    pendingCount: Int,
    onRecordStock: (beverageKey: String, signedQuantity: Int) -> Unit,
    onAddBeverage: (name: String, category: String, price: Double, minStock: Int, initialStock: Int) -> Unit,
    onDeleteBeverage: (beverageKey: String) -> Unit,
    onAddEmployee: (String, String, String, (Boolean) -> Unit) -> Unit,
    deviceId: String,
    onUpdateName: (String) -> Unit,
    onChangePassword: (current: String, newPassword: String, onResult: (Boolean) -> Unit) -> Unit,
    onLogout: () -> Unit,
    employees: List<EmployeeInfo> = emptyList(),
    onDeleteEmployee: (String) -> Unit = {},
    syncStatus: SyncStatus = SyncStatus.Idle,
    onSyncStart: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSyncStop: () -> Unit = {},
    autoSync: Boolean = true,
    onAutoSyncChange: (Boolean) -> Unit = {}
) {
    var tab by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showAddEmployee by remember { mutableStateOf(false) }
    // Two plain values (not a nullable) so the form keeps its content while it slides away
    var stockOpen by remember { mutableStateOf(false) }
    var stockIsIn by remember { mutableStateOf(true) } // true = Stock In, false = Stock Out

    val context = LocalContext.current
    val employeeCount = employees.size

    // Automatic sync: start listening / searching as soon as the user is in the app,
    // on every tab (not only on the Sync tab). It stops when the user logs out.
    val syncPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> if (result.values.all { it }) onSyncStart() }
    LaunchedEffect(autoSync) {
        if (!autoSync) return@LaunchedEffect
        val required = WifiDirectSync.requiredPermissions()
        val granted = required.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (granted) onSyncStart() else syncPermissionLauncher.launch(required)
    }
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }

    BackHandler(enabled = showAdd) { showAdd = false }
    BackHandler(enabled = stockOpen) { stockOpen = false }
    BackHandler(enabled = showAddEmployee) { showAddEmployee = false }

    // Which full-screen page is showing: the tabs, or one of the forms on top of them
    val route = when {
        stockOpen -> "stock"
        showAddEmployee && isOwner -> "employee"
        showAdd && isOwner -> "beverage"
        else -> "tabs"
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            when {
                initialState == "tabs" -> forwardTransform()   // a form opens
                targetState == "tabs" -> backwardTransform()   // a form closes
                else -> fadeThroughTransform()
            }
        },
        label = "route"
    ) { r ->
        when (r) {
            "stock" -> StockFormScreen(
                isStockIn = stockIsIn,
                beverages = beverages,
                onBack = { stockOpen = false },
                onSave = { beverage, qty, _ ->
                    onRecordStock(beverage.key, if (stockIsIn) qty else -qty)
                    stockOpen = false
                }
            )

            "employee" -> AddEmployeeScreen(
                onBack = { showAddEmployee = false },
                onCreate = onAddEmployee
            )

            "beverage" -> AddBeverageScreen(
                nextId = beverages.size + 1,
                onCancel = { showAdd = false },
                onSave = { b ->
                    onAddBeverage(b.name, b.category, b.price, b.minStock, b.units)
                    showAdd = false
                    tab = 1
                },
                existingCategories = beverages.map { it.category }
            )

            else -> Column(modifier = Modifier.fillMaxSize().background(SipCream)) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = { tabTransform(forward = targetState > initialState) },
                        label = "tabs"
                    ) { t ->
                        when (t) {
                            0 -> HomeScreen(
                                beverages = beverages,
                                isOwner = isOwner,
                                userName = userName,
                                transactions = transactions,
                                pendingCount = pendingCount,
                                onNavigate = { tab = it },
                                onStockIn = { stockIsIn = true; stockOpen = true },
                                onStockOut = { stockIsIn = false; stockOpen = true },
                                syncStatus = syncStatus
                            )

                            1 -> InventoryScreen(
                                beverages = beverages,
                                isOwner = isOwner,
                                onAddClick = { showAdd = true },
                                onDelete = { onDeleteBeverage(it.key) }
                            )

                            2 -> HistoryScreen(isOwner = isOwner, transactions = transactions)

                            3 -> SyncScreen(
                                isOwner = isOwner,
                                status = syncStatus,
                                pendingCount = pendingCount,
                                readyToSend = transactions.take(pendingCount),
                                onStart = onSyncStart,
                                onSyncNow = onSyncNow,
                                onStop = onSyncStop,
                                autoSync = autoSync,
                                onAutoSyncChange = onAutoSyncChange
                            )

                            else -> ProfileScreen(
                                isOwner = isOwner,
                                userName = userName,
                                deviceId = deviceId,
                                beverageCount = beverages.size,
                                transactionCount = transactions.size,
                                pendingCount = pendingCount,
                                onAddEmployeeClick = {
                                    if (employeeCount >= MAX_EMPLOYEES) {
                                        Toast.makeText(
                                            context,
                                            "Only one employee account is allowed",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        showAddEmployee = true
                                    }
                                },
                                onUpdateName = onUpdateName,
                                onChangePassword = onChangePassword,
                                onLogout = onLogout,
                                employees = employees,
                                onDeleteEmployee = onDeleteEmployee
                            )
                        }
                    }
                }
                BottomNavBar(selected = tab, onSelect = { tab = it })
            }
        }
    }
}

@Composable
private fun BottomNavBar(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        "Home" to Icons.Outlined.GridView,
        "Inventory" to Icons.Outlined.Inventory2,
        "History" to Icons.Outlined.Receipt,
        "Sync" to Icons.Outlined.Sync,
        "Profile" to Icons.Outlined.Person
    )
    Surface(color = Color.White, shadowElevation = 12.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp)
        ) {
            items.forEachIndexed { index, (label, icon) ->
                val active = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(index) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) Color(0xFFFFE0E8) else Color.Transparent)
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (active) AuthRaspberry else AuthPlum.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) AuthRaspberry else AuthMuted
                    )
                }
            }
        }
    }
}