package com.example.data.repository

import com.example.data.local.dao.LedgerDao
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.model.CustomerWithBalance
import com.example.data.local.model.TransactionWithCustomer
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class BackupPreview(
    val customerCount: Int,
    val transactionCount: Int,
    val exportedAt: Long,
    val customers: List<CustomerEntity>,
    val transactions: List<TransactionEntity>
)

class LedgerRepository(private val dao: LedgerDao) {

    fun observeCustomersWithBalance(): Flow<List<CustomerWithBalance>> =
        dao.observeCustomersWithBalance()

    fun observeCustomerWithBalance(customerId: Long): Flow<CustomerWithBalance?> =
        dao.observeCustomerWithBalance(customerId)

    fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForCustomer(customerId)

    fun observeRecentTransactions(limit: Int = 20): Flow<List<TransactionWithCustomer>> =
        dao.observeRecentTransactions(limit)

    fun observeTransactionsInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<TransactionWithCustomer>> =
        dao.observeTransactionsInRange(startMillis, endMillis)

    suspend fun addCustomer(name: String, phone: String, notes: String = ""): Long {
        val now = System.currentTimeMillis()
        return dao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim(),
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateCustomer(customerId: Long, name: String, phone: String, notes: String) {
        val existing = dao.getCustomerById(customerId) ?: return
        dao.updateCustomer(
            existing.copy(
                name = name.trim(),
                phone = phone.trim(),
                notes = notes.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomer(customerId: Long) {
        dao.deleteCustomerById(customerId)
    }

    suspend fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ): Long {
        return dao.recordTransactionAndTouchCustomer(
            TransactionEntity(
                customerId = customerId,
                type = type,
                amount = amount,
                note = note.trim(),
                timestamp = timestamp
            )
        )
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        dao.updateTransaction(transaction.copy(note = transaction.note.trim()))
        dao.touchCustomerUpdatedAt(transaction.customerId, System.currentTimeMillis())
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        dao.deleteTransactionById(transaction.id)
        dao.touchCustomerUpdatedAt(transaction.customerId, System.currentTimeMillis())
    }

    suspend fun exportBackupJson(): String {
        val customers = dao.getAllCustomersOnce()
        val transactions = dao.getAllTransactionsOnce()

        val root = JSONObject().apply {
            put("app", "Sohel Model Medicine Shop")
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())

            val customersArray = JSONArray()
            customers.forEach { customer ->
                customersArray.put(
                    JSONObject().apply {
                        put("id", customer.id)
                        put("name", customer.name)
                        put("phone", customer.phone)
                        put("notes", customer.notes)
                        put("createdAt", customer.createdAt)
                        put("updatedAt", customer.updatedAt)
                    }
                )
            }
            put("customers", customersArray)

            val transactionsArray = JSONArray()
            transactions.forEach { tx ->
                transactionsArray.put(
                    JSONObject().apply {
                        put("id", tx.id)
                        put("customerId", tx.customerId)
                        put("type", tx.type.name)
                        put("amount", tx.amount)
                        put("note", tx.note)
                        put("timestamp", tx.timestamp)
                    }
                )
            }
            put("transactions", transactionsArray)
        }
        return root.toString(2)
    }

    fun parseBackupJson(jsonString: String): Result<BackupPreview> {
        return runCatching {
            val root = JSONObject(jsonString)
            val customersArray = root.getJSONArray("customers")
            val transactionsArray = root.getJSONArray("transactions")
            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

            val customers = mutableListOf<CustomerEntity>()
            val validCustomerIds = HashSet<Long>()
            for (i in 0 until customersArray.length()) {
                val obj = customersArray.getJSONObject(i)
                val id = obj.getLong("id")
                val name = obj.getString("name").trim()
                val phone = obj.optString("phone", "").trim()
                val notes = obj.optString("notes", "").trim()
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAt", createdAt)
                if (name.isNotEmpty()) {
                    validCustomerIds.add(id)
                    customers.add(
                        CustomerEntity(
                            id = id,
                            name = name,
                            phone = phone,
                            notes = notes,
                            createdAt = createdAt,
                            updatedAt = updatedAt
                        )
                    )
                }
            }

            val transactions = mutableListOf<TransactionEntity>()
            for (i in 0 until transactionsArray.length()) {
                val obj = transactionsArray.getJSONObject(i)
                val id = obj.getLong("id")
                val customerId = obj.getLong("customerId")
                if (!validCustomerIds.contains(customerId)) continue
                val typeStr = obj.getString("type")
                val type = TransactionType.valueOf(typeStr)
                val amount = obj.getDouble("amount")
                val note = obj.optString("note", "").trim()
                val timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                if (amount > 0.0) {
                    transactions.add(
                        TransactionEntity(
                            id = id,
                            customerId = customerId,
                            type = type,
                            amount = amount,
                            note = note,
                            timestamp = timestamp
                        )
                    )
                }
            }

            BackupPreview(
                customerCount = customers.size,
                transactionCount = transactions.size,
                exportedAt = exportedAt,
                customers = customers,
                transactions = transactions
            )
        }
    }

    suspend fun restoreFromBackup(preview: BackupPreview) {
        dao.replaceAllData(preview.customers, preview.transactions)
    }

    suspend fun clearAllData() {
        dao.clearEverything()
    }
}
