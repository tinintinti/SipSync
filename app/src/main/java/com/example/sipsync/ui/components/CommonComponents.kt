package com.example.sipsync.ui.components

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.sipsync.ui.model.Txn
import com.example.sipsync.ui.theme.*
import kotlinx.coroutines.delay

@Composable
internal fun AuthCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = AuthRaspberry, spotColor = AuthRaspberry)
            .clip(shape)
            .background(Color.White)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        content = content
    )
}

@Composable
internal fun AuthLabel(text: String) {
    Text(
        text = text,
        color = AuthPlum,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
internal fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    trailing: ImageVector? = null
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(10.dp, shape, ambientColor = AuthRaspberry, spotColor = AuthRaspberry)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(AuthRaspberry, AuthRaspberryDark)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = if (trailing != null) Arrangement.SpaceBetween else Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (trailing != null) {
            Icon(trailing, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = AuthPlum, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        cursorBrush = SolidColor(AuthRaspberry),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text
        ),
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation()
        else VisualTransformation.None,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(AuthFieldBg)
                    .border(
                        width = if (focused) 1.5.dp else 1.dp,
                        color = if (focused) AuthRaspberry else AuthFieldBorder,
                        shape = shape
                    )
                    .padding(start = 14.dp, end = if (isPassword) 6.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(leadingIcon, null, tint = AuthMuted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = AuthMuted, fontSize = 14.sp)
                    inner()
                }
                if (isPassword) {
                    IconButton(onClick = onTogglePassword, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                            else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = AuthMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
internal fun AuthLogo(logoSize: Dp = 84.dp) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .size(logoSize)
            .shadow(12.dp, shape, ambientColor = AuthRaspberry, spotColor = AuthRaspberry)
            .clip(shape)
            .background(Brush.linearGradient(listOf(AuthOrange, AuthRaspberry))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(logoSize * 0.5f)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                Color.White,
                Offset(w * 0.38f, 0f),
                Size(w * 0.24f, h * 0.14f),
                CornerRadius(w * 0.04f)
            )
            drawRoundRect(
                Color.White,
                Offset(w * 0.3f, h * 0.18f),
                Size(w * 0.4f, h * 0.82f),
                CornerRadius(w * 0.16f)
            )
        }
        Icon(
            Icons.Outlined.Sync,
            null,
            tint = AuthRaspberry,
            modifier = Modifier.size(logoSize * 0.22f).offset(y = logoSize * 0.07f)
        )
    }
}

@Composable
internal fun DrinksIllustration() {
    Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
        fun px(v: Float) = v.dp.toPx()
        val w = size.width
        val b = size.height

        drawBottle(w * 0.16f, b, px(38f), px(74f), AuthRaspberry, Color.White)

        drawRoundRect(
            AuthOrange,
            Offset(w * 0.34f - px(15f), b - px(46f)),
            Size(px(30f), px(46f)),
            CornerRadius(px(7f))
        )
        drawRect(
            Color.White.copy(alpha = 0.9f),
            Offset(w * 0.34f - px(15f), b - px(30f)),
            Size(px(30f), px(10f))
        )

        drawBottle(w * 0.5f, b, px(34f), px(98f), Color(0xFFFFC9DA), AuthRaspberry)

        drawRoundRect(
            AuthOrange,
            Offset(w * 0.67f - px(18f), b - px(66f)),
            Size(px(36f), px(66f)),
            CornerRadius(px(6f))
        )
        drawLine(
            AuthRaspberry,
            Offset(w * 0.67f + px(4f), b - px(66f)),
            Offset(w * 0.67f + px(10f), b - px(80f)),
            strokeWidth = px(3f)
        )
        drawCircle(Color.White, px(8f), Offset(w * 0.67f, b - px(34f)))

        drawBottle(w * 0.84f, b, px(30f), px(76f), AuthPlum, AuthOrange)
    }
}

private fun DrawScope.drawBottle(
    cx: Float,
    bottom: Float,
    w: Float,
    h: Float,
    color: Color,
    label: Color
) {
    val bodyH = h * 0.62f
    val neckW = w * 0.42f
    drawRoundRect(
        color,
        Offset(cx - neckW / 2, bottom - h * 0.92f),
        Size(neckW, h * 0.4f),
        CornerRadius(neckW * 0.3f)
    )
    drawRoundRect(
        color,
        Offset(cx - w / 2, bottom - bodyH),
        Size(w, bodyH),
        CornerRadius(w * 0.3f)
    )
    drawRoundRect(
        color.copy(alpha = 0.8f),
        Offset(cx - neckW * 0.6f, bottom - h),
        Size(neckW * 1.2f, h * 0.1f),
        CornerRadius(neckW * 0.2f)
    )
    drawCircle(label, w * 0.18f, Offset(cx, bottom - bodyH * 0.5f))
}

@Composable
internal fun DarkStatusBarIcons() {
    val view = LocalView.current
    fun apply() {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
    }
    SideEffect { apply() }
    LaunchedEffect(Unit) {
        delay(500)
        apply()
    }
}

@Composable
internal fun SipCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, SipBorder)
    ) { content() }
}

