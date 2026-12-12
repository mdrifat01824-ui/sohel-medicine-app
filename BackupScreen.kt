package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.BackupPreview
import com.example.ui.BackupStats
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.theme.CreditRed
import com.example.ui.theme.EmeraldPrimary
import com.example.util.BengaliFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupScreen(
    stats: BackupStats,
    onGenerateBackupJson: suspend () -> String,
    onParseBackupJson: (String) -> Result<BackupPreview>,
    onRestoreBackup: (BackupPreview) -> Unit,
    onClearAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingRestorePreview by remember { mutableStateOf<BackupPreview?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            try {
                val json = withContext(Dispatchers.IO) { onGenerateBackupJson() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("ফাইল খোলা যায়নি")
                }
                onShowMessage("সম্পূর্ণ ডাটা ব্যাকআপ সফলভাবে সংরক্ষণ হয়েছে")
            } catch (_: Exception) {
                onShowMessage("ব্যাকআপ সংরক্ষণ করতে সমস্যা হয়েছে")
            } finally {
                isBusy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            try {
                val jsonText = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("ফাইল পড়া যায়নি")
                }
                val parsed = onParseBackupJson(jsonText)
                parsed.onSuccess { preview ->
                    pendingRestorePreview = preview
                }.onFailure {
                    onShowMessage("সঠিক ব্যাকআপ ফাইল নির্বাচন করুন")
                }
            } catch (_: Exception) {
                onShowMessage("ব্যাকআপ ফাইল পড়তে সমস্যা হয়েছে")
            } finally {
                isBusy = false
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ব্যাকআপ ও রিস্টোর",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sohel Model Medicine Shop-এর সকল হিসাব নিরাপদে সংরক্ষণ করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Database Status Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "বর্তমান সংরক্ষিত তথ্য",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatColumn(
                            label = "মোট গ্রাহক",
                            value = "${BengaliFormatter.toBengaliDigits(stats.customerCount)} জন"
                        )
                        StatColumn(
                            label = "মোট লেনদেন",
                            value = "${BengaliFormatter.toBengaliDigits(stats.transactionCount)} টি"
                        )
                        StatColumn(
                            label = "মোট বকেয়া",
                            value = BengaliFormatter.formatTaka(stats.totalOutstanding)
                        )
                    }
                }
            }
        }

        // Backup Export Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ডাটা ব্যাকআপ (এক্সপোর্ট)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "আপনার ফোনের স্টোরেজ বা গুগল ড্রাইভে সম্পূর্ণ গ্রাহক তালিকা ও লেনদেনের একটি JSON ব্যাকআপ ফাইল সংরক্ষণ করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("sohel_medicine_backup_$dateStamp.json")
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("export_backup_button")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ব্যাকআপ ফাইল সংরক্ষণ করুন")
                    }
                }
            }
        }

        // Restore Import Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ডাটা রিস্টোর (ইমপোর্ট)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "আগে সংরক্ষণ করা ব্যাকআপ ফাইল নির্বাচন করে আপনার সকল গ্রাহক ও বাকি-জমার হিসাব ফিরিয়ে আনুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("import_backup_button")
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ব্যাকআপ থেকে রিস্টোর করুন")
                    }
                }
            }
        }

        // Info & Danger Zone
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "স্থায়ী অফলাইন সংরক্ষণ",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "আপনার সকল হিসাব ডিভাইসের নিজস্ব Room ডাটাবেসে স্থায়ীভাবে সংরক্ষিত থাকে। অ্যাপ বন্ধ করলেও ডাটা মুছে যাবে না।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        enabled = !isBusy && (stats.customerCount > 0 || stats.transactionCount > 0),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CreditRed),
                        border = BorderStroke(1.dp, CreditRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clear_all_data_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("সব ডাটা মুছে ফেলুন")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    val preview = pendingRestorePreview
    if (preview != null) {
        AlertDialog(
            onDismissRequest = { pendingRestorePreview = null },
            title = { Text("ব্যাকআপ রিস্টোর নিশ্চিত করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "ফাইলে পাওয়া গেছে:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text("• গ্রাহক: ${BengaliFormatter.toBengaliDigits(preview.customerCount)} জন")
                            Text("• লেনদেন: ${BengaliFormatter.toBengaliDigits(preview.transactionCount)} টি")
                            Text("• তারিখ: ${BengaliFormatter.formatBengaliDateTime(preview.exportedAt)}")
                        }
                    }
                    Text(
                        text = "রিস্টোর করলে বর্তমান খাতার ডাটা পরিবর্তন হয়ে এই ব্যাকআপের তথ্য বসবে। আপনি কি চালিয়ে যেতে চান?",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackup(preview)
                        pendingRestorePreview = null
                    }
                ) {
                    Text("হ্যাঁ, রিস্টোর করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestorePreview = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showClearConfirm) {
        DeleteConfirmDialog(
            title = "সব ডাটা মুছে ফেলবেন?",
            message = "সকল গ্রাহক ও বাকি-জমার হিসাব স্থায়ীভাবে মুছে যাবে। আগে ব্যাকআপ নিয়ে না থাকলে তথ্য আর ফিরে পাওয়া যাবে না।",
            confirmText = "হ্যাঁ, সব মুছুন",
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                onClearAllData()
                showClearConfirm = false
            }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
