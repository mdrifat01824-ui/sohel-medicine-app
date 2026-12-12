package com.example.data.local.model

import androidx.room.Embedded
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.TransactionEntity

data class CustomerWithBalance(
    @Embedded val customer: CustomerEntity,
    val totalCredit: Double,
    val totalPayment: Double,
    val balance: Double,
    val transactionCount: Int,
    val lastTransactionAt: Long?
)

data class TransactionWithCustomer(
    @Embedded val transaction: TransactionEntity,
    val customerName: String,
    val customerPhone: String
)

data class LedgerTotals(
    val totalOutstanding: Double = 0.0,
    val totalCredit: Double = 0.0,
    val totalPayment: Double = 0.0,
    val customersWithDueCount: Int = 0
)
