package com.example.sipsync.data

import android.content.Context
import androidx.room.withTransaction
import com.example.sipsync.sync.SyncPayload
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

// How many Employee accounts the Owner may create
const val MAX_EMPLOYEES = 1
private const val MAX_LOGIN_TRIES = 5
private const val LOCK_MS = 30_000L

class Repository(private val db: AppDatabase, context: Context) {

    private val prefs = context.getSharedPreferences("sipsync", Context.MODE_PRIVATE)

    val deviceId: String
        get() = prefs.getString("deviceId", null)
            ?: UUID.randomUUID().toString().also {
                prefs.edit().putString("deviceId", it).apply()
            }

    // Auto sync on/off (remembered on this phone). On by default.
    var autoSyncEnabled: Boolean
        get() = prefs.getBoolean("autoSync", true)
        set(value) { prefs.edit().putBoolean("autoSync", value).apply() }

    val storeToken: String
        get() = prefs.getString("storeToken", null)
            ?: UUID.randomUUID().toString().also {
                prefs.edit().putString("storeToken", it).apply()
            }

    // ---------- Users ----------
    suspend fun hasUsers(): Boolean = db.userDao().count() > 0

    // Returns false if the username is already taken
    suspend fun createUser(username: String, password: String, fullName: String, role: String): Boolean {
        val user = newUser(UUID.randomUUID().toString(), username.trim(), password, role, fullName.trim())
        return db.userDao().insert(user) != -1L
    }

    // Live number of employee accounts (the UI uses it to block the "add employee" form)
    val employeeCount: Flow<Int> = db.userDao().observeCountByRole("EMPLOYEE")

    // Returns false if the username is taken OR the employee limit is already reached
    suspend fun createEmployee(username: String, password: String, fullName: String): Boolean {
        if (db.userDao().countByRole("EMPLOYEE") >= MAX_EMPLOYEES) return false
        if (PasswordHasher.problem(password) != null) return false
        return createUser(username, password, fullName, "EMPLOYEE")
    }

    // The employee accounts, for the Owner's "Manage Employee" page
    val employees: Flow<List<UserEntity>> = db.userDao().observeEmployees()

    // Decides if the phone that is syncing may use the employee account(s) stored here.
    //  - first phone to sync gets the account linked to it
    //  - the same phone is always allowed again
    //  - any other phone is refused (returns false)
    suspend fun claimEmployeeDevice(phoneId: String): Boolean {
        if (phoneId.isBlank()) return false
        val employees = db.userDao().getAll().filter { it.role == "EMPLOYEE" }
        if (employees.isEmpty()) return true
        if (employees.any { it.boundDeviceId == phoneId }) return true
        val free = employees.firstOrNull { it.boundDeviceId == null } ?: return false
        db.userDao().bindDevice(free.id, phoneId)
        return true
    }

    // Removes an employee account. Their past transactions stay in History.
    suspend fun deleteEmployee(id: String) {
        db.userDao().deleteEmployee(id)
    }

    // Returns the user if username + password are correct, otherwise null
    // After 5 wrong tries the login is locked for 30 seconds (the count is remembered on this phone).
    fun loginLockedSeconds(): Int {
        val left = prefs.getLong("lockUntil", 0L) - System.currentTimeMillis()
        return if (left > 0) ((left + 999) / 1000).toInt() else 0
    }

    suspend fun login(username: String, password: String): UserEntity? {
        if (loginLockedSeconds() > 0) return null
        val user = db.userDao().findByUsername(username.trim())
        val ok = withContext(Dispatchers.Default) {
            user != null && PasswordHasher.verify(password, user.salt, user.passwordHash)
        }
        if (!ok || user == null) {
            val fails = prefs.getInt("loginFails", 0) + 1
            prefs.edit().apply {
                if (fails >= MAX_LOGIN_TRIES) {
                    putInt("loginFails", 0)
                    putLong("lockUntil", System.currentTimeMillis() + LOCK_MS)
                } else putInt("loginFails", fails)
            }.apply()
            return null
        }
        prefs.edit().putInt("loginFails", 0).apply()
        if (PasswordHasher.needsUpgrade(user.passwordHash)) { // quietly move old accounts to the stronger hash
            val salt = PasswordHasher.newSalt()
            val newHash = withContext(Dispatchers.Default) { PasswordHasher.hash(password, salt) }
            db.userDao().updatePassword(user.id, newHash, salt)
            return db.userDao().findById(user.id)
        }
        return user
    }

    suspend fun userById(id: String): UserEntity? = db.userDao().findById(id)

    suspend fun updateName(userId: String, name: String) {
        db.userDao().updateName(userId, name.trim())
    }

