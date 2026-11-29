package com.example.sipsync.screens.inventory

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.EmojiFoodBeverage
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sipsync.ui.model.Beverage
import com.example.sipsync.ui.model.DefaultBeverageCategories
import com.example.sipsync.ui.theme.*

private fun categoryIcon(name: String): ImageVector = when (name) {
    "Bottled Water" -> Icons.Outlined.WaterDrop
    "Soft Drinks" -> Icons.Outlined.LocalDrink
    "Juice" -> Icons.Outlined.LocalBar
    "Bottled Tea" -> Icons.Outlined.EmojiFoodBeverage
    "Canned Coffee" -> Icons.Outlined.LocalCafe
    else -> Icons.Outlined.Category
}

@Composable
fun AddBeverageScreen(
    nextId: Int,
    onCancel: () -> Unit,
    onSave: (Beverage) -> Unit,
    existingCategories: List<String> = emptyList()
) {
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(DefaultBeverageCategories.first()) }
    var price by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var minStock by remember { mutableStateOf("") }

    var customCategories by remember { mutableStateOf(emptyList<String>()) }
    var showAddCategory by remember { mutableStateOf(false) }
    var newCategory by remember { mutableStateOf("") }

    val allCategories = (DefaultBeverageCategories + existingCategories + customCategories).distinct()
    val (tint, bg) = BeverageTilePalette[nextId % BeverageTilePalette.size]

    fun addCategory() {
        val clean = newCategory.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) {
            Toast.makeText(context, "Please enter a category name", Toast.LENGTH_SHORT).show()
            return
        }
        val matched = allCategories.firstOrNull { it.equals(clean, ignoreCase = true) }
        if (matched != null) {
            category = matched
        } else {
            customCategories = customCategories + clean
            category = clean
        }
        newCategory = ""
        showAddCategory = false
    }

    fun save() {
        val priceValue = price.toDoubleOrNull()
        val stockValue = if (stock.isBlank()) 0 else stock.toIntOrNull()
        val minValue = if (minStock.isBlank()) 10 else minStock.toIntOrNull()

        val error = when {
            name.isBlank() -> "Please enter the beverage name"
            priceValue == null -> "Please enter a valid price"
            stockValue == null || minValue == null -> "Please enter valid numbers"
            else -> null
        }
        if (error != null) {
            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            return
        }

        val validPrice = priceValue ?: return
        val validStock = stockValue ?: return
        val validMin = minValue ?: return

        val initials = name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }

        onSave(
            Beverage(
                id = nextId,
                name = name.trim(),
                category = category,
                price = validPrice,
                units = validStock,
                initials = initials,
                tint = tint,
                bg = bg,
                minStock = validMin
            )
        )
        Toast.makeText(context, "Beverage added", Toast.LENGTH_SHORT).show()
    }

    val cardShape = RoundedCornerShape(24.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        AddBeverageHeader(onCancel = onCancel)

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BeveragePreviewCard(
                name = name,
                category = category,
                priceText = price,
                stockText = stock,
                tint = tint,
                bg = bg,
                cardShape = cardShape
            )

            BeverageFormCard(
                cardShape = cardShape,
                allCategories = allCategories,
                selectedCategory = category,
                onSelectCategory = { category = it },
                onOpenNewCategory = { showAddCategory = true },
                name = name,
                onNameChange = { name = it },
                price = price,
                onPriceChange = { new ->
                    if (new.all { it.isDigit() || it == '.' } && new.count { it == '.' } <= 1) {
                        price = new
                    }
                },
                stock = stock,
                onStockChange = { new -> if (new.all { it.isDigit() }) stock = new },
                minStock = minStock,
                onMinStockChange = { new -> if (new.all { it.isDigit() }) minStock = new }
            )

            Spacer(Modifier.height(8.dp))
        }

        AddBeverageBottomBar(onCancel = onCancel, onSave = ::save)
    }

    if (showAddCategory) {
        NewCategoryDialog(
            value = newCategory,
            onValueChange = { if (it.length <= 24) newCategory = it },
            onConfirm = ::addCategory,
            onDismiss = {
                showAddCategory = false
                newCategory = ""
            }
        )
    }
}

