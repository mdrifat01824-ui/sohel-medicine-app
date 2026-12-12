package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.model.CustomerWithBalance
import com.example.data.local.model.TransactionWithCustomer
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {

    @Query(
        """
        SELECT 
            c.*,
            COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE 0.0 END), 0.0) AS totalCredit,
            COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPayment,
            COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE -t.amount END), 0.0) AS balance,
            COUNT(t.id) AS transactionCount,
            MAX(t.timestamp) AS lastTransactionAt
        FROM customers c
        LEFT JOIN transactions t ON c.id = t.customer_id
        GROUP BY c.id
        ORDER BY COALESCE(MAX(t.timestamp), c.updated_at) DESC, c.id DESC
        """
    )
    fun observeCustomersWithBalance(): Flow<List<CustomerWithBalance>>

    @Query(
        """
        SELECT 
            c.*,
            COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE 0.0 END), 0.0) AS totalCredit,
            COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPayment,
            COALESCE(SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE -t.amount END), 0.0) AS balance,
            COUNT(t.id) AS transactionCount,
            MAX(t.timestamp) AS lastTransactionAt
        FROM customers c
        LEFT JOIN transactions t ON c.id = t.customer_id
        WHERE c.id = :customerId
        GROUP BY c.id
        """
    )
    fun observeCustomerWithBalance(customerId: Long): Flow<CustomerWithBalance?>

    @Query("SELECT * FROM transactions WHERE customer_id = :customerId ORDER BY timestamp DESC, id DESC")
    fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT 
            t.*,
            c.name AS customerName,
            c.phone AS customerPhone
        FROM transactions t
        INNER JOIN customers c ON t.customer_id = c.id
        ORDER BY t.timestamp DESC, t.id DESC
        LIMIT :limit
        """
    )
    fun observeRecentTransactions(limit: Int = 20): Flow<List<TransactionWithCustomer>>

    @Query(
        """
        SELECT 
            t.*,
            c.name AS customerName,
            c.phone AS customerPhone
        FROM transactions t
        INNER JOIN customers c ON t.customer_id = c.id
        WHERE t.timestamp >= :startMillis AND t.timestamp < :endMillis
        ORDER BY t.timestamp DESC, t.id DESC
        """
    )
    fun observeTransactionsInRange(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<TransactionWithCustomer>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomerById(customerId: Long)

    @Query("SELECT * FROM customers WHERE id = :customerId LIMIT 1")
    suspend fun getCustomerById(customerId: Long): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    suspend fun deleteTransactionById(transactionId: Long)

    @Query("UPDATE customers SET updated_at = :timestamp WHERE id = :customerId")
    suspend fun touchCustomerUpdatedAt(customerId: Long, timestamp: Long)

    @Transaction
    suspend fun recordTransactionAndTouchCustomer(transaction: TransactionEntity): Long {
        val insertedId = insertTransaction(transaction)
        touchCustomerUpdatedAt(transaction.customerId, System.currentTimeMillis())
        return insertedId
    }

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Transaction
    suspend fun replaceAllData(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>
    ) {
        clearAllTransactions()
        clearAllCustomers()
        if (customers.isNotEmpty()) {
            insertCustomers(customers)
        }
        if (transactions.isNotEmpty()) {
            insertTransactions(transactions)
        }
    }

    @Transaction
    suspend fun clearEverything() {
        clearAllTransactions()
        clearAllCustomers()
    }
}
