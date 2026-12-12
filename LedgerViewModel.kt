package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.model.CustomerWithBalance
import com.example.data.local.model.LedgerTotals
import com.example.data.local.model.TransactionWithCustomer
import com.example.data.repository.BackupPreview
import com.example.data.repository.LedgerRepository
import com.example.util.BengaliFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class CustomerFilter {
    ALL,
    HAS_DUE,
    SETTLED
}

enum class ReportPeriodMode {
    DAILY,
    MONTHLY
}

data class TodaySummary(
    val todayCredit: Double = 0.0,
    val todayPayment: Double = 0.0,
    val transactionCount: Int = 0
)

data class DailyBucket(
    val dayOfMonth: Int,
    val credit: Double,
    val payment: Double
)

data class ReportUiState(
    val mode: ReportPeriodMode = ReportPeriodMode.DAILY,
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val monthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val dayOfMonth: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    val totalCredit: Double = 0.0,
    val totalPayment: Double = 0.0,
    val transactions: List<TransactionWithCustomer> = emptyList(),
    val dailyBuckets: List<DailyBucket> = emptyList()
) {
    val netChange: Double get() = totalCredit - totalPayment

    val periodLabel: String
        get() = when (mode) {
            ReportPeriodMode.DAILY -> {
                val (start, _) = BengaliFormatter.dayBoundsMillis(year, monthZeroBased, dayOfMonth)
                BengaliFormatter.formatBengaliDateWithWeekday(start)
            }
            ReportPeriodMode.MONTHLY -> {
                BengaliFormatter.formatBengaliMonthYear(year, monthZeroBased)
            }
        }
}

data class CustomerDetailUiState(
    val customer: CustomerWithBalance? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val isLoading: Boolean = true
)

data class BackupStats(
    val customerCount: Int = 0,
    val transactionCount: Int = 0,
    val totalOutstanding: Double = 0.0
)

