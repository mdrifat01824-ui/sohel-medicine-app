package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.model.CustomerWithBalance
import com.example.ui.theme.CreditRed
import com.example.ui.theme.CreditRedContainer
import com.example.ui.theme.PaymentGreen
import com.example.ui.theme.PaymentGreenContainer
import com.example.util.BengaliFormatter

@Composable
fun CustomerFormDialog(
    title: String,
    confirmLabel: String,
    initialName: String = "",
    initialPhone: String = "",
    initialNotes: String = "",
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, notes: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var notes by remember(initialNotes) { mutableStateOf(initialNotes) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null) nameError = null
                    },
                    label = { Text("গ্রাহকের নাম *") },
                    placeholder = { Text("যেমন: মোঃ করিম মিয়া") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    placeholder = { Text("০১৭XXXXXXXX") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ঠিকানা / মন্তব্য (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: বাজার রোড, নিয়মিত গ্রাহক") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = "অনুগ্রহ করে গ্রাহকের নাম লিখুন"
                    } else {
                        onConfirm(trimmed, phone.trim(), notes.trim())
                    }
                },
                modifier = Modifier.testTag("customer_save_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun TransactionFormDialog(
    customers: List<CustomerWithBalance>,
    fixedCustomer: CustomerWithBalance? = null,
    initialType: TransactionType = TransactionType.CREDIT,
    editingTransaction: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (customerId: Long, type: TransactionType, amount: Double, note: String) -> Unit
) {
    var selectedCustomer by remember(fixedCustomer, customers) {
        mutableStateOf(fixedCustomer ?: customers.firstOrNull())
    }
    var customerPickerExpanded by remember { mutableStateOf(false) }
    var pickerSearch by remember { mutableStateOf("") }

    var selectedType by remember(editingTransaction, initialType) {
        mutableStateOf(editingTransaction?.type ?: initialType)
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            } ?: ""
        )
    }
    var noteText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note ?: "")
    }
    var amountError by remember { mutableStateOf<String?>(null) }
    var customerError by remember { mutableStateOf<String?>(null) }

    val isEditing = editingTransaction != null
    val dialogTitle = when {
        isEditing -> "লেনদেন সম্পাদনা করুন"
        selectedType == TransactionType.CREDIT -> "নতুন বাকি লিখুন"
        else -> "গ্রাহকের জমা নিন"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == TransactionType.CREDIT,
                        onClick = { selectedType = TransactionType.CREDIT },
                        label = {
                            Text(
                                text = "বাকি (পাওনা)",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = if (selectedType == TransactionType.CREDIT) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CreditRedContainer,
                            selectedLabelColor = CreditRed,
                            selectedLeadingIconColor = CreditRed
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_credit_chip")
                    )

                    FilterChip(
                        selected = selectedType == TransactionType.PAYMENT,
                        onClick = { selectedType = TransactionType.PAYMENT },
                        label = {
                            Text(
                                text = "জমা (পরিশোধ)",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = if (selectedType == TransactionType.PAYMENT) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PaymentGreenContainer,
                            selectedLabelColor = PaymentGreen,
                            selectedLeadingIconColor = PaymentGreen
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_payment_chip")
                    )
                }

                if (fixedCustomer == null && !isEditing) {
                    Column {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (customerError != null) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.outline
                            ),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { customerPickerExpanded = true }
                                .testTag("customer_picker_field")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "গ্রাহক নির্বাচন করুন *",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = selectedCustomer?.let {
                                            "${it.customer.name} (বাকি: ${BengaliFormatter.formatTaka(it.balance)})"
                                        } ?: "কোনো গ্রাহক পাওয়া যায়নি",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "তালিকা খুলুন")
                            }
                        }

                        if (customerError != null) {
                            Text(
                                text = customerError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = customerPickerExpanded,
                            onDismissRequest = { customerPickerExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.78f)
                        ) {
                            OutlinedTextField(
                                value = pickerSearch,
                                onValueChange = { pickerSearch = it },
                                placeholder = { Text("গ্রাহক খুঁজুন...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            HorizontalDivider()
                            val filtered = customers.filter {
                                pickerSearch.isBlank() ||
                                    it.customer.name.contains(pickerSearch, ignoreCase = true) ||
                                    BengaliFormatter.normalizeDigits(it.customer.phone)
                                        .contains(BengaliFormatter.normalizeDigits(pickerSearch))
                            }
                            if (filtered.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("কোনো গ্রাহক নেই") },
                                    onClick = { customerPickerExpanded = false }
                                )
                            } else {
                                Column(modifier = Modifier.heightIn(max = 220.dp)) {
                                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                                        items(filtered, key = { it.customer.id }) { cust ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = cust.customer.name,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "${BengaliFormatter.formatPhone(cust.customer.phone)} • বাকি: ${BengaliFormatter.formatTaka(cust.balance)}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    selectedCustomer = cust
                                                    customerError = null
                                                    customerPickerExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val target = fixedCustomer ?: selectedCustomer
                    if (target != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = target.customer.name,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "বর্তমান বাকি: ${BengaliFormatter.formatTaka(target.balance)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        if (amountError != null) amountError = null
                    },
                    label = { Text("টাকার পরিমাণ (৳) *") },
                    placeholder = { Text("যেমন: ৫০০") },
                    prefix = { Text("৳ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = amountError != null,
                    supportingText = amountError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_amount_input")
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = {
                        Text(
                            if (selectedType == TransactionType.CREDIT) {
                                "ওষুধের বিবরণ / মন্তব্য (ঐচ্ছিক)"
                            } else {
                                "জমার বিবরণ / মন্তব্য (ঐচ্ছিক)"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            if (selectedType == TransactionType.CREDIT) {
                                "যেমন: নাপা এক্সটেন্ড, এন্টিবায়োটিক"
                            } else {
                                "যেমন: নগদ পরিশোধ / বিকাশ"
                            }
                        )
                    },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_note_input")
                )
            }
        },
        confirmButton = {
            val buttonColor = if (selectedType == TransactionType.CREDIT) CreditRed else PaymentGreen
            Button(
                onClick = {
                    val targetId = editingTransaction?.customerId ?: fixedCustomer?.customer?.id ?: selectedCustomer?.customer?.id
                    if (targetId == null) {
                        customerError = "অনুগ্রহ করে একজন গ্রাহক নির্বাচন করুন"
                        return@Button
                    }
                    val parsedAmount = BengaliFormatter.parseAmount(amountText)
                    if (parsedAmount == null) {
                        amountError = "সঠিক টাকার পরিমাণ লিখুন"
                        return@Button
                    }
                    onConfirm(targetId, selectedType, parsedAmount, noteText.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                modifier = Modifier.testTag("transaction_save_button")
            ) {
                Text(if (isEditing) "আপডেট করুন" else "সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun DeleteConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "মুছে ফেলুন",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("না, থাক")
            }
        }
    )
}
