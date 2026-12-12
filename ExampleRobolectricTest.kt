package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.TransactionType
import com.example.data.repository.LedgerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: LedgerRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LedgerRepository(database.ledgerDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name matches Sohel Model Medicine Shop`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sohel Model Medicine Shop", appName)
    }

    @Test
    fun `customer credit payment balance and backup restore work accurately`() = runBlocking {
        val customerId = repository.addCustomer("মোঃ করিম", "01711223344", "বাজার রোড")
        repository.addTransaction(customerId, TransactionType.CREDIT, 1500.0, "নাপা ও ভিটামিন")
        repository.addTransaction(customerId, TransactionType.PAYMENT, 500.0, "নগদ জমা")

        val customerWithBalance = repository.observeCustomerWithBalance(customerId).first()
        assertEquals(1500.0, customerWithBalance!!.totalCredit, 0.001)
        assertEquals(500.0, customerWithBalance.totalPayment, 0.001)
        assertEquals(1000.0, customerWithBalance.balance, 0.001)
        assertEquals(2, customerWithBalance.transactionCount)

        // Export JSON backup, clear database, then restore
        val backupJson = repository.exportBackupJson()
        repository.clearAllData()
        assertTrue(repository.observeCustomersWithBalance().first().isEmpty())

        val preview = repository.parseBackupJson(backupJson).getOrThrow()
        assertEquals(1, preview.customerCount)
        assertEquals(2, preview.transactionCount)

        repository.restoreFromBackup(preview)
        val restored = repository.observeCustomerWithBalance(customerId).first()
        assertEquals("মোঃ করিম", restored!!.customer.name)
        assertEquals(1000.0, restored.balance, 0.001)
    }
}