private data class ReportSelection(
    val mode: ReportPeriodMode = ReportPeriodMode.DAILY,
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val monthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val dayOfMonth: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
)

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LedgerRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = LedgerRepository(db.ledgerDao())
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _customerFilter = MutableStateFlow(CustomerFilter.ALL)
    val customerFilter: StateFlow<CustomerFilter> = _customerFilter.asStateFlow()

    private val _reportSelection = MutableStateFlow(ReportSelection())

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val allCustomers: StateFlow<List<CustomerWithBalance>> =
        repository.observeCustomersWithBalance()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredCustomers: StateFlow<List<CustomerWithBalance>> = combine(
        allCustomers,
        _searchQuery,
        _customerFilter
    ) { customers, query, filter ->
        val trimmedQuery = query.trim()
        val normalizedQueryDigits = BengaliFormatter.normalizeDigits(trimmedQuery)
        customers.filter { item ->
            val matchesFilter = when (filter) {
                CustomerFilter.ALL -> true
                CustomerFilter.HAS_DUE -> item.balance > 0.009
                CustomerFilter.SETTLED -> item.balance <= 0.009
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                val normalizedPhone = BengaliFormatter.normalizeDigits(item.customer.phone)
                item.customer.name.contains(trimmedQuery, ignoreCase = true) ||
                    normalizedPhone.contains(normalizedQueryDigits, ignoreCase = true) ||
                    item.customer.phone.contains(trimmedQuery, ignoreCase = true)
            }
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerTotals: StateFlow<LedgerTotals> = allCustomers.map { customers ->
        val totalOutstanding = customers.sumOf { maxOf(0.0, it.balance) }
        val totalCredit = customers.sumOf { it.totalCredit }
        val totalPayment = customers.sumOf { it.totalPayment }
        val dueCount = customers.count { it.balance > 0.009 }
        LedgerTotals(
            totalOutstanding = totalOutstanding,
            totalCredit = totalCredit,
            totalPayment = totalPayment,
            customersWithDueCount = dueCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LedgerTotals())

    private val todayBounds = BengaliFormatter.todayBoundsMillis()

    val todaySummary: StateFlow<TodaySummary> =
        repository.observeTransactionsInRange(todayBounds.first, todayBounds.second)
            .map { transactions ->
                TodaySummary(
                    todayCredit = transactions
                        .filter { it.transaction.type == TransactionType.CREDIT }
                        .sumOf { it.transaction.amount },
                    todayPayment = transactions
                        .filter { it.transaction.type == TransactionType.PAYMENT }
                        .sumOf { it.transaction.amount },
                    transactionCount = transactions.size
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodaySummary())

    val recentTransactions: StateFlow<List<TransactionWithCustomer>> =
        repository.observeRecentTransactions(limit = 15)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportState: StateFlow<ReportUiState> = _reportSelection.flatMapLatest { sel ->
        val (start, end) = when (sel.mode) {
            ReportPeriodMode.DAILY -> BengaliFormatter.dayBoundsMillis(
                sel.year,
                sel.monthZeroBased,
                sel.dayOfMonth
            )
            ReportPeriodMode.MONTHLY -> BengaliFormatter.monthBoundsMillis(
                sel.year,
                sel.monthZeroBased
            )
        }
        repository.observeTransactionsInRange(start, end).map { list ->
            val totalCredit = list
                .filter { it.transaction.type == TransactionType.CREDIT }
                .sumOf { it.transaction.amount }
            val totalPayment = list
                .filter { it.transaction.type == TransactionType.PAYMENT }
                .sumOf { it.transaction.amount }

            val buckets = if (sel.mode == ReportPeriodMode.MONTHLY) {
                val cal = Calendar.getInstance()
                val grouped = list.groupBy { tx ->
                    cal.timeInMillis = tx.transaction.timestamp
                    cal.get(Calendar.DAY_OF_MONTH)
                }
                grouped.entries
                    .sortedBy { it.key }
                    .map { (day, txs) ->
                        DailyBucket(
                            dayOfMonth = day,
                            credit = txs.filter { it.transaction.type == TransactionType.CREDIT }
                                .sumOf { it.transaction.amount },
                            payment = txs.filter { it.transaction.type == TransactionType.PAYMENT }
                                .sumOf { it.transaction.amount }
                        )
                    }
            } else {
                emptyList()
            }

            ReportUiState(
                mode = sel.mode,
                year = sel.year,
                monthZeroBased = sel.monthZeroBased,
                dayOfMonth = sel.dayOfMonth,
                totalCredit = totalCredit,
                totalPayment = totalPayment,
                transactions = list,
                dailyBuckets = buckets
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportUiState())

    val backupStats: StateFlow<BackupStats> = allCustomers.map { list ->
        BackupStats(
            customerCount = list.size,
            transactionCount = list.sumOf { it.transactionCount },
            totalOutstanding = list.sumOf { maxOf(0.0, it.balance) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BackupStats())

    fun observeCustomerDetail(customerId: Long): Flow<CustomerDetailUiState> = combine(
        repository.observeCustomerWithBalance(customerId),
        repository.observeTransactionsForCustomer(customerId)
    ) { customer, transactions ->
        CustomerDetailUiState(
            customer = customer,
            transactions = transactions,
            isLoading = false
        )
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateCustomerFilter(filter: CustomerFilter) {
        _customerFilter.value = filter
    }

    fun selectReportMode(mode: ReportPeriodMode) {
        _reportSelection.value = _reportSelection.value.copy(mode = mode)
    }

    fun shiftReportPeriod(delta: Int) {
        val current = _reportSelection.value
        val cal = Calendar.getInstance().apply {
            clear()
            set(current.year, current.monthZeroBased, current.dayOfMonth)
        }
        when (current.mode) {
            ReportPeriodMode.DAILY -> cal.add(Calendar.DAY_OF_MONTH, delta)
            ReportPeriodMode.MONTHLY -> cal.add(Calendar.MONTH, delta)
        }
        _reportSelection.value = current.copy(
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun resetReportToToday() {
        val now = Calendar.getInstance()
        _reportSelection.value = _reportSelection.value.copy(
            year = now.get(Calendar.YEAR),
            monthZeroBased = now.get(Calendar.MONTH),
            dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun addCustomer(
        name: String,
        phone: String,
        notes: String = "",
        onCreated: ((Long) -> Unit)? = null
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val normalizedPhone = BengaliFormatter.normalizeDigits(phone.trim())
        viewModelScope.launch {
            val id = repository.addCustomer(trimmedName, normalizedPhone, notes)
            _snackbarMessages.tryEmit("নতুন গ্রাহক \"$trimmedName\" যোগ করা হয়েছে")
            onCreated?.invoke(id)
        }
    }

    fun updateCustomer(customerId: Long, name: String, phone: String, notes: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val normalizedPhone = BengaliFormatter.normalizeDigits(phone.trim())
        viewModelScope.launch {
            repository.updateCustomer(customerId, trimmedName, normalizedPhone, notes)
            _snackbarMessages.tryEmit("গ্রাহকের তথ্য আপডেট করা হয়েছে")
        }
    }

    fun deleteCustomer(customerId: Long, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteCustomer(customerId)
            _snackbarMessages.tryEmit("গ্রাহকের হিসাব মুছে ফেলা হয়েছে")
            onDeleted?.invoke()
        }
    }

    fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            repository.addTransaction(customerId, type, amount, note, timestamp)
            val msg = if (type == TransactionType.CREDIT) {
                "বাকি (${BengaliFormatter.formatTaka(amount)}) যোগ করা হয়েছে"
            } else {
                "জমা (${BengaliFormatter.formatTaka(amount)}) রেকর্ড করা হয়েছে"
            }
            _snackbarMessages.tryEmit(msg)
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        if (transaction.amount <= 0.0) return
        viewModelScope.launch {
            repository.updateTransaction(transaction)
            _snackbarMessages.tryEmit("লেনদেন আপডেট করা হয়েছে")
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            _snackbarMessages.tryEmit("লেনদেন মুছে ফেলা হয়েছে")
        }
    }

    suspend fun generateBackupJson(): String = repository.exportBackupJson()

    fun parseBackupJson(json: String): Result<BackupPreview> = repository.parseBackupJson(json)

    fun restoreFromBackup(preview: BackupPreview) {
        viewModelScope.launch {
            repository.restoreFromBackup(preview)
            _snackbarMessages.tryEmit(
                "${BengaliFormatter.toBengaliDigits(preview.customerCount)} জন গ্রাহক ও " +
                    "${BengaliFormatter.toBengaliDigits(preview.transactionCount)} টি লেনদেন রিস্টোর হয়েছে"
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _snackbarMessages.tryEmit("সকল তথ্য মুছে ফেলা হয়েছে")
        }
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
