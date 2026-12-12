package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.ui.CustomerDetailUiState
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.TransactionFormDialog
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.CreditRed
import com.example.ui.theme.CreditRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PaymentGreen
import com.example.ui.theme.PaymentGreenContainer
import com.example.util.BengaliFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    detailState: CustomerDetailUiState,
    onBack: () -> Unit,
    onUpdateCustomer: (name: String, phone: String, notes: String) -> Unit,
    onDeleteCustomer: () -> Unit,
    onAddTransaction: (type: TransactionType, amount: Double, note: String) -> Unit,
    onUpdateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customerWithBalance = detailState.customer

    var showEditCustomerDialog by remember { mutableStateOf(false) }
    var showDeleteCustomerDialog by remember { mutableStateOf(false) }
    var transactionFormType by remember { mutableStateOf<TransactionType?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = customerWithBalance?.customer?.name ?: "গ্রাহকের বিবরণ",
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "পিছনে যান"
                        )
                    }
                },
                actions = {
                    if (customerWithBalance != null) {
                        if (customerWithBalance.customer.phone.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DIAL).apply {
                                        data = Uri.parse("tel:${customerWithBalance.customer.phone}")
                                    }
                                    context.startActivity(intent)
                                }
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "কল করুন")
                            }
                        }
                        IconButton(
                            onClick = { showEditCustomerDialog = true },
                            modifier = Modifier.testTag("edit_customer_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "গ্রাহক সম্পাদনা")
                        }
                        IconButton(
                            onClick = { showDeleteCustomerDialog = true },
                            modifier = Modifier.testTag("delete_customer_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "গ্রাহক মুছুন")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmeraldPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        if (detailState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (customerWithBalance == null) {
            EmptyLedgerState(
                title = "গ্রাহক খুঁজে পাওয়া যায়নি",
                subtitle = "এই গ্রাহকের হিসাবটি হয়তো মুছে ফেলা হয়েছে।",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
            return@Scaffold
        }

        val hasDue = customerWithBalance.balance > 0.009
        val hasAdvance = customerWithBalance.balance < -0.009

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Customer Summary Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = customerWithBalance.customer.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "মোবাইল: ${BengaliFormatter.formatPhone(customerWithBalance.customer.phone)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (customerWithBalance.customer.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "ঠিকানা/মন্তব্য: ${customerWithBalance.customer.notes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (hasDue) CreditRedContainer else PaymentGreenContainer
                            ) {
                                Text(
                                    text = when {
                                        hasDue -> "বাকি আছে"
                                        hasAdvance -> "অগ্রিম জমা"
                                        else -> "পরিশোধিত"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasDue) CreditRed else PaymentGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = when {
                                hasDue -> "মোট বকেয়া পাওনা"
                                hasAdvance -> "অগ্রিম জমা আছে"
                                else -> "বর্তমান বকেয়া"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = BengaliFormatter.formatTaka(
                                if (hasAdvance) -customerWithBalance.balance else customerWithBalance.balance
                            ),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasDue) CreditRed else PaymentGreen,
                            modifier = Modifier.testTag("customer_detail_balance")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CreditRedContainer.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "মোট বাকি",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CreditRed
                                    )
                                    Text(
                                        text = BengaliFormatter.formatTaka(customerWithBalance.totalCredit),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CreditRed
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PaymentGreenContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "মোট জমা",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PaymentGreen
                                    )
                                    Text(
                                        text = BengaliFormatter.formatTaka(customerWithBalance.totalPayment),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PaymentGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons (Add Credit / Record Payment)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { transactionFormType = TransactionType.CREDIT },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CreditRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("detail_add_credit_button")
                    ) {
                        Icon(
                            Icons.Default.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("বাকি যোগ করুন")
                    }

                    Button(
                        onClick = { transactionFormType = TransactionType.PAYMENT },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PaymentGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("detail_add_payment_button")
                    ) {
                        Icon(
                            Icons.Default.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("জমা নিন")
                    }
                }
            }

            // Transaction History Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "লেনদেনের ইতিহাস",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "মোট ${BengaliFormatter.toBengaliDigits(detailState.transactions.size)} টি",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (detailState.transactions.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EmptyLedgerState(
                            title = "কোনো লেনদেন রেকর্ড করা হয়নি",
                            subtitle = "উপরের \"বাকি যোগ করুন\" বা \"জমা নিন\" বোতামে ট্যাপ করে নতুন লেনদেন লিখুন।"
                        )
                    }
                }
            } else {
                items(detailState.transactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        onEditClick = { editingTransaction = tx },
                        onDeleteClick = { deletingTransaction = tx }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showEditCustomerDialog && customerWithBalance != null) {
        CustomerFormDialog(
            title = "গ্রাহকের তথ্য সম্পাদনা",
            confirmLabel = "আপডেট করুন",
            initialName = customerWithBalance.customer.name,
            initialPhone = customerWithBalance.customer.phone,
            initialNotes = customerWithBalance.customer.notes,
            onDismiss = { showEditCustomerDialog = false },
            onConfirm = { name, phone, notes ->
                onUpdateCustomer(name, phone, notes)
                showEditCustomerDialog = false
            }
        )
    }

    if (showDeleteCustomerDialog && customerWithBalance != null) {
        DeleteConfirmDialog(
            title = "গ্রাহক মুছে ফেলবেন?",
            message = "\"${customerWithBalance.customer.name}\"-এর নাম এবং তাঁর সকল লেনদেনের ইতিহাস স্থায়ীভাবে মুছে যাবে। আপনি কি নিশ্চিত?",
            onDismiss = { showDeleteCustomerDialog = false },
            onConfirm = {
                showDeleteCustomerDialog = false
                onDeleteCustomer()
            }
        )
    }

    val activeType = transactionFormType
    if (activeType != null && customerWithBalance != null) {
        TransactionFormDialog(
            customers = listOf(customerWithBalance),
            fixedCustomer = customerWithBalance,
            initialType = activeType,
            onDismiss = { transactionFormType = null },
            onConfirm = { _, type, amount, note ->
                onAddTransaction(type, amount, note)
                transactionFormType = null
            }
        )
    }

    val txToEdit = editingTransaction
    if (txToEdit != null && customerWithBalance != null) {
        TransactionFormDialog(
            customers = listOf(customerWithBalance),
            fixedCustomer = customerWithBalance,
            editingTransaction = txToEdit,
            onDismiss = { editingTransaction = null },
            onConfirm = { _, type, amount, note ->
                onUpdateTransaction(
                    txToEdit.copy(
                        type = type,
                        amount = amount,
                        note = note
                    )
                )
                editingTransaction = null
            }
        )
    }

    val txToDelete = deletingTransaction
    if (txToDelete != null) {
        DeleteConfirmDialog(
            title = "লেনদেন মুছে ফেলবেন?",
            message = "${BengaliFormatter.formatTaka(txToDelete.amount)} টাকার এই লেনদেনটি মুছে ফেললে গ্রাহকের বকেয়া হিসাব স্বয়ংক্রিয়ভাবে সমন্বয় হবে।",
            onDismiss = { deletingTransaction = null },
            onConfirm = {
                onDeleteTransaction(txToDelete)
                deletingTransaction = null
            }
        )
    }
}
