package com.example.sipsync.screens.auth

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sipsync.ui.components.*
import com.example.sipsync.ui.theme.*

@Composable
fun LoginScreen(
    loginError: String? = null,
    storeExists: Boolean = false,
    onRegisterStore: () -> Unit = {},
    onGetAccount: () -> Unit = {},
    onLogin: (username: String, password: String, role: String) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    DarkStatusBarIcons()

    LaunchedEffect(loginError) {
        if (loginError != null) Toast.makeText(context, loginError, Toast.LENGTH_SHORT).show()
    }

    var role by remember { mutableStateOf("Owner") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmNewStore by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(AuthBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(30.dp))
                AuthLogo()
                Spacer(Modifier.height(14.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = AuthPlum)) { append("Sip") }
                        withStyle(SpanStyle(color = AuthRaspberry)) { append("Sync") }
                    },
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Offline Beverage Inventory, Always in Sync.",
                    color = AuthPlum,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))

                AuthCard {
                    Text(
                        "WELCOME BACK",
                        color = AuthRaspberry,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Sign in to your Store",
                        color = AuthPlum,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Use Your Authorized Device Account.", color = AuthMuted, fontSize = 13.sp)

                    Spacer(Modifier.height(18.dp))
                    AuthLabel("Sign in as")
                    RoleToggle(selected = role, onSelect = { role = it })

                    Spacer(Modifier.height(16.dp))
                    AuthLabel("Username")
                    AuthField(username, { username = it }, "Username", Icons.Outlined.Person)

                    Spacer(Modifier.height(16.dp))
                    AuthLabel("Password")
                    AuthField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Password",
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        passwordVisible = passwordVisible,
                        onTogglePassword = { passwordVisible = !passwordVisible }
                    )

                    Spacer(Modifier.height(20.dp))
                    AuthPrimaryButton(
                        text = "Log in",
                        trailing = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        onClick = {
                            if (username.isBlank() || password.isBlank()) {
                                Toast.makeText(
                                    context,
                                    "Please enter your username and password",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onLogin(username.trim(), password, role)
                            }
                        }
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (storeExists) "Different store? " else "New store? ",
                            color = AuthMuted,
                            fontSize = 13.sp
                        )
                        Text(
                            if (storeExists) "Register a new store" else "Register your store",
                            color = AuthRaspberry,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(role = Role.Button) {
                                    if (storeExists) confirmNewStore = true else onRegisterStore()
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Employee? ", color = AuthMuted, fontSize = 13.sp)
                        Text(
                            "Get account from Owner phone",
                            color = AuthRaspberry,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable(role = Role.Button, onClick = onGetAccount)
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val pill = RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .clip(pill)
                        .background(Color.White.copy(alpha = 0.85f))
                        .border(1.dp, AuthFieldBorder, pill)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Wifi, null, tint = AuthRaspberry, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Works Offline · Wi-Fi Direct Ready",
                        color = AuthPlum,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(18.dp))
                DrinksIllustration()
            }
        }
    }

    if (confirmNewStore) {
        AlertDialog(
            onDismissRequest = { confirmNewStore = false },
            title = { Text("Register a new store?") },
            text = {
                Text(
                    "This phone already has a store. Registering a new one erases the current " +
                        "store's beverages, history and accounts from this phone. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmNewStore = false; onRegisterStore() }) {
                    Text("Erase and continue", color = AuthRaspberry)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmNewStore = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RoleToggle(selected: String, onSelect: (String) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AuthFieldBg)
            .border(1.dp, AuthFieldBorder, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        RoleOption(
            "Owner", "Full access", Icons.Outlined.Shield,
            selected == "Owner", { onSelect("Owner") }, Modifier.weight(1f)
        )
        RoleOption(
            "Employee", "Daily operations", Icons.Outlined.Inventory2,
            selected == "Employee", { onSelect("Employee") }, Modifier.weight(1f)
        )
    }
}

@Composable
private fun RoleOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .shadow(if (selected) 6.dp else 0.dp, shape, ambientColor = AuthRaspberry, spotColor = AuthRaspberry)
            .clip(shape)
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(listOf(AuthRaspberry, AuthRaspberryDark)))
                else Modifier
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (selected) Color.White else AuthPlum, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                title,
                color = if (selected) Color.White else AuthPlum,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                subtitle,
                color = if (selected) Color.White.copy(alpha = 0.9f) else AuthMuted,
                fontSize = 10.sp,
                lineHeight = 12.sp
            )
        }
    }
}