@Composable
internal fun IconTile(icon: ImageVector, tint: Color, bg: Color, size: Dp = 40.dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
internal fun Kicker(text: String) {
    Text(
        text = text,
        color = SipTeal,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp
    )
}

@Composable
internal fun SectionHeader(
    kicker: String,
    title: String,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Kicker(kicker)
            Spacer(Modifier.height(4.dp))
            Text(title, color = SipDeepTeal, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        if (action != null) {
            Text(
                text = action,
                color = SipTeal,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onAction).padding(4.dp)
            )
        }
    }
}

@Composable
internal fun StatusDot(color: Color, size: Dp = 8.dp, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(size).clip(CircleShape).background(color))
}

@Composable
internal fun Chevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = SipLight,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
internal fun SipLogoMark(
    logoSize: Dp,
    bottleColor: Color = SipDeepTeal,
    badgeColor: Color = SipTeal
) {
    val u = logoSize / 66f
    Box(modifier = Modifier.size(logoSize)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val unit = this.size.width / 66f
            drawRoundRect(
                color = bottleColor,
                topLeft = Offset(27 * unit, 11 * unit),
                size = Size(9 * unit, 8 * unit),
                cornerRadius = CornerRadius(2 * unit)
            )
            drawRoundRect(
                color = bottleColor,
                topLeft = Offset(22 * unit, 21 * unit),
                size = Size(20 * unit, 32 * unit),
                cornerRadius = CornerRadius(8 * unit),
                style = Stroke(width = 3 * unit)
            )
        }
        Box(
            modifier = Modifier
                .offset(x = u * 33f, y = u * 42f)
                .size(width = u * 26f, height = u * 16f)
                .clip(RoundedCornerShape(u * 8f))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(u * 12f)
            )
        }
    }
}

@Composable
internal fun MiniLogo(modifier: Modifier = Modifier, onDark: Boolean = false) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (onDark) Color.White.copy(alpha = 0.12f) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        SipLogoMark(
            logoSize = 36.dp,
            bottleColor = if (onDark) SipMintBright else SipDeepTeal
        )
    }
}

@Composable
internal fun Avatar(initials: String, size: Dp) {
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFFD9A066)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color(0xFF5A2E14),
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.32f).sp
            )
        }
        StatusDot(
            color = Color(0xFF2ECC8F),
            size = size * 0.22f,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

@Composable
internal fun ScreenHeader(
    kicker: String,
    title: String,
    trailing: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        MiniLogo(Modifier.align(Alignment.CenterStart))
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Kicker(kicker)
            Text(title, color = SipDeepTeal, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        trailing()
    }
}

@Composable
internal fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    activeColor: Color = SipTeal
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) activeColor else Color.White)
            .border(1.dp, if (selected) activeColor else SipBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else SipMuted
        )
    }
}

internal fun initialsOf(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

@Composable
internal fun TransactionRow(t: Txn) {
    val isIn = t.qty > 0
    SipCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(
                icon = if (isIn) Icons.Outlined.Download else Icons.Outlined.Upload,
                tint = if (isIn) SipTeal else SipRed,
                bg = if (isIn) SipMint else SipRedBg,
                size = 42.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(t.item, color = SipDeepTeal, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(t.person, color = Color(0xFFB5835A), fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Text(t.time, color = SipLight, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isIn) "+${t.qty}" else "−${-t.qty}",
                    color = if (isIn) SipTeal else SipRed,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(if (isIn) "Stock In" else "Stock Out", color = SipMuted, fontSize = 10.sp)
            }
        }
    }
}