    // Returns false if the current password is wrong
    suspend fun changePassword(user: UserEntity, current: String, newPassword: String): Boolean {
        if (!PasswordHasher.verify(current, user.salt, user.passwordHash)) return false
        if (PasswordHasher.problem(newPassword) != null) return false
        val salt = PasswordHasher.newSalt()
        db.userDao().updatePassword(user.id, PasswordHasher.hash(newPassword, salt), salt)
        return true
    }

    // ---------- Beverages ----------
    // Each beverage with its stock (the sum of its transactions)
    val beverages: Flow<List<BeverageWithStock>> = db.beverageDao().observeWithStock()

    suspend fun addBeverage(
        name: String,
        category: String,
        price: Double,
        minStock: Int,
        initialStock: Int,
        userId: String
    ) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        db.beverageDao().upsert(
            BeverageEntity(
                id = id,
                name = name.trim(),
                category = category,
                price = price,
                minStock = minStock,
                isDeleted = false,
                updatedAt = now
            )
        )
        // Opening stock is recorded as a normal Stock In, so stock stays "sum of transactions"
        if (initialStock > 0) recordStock(id, userId, initialStock)
    }

    suspend fun deleteBeverage(id: String) {
        db.beverageDao().softDelete(id, System.currentTimeMillis())
    }

    // ---------- Transactions ----------
    val allTransactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()

    fun transactionsFor(userId: String): Flow<List<TransactionEntity>> =
        db.transactionDao().observeForUser(userId)

    // Records transactions waiting to be sent to the other phone
    val pendingCount: Flow<Int> = db.transactionDao().observePendingCount()

    // signedQuantity: positive = Stock In, negative = Stock Out
    suspend fun recordStock(beverageId: String, userId: String, signedQuantity: Int) {
        db.transactionDao().insert(
            TransactionEntity(
                id = UUID.randomUUID().toString(),
                beverageId = beverageId,
                userId = userId,
                quantity = signedQuantity,
                createdAt = System.currentTimeMillis(),
                deviceId = deviceId,
                synced = false
            )
        )
    }

    // ---------- Wi-Fi Direct sync ----------
    // What this phone sends to the other one:
    //  - Owner:    employee accounts + the whole beverage catalog + unsynced transactions
    //  - Employee: unsynced transactions only (employees never change the catalog)
    // The Owner's own account is never sent.
    suspend fun buildSyncPayload(role: String): SyncPayload {
        val unsynced = db.transactionDao().getUnsynced()
        // A new Employee phone (no accounts yet) has no store of its own, so it sends no store id
        val token = if (role == "OWNER" || db.userDao().count() > 0) storeToken else ""
        return if (role == "OWNER") {
            SyncPayload(
                role = role,
                storeToken = token,
                users = db.userDao().getAll().filter { it.role == "EMPLOYEE" },
                beverages = db.beverageDao().getAll(),
                transactions = unsynced,
                deviceId = deviceId
            )
        } else {
            SyncPayload(role, token, emptyList(), emptyList(), unsynced, deviceId)
        }
    }

    // Saves what the other phone sent. Received transactions arrive already marked as synced.
    suspend fun applySyncPayload(p: SyncPayload) {
        if (p.role != "OWNER" && p.role != "EMPLOYEE") return
        db.withTransaction {
            if (p.role == "OWNER") {
                // The Employee phone joins the Owner's store
                if (p.storeToken.isNotBlank()) prefs.edit().putString("storeToken", p.storeToken).apply()
                // The Owner's list is the truth: remove employee accounts the Owner deleted
                val employeeIds = p.users.filter { it.role == "EMPLOYEE" }.map { it.id }
                if (employeeIds.isEmpty()) {
                    db.userDao().deleteAllEmployees()
                } else {
                    db.userDao().deleteEmployeesNotIn(employeeIds)
                }
                p.users.filter { it.role == "EMPLOYEE" }.forEach { db.userDao().insert(it) }
                // Newest change wins
                p.beverages.forEach { b ->
                    val current = db.beverageDao().findById(b.id)
                    if (current == null || b.updatedAt > current.updatedAt) db.beverageDao().upsert(b)
                }
            }
            // Transactions that arrive from the other phone are already safe there,
            // so store them as synced (they must not show up as "ready to send" here)
            db.transactionDao().insertAll(p.transactions.map { it.copy(synced = true) })
        }
    }

    suspend fun markTransactionsSynced(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(500).forEach { db.transactionDao().markSynced(it) }
    }

    // ---------- Password hashing (see PasswordHasher.kt) ----------
    private fun newUser(id: String, username: String, password: String, role: String, fullName: String): UserEntity {
        val salt = PasswordHasher.newSalt()
        return UserEntity(id, username, PasswordHasher.hash(password, salt), salt, role, fullName)
    }
}