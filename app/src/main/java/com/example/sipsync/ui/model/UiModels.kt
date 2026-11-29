package com.example.sipsync.ui.model

import androidx.compose.ui.graphics.Color

/** Built-in categories. InventoryScreen also uses this list (plus any custom ones found on beverages). */
val DefaultBeverageCategories = listOf(
    "Bottled Water",
    "Soft Drinks",
    "Juice",
    "Bottled Tea",
    "Canned Coffee"
)

// ---------- UI models (built from the database in UiMappers.kt) ----------

data class Beverage(
    val id: Int,
    val name: String,
    val category: String,
    val price: Double,
    val units: Int,
    val initials: String,
    val tint: Color,
    val bg: Color,
    val minStock: Int = 10,
    val key: String = "" // database id (UUID)
)

data class Txn(
    val item: String,
    val person: String,
    val time: String,
    val qty: Int
)

// An employee account, as shown on the Owner's Profile page
data class EmployeeInfo(
    val id: String,
    val fullName: String,
    val username: String
)