@Composable
private fun AddBeverageHeader(onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val backShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .size(44.dp)
                .shadow(2.dp, backShape)
                .clip(backShape)
                .background(Color.White)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Back", tint = ScreenDeep)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                "OWNER MANAGEMENT",
                color = ScreenPink,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Text(
                "Add Beverage",
                color = ScreenDeep,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun BeveragePreviewCard(
    name: String,
    category: String,
    priceText: String,
    stockText: String,
    tint: Color,
    bg: Color,
    cardShape: RoundedCornerShape
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, cardShape)
            .clip(cardShape)
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(
            "PREVIEW",
            color = ScreenPink,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(category), null, tint = tint, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name.ifBlank { "Beverage Name" },
                    color = ScreenDeep,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "$category · ₱" + "%.2f".format(priceText.toDoubleOrNull() ?: 0.0),
                    color = ScreenMuted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${stockText.toIntOrNull() ?: 0}",
                    color = ScreenDeep,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScreenPinkSoft)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text("New", color = ScreenPink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BeverageFormCard(
    cardShape: RoundedCornerShape,
    allCategories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onOpenNewCategory: () -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    stock: String,
    onStockChange: (String) -> Unit,
    minStock: String,
    onMinStockChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, cardShape)
            .clip(cardShape)
            .background(Color.White)
            .padding(16.dp)
    ) {
        FormLabel("Category")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allCategories.forEach { cat ->
                CategoryTile(
                    label = cat,
                    icon = categoryIcon(cat),
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) }
                )
            }
            CategoryTile(
                label = "New",
                icon = Icons.Default.Add,
                selected = false,
                onClick = onOpenNewCategory
            )
        }

        Spacer(Modifier.height(16.dp))
        FormLabel("Beverage Name")
        FormField(
            value = name,
            onValueChange = onNameChange,
            placeholder = "e.g. PureSpring Water",
            keyboardType = KeyboardType.Text
        )

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                FormLabel("Price")
                FormField(
                    value = price,
                    onValueChange = onPriceChange,
                    placeholder = "0.00",
                    keyboardType = KeyboardType.Decimal,
                    prefix = "₱"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FormLabel("Initial Stock")
                FormField(
                    value = stock,
                    onValueChange = onStockChange,
                    placeholder = "0",
                    keyboardType = KeyboardType.Number,
                    centered = true
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                FormLabel("Min. Stock")
                FormField(
                    value = minStock,
                    onValueChange = onMinStockChange,
                    placeholder = "10",
                    keyboardType = KeyboardType.Number,
                    centered = true
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        val infoShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(infoShape)
                .background(ScreenPinkSoft)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Info, null, tint = ScreenPink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "Low-stock alert appears when the quantity reaches the minimum level.",
                color = ScreenMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun AddBeverageBottomBar(
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val btnShape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(btnShape)
                .background(Color.White)
                .border(1.dp, ScreenBorder, btnShape)
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            Text("Cancel", color = ScreenMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            modifier = Modifier
                .weight(1.6f)
                .height(52.dp)
                .shadow(8.dp, btnShape, ambientColor = ScreenPink, spotColor = ScreenPink)
                .clip(btnShape)
                .background(ScreenPink)
                .clickable(onClick = onSave),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Add beverage", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NewCategoryDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New category", color = ScreenDeep, fontWeight = FontWeight.ExtraBold) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                placeholder = { Text("e.g. Energy Drinks") }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Add", color = ScreenPink, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ScreenMuted)
            }
        }
    )
}

@Composable
private fun CategoryTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val isNew = label == "New"
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.padding(top = 6.dp, end = 6.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(shape)
                    .background(if (selected) ScreenPinkSoft else ScreenField)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) ScreenPink else ScreenFieldBorder,
                        shape = shape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    null,
                    tint = if (selected || isNew) ScreenPink else ScreenMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-6).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ScreenPink),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = if (selected || isNew) ScreenPink else ScreenMuted,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 12.sp,
            maxLines = 2
        )
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        color = ScreenDeep,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    prefix: String? = null,
    centered: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            color = ScreenDeep,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        ),
        cursorBrush = SolidColor(ScreenPink),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(ScreenField)
                    .border(
                        width = if (focused) 1.5.dp else 1.dp,
                        color = if (focused) ScreenPink else ScreenFieldBorder,
                        shape = shape
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (prefix != null) {
                    Text(prefix, color = ScreenMuted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = ScreenLight, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    inner()
                }
            }
        }
    )
}
