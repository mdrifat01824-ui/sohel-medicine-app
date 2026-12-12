package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.DailyBucket
import com.example.ui.ReportPeriodMode
import com.example.ui.ReportUiState
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.CreditRed
import com.example.ui.theme.CreditRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PaymentGreen
import com.example.ui.theme.PaymentGreenContainer
import com.example.util.BengaliFormatter

@Composable
fun ReportsScreen(
    reportState: ReportUiState,
    onSelectMode: (ReportPeriodMode) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onResetToToday: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "হিসাব রিপোর্ট",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "দৈনিক ও মাসিক বাকি-জমার সম্পূর্ণ বিবরণী",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Daily vs Monthly Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = reportState.mode == ReportPeriodMode.DAILY,
                    onClick = { onSelectMode(ReportPeriodMode.DAILY) },
                    leadingIcon = {
                        Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    label = {
                        Text(
                            text = "দৈনিক রিপোর্ট",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("report_daily_tab")
                )

                FilterChip(
                    selected = reportState.mode == ReportPeriodMode.MONTHLY,
                    onClick = { onSelectMode(ReportPeriodMode.MONTHLY) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "মাসিক রিপোর্ট",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("report_monthly_tab")
                )
            }
        }

        // Period Navigator
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onPreviousPeriod,
                        modifier = Modifier.testTag("report_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "পূর্ববর্তী"
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = reportState.periodLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        TextButton(
                            onClick = onResetToToday,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (reportState.mode == ReportPeriodMode.DAILY) "আজকের দিন" else "চলতি মাস",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    IconButton(
                        onClick = onNextPeriod,
                        modifier = Modifier.testTag("report_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "পরবর্তী"
                        )
                    }
                }
            }
        }

        // Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportMetricCard(
                        title = "মোট বাকি",
                        value = BengaliFormatter.formatTaka(reportState.totalCredit),
                        accentColor = CreditRed,
                        containerColor = CreditRedContainer.copy(alpha = 0.45f),
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetricCard(
                        title = "মোট জমা",
                        value = BengaliFormatter.formatTaka(reportState.totalPayment),
                        accentColor = PaymentGreen,
                        containerColor = PaymentGreenContainer.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val net = reportState.netChange
                    val netLabel = when {
                        net > 0.009 -> "নিট বাকি বৃদ্ধি"
                        net < -0.009 -> "নিট বেশি আদায়"
                        else -> "সমান হিসাব"
                    }
                    ReportMetricCard(
                        title = netLabel,
                        value = BengaliFormatter.formatTaka(kotlin.math.abs(net)),
                        accentColor = if (net > 0.009) CreditRed else PaymentGreen,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetricCard(
                        title = "মোট লেনদেন",
                        value = "${BengaliFormatter.toBengaliDigits(reportState.transactions.size)} টি",
                        accentColor = EmeraldPrimary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Monthly Chart when in Monthly mode and buckets exist
        if (reportState.mode == ReportPeriodMode.MONTHLY && reportState.dailyBuckets.isNotEmpty()) {
            item {
                MonthlyBreakdownChartCard(buckets = reportState.dailyBuckets)
            }
        }

        // Transaction List Header
        item {
            Text(
                text = "এই সময়ের লেনদেনসমূহ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (reportState.transactions.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EmptyLedgerState(
                        title = "এই সময়ে কোনো লেনদেন নেই",
                        subtitle = "অন্য তারিখ বা মাস নির্বাচন করে লেনদেনের রিপোর্ট দেখুন।"
                    )
                }
            }
        } else {
            items(reportState.transactions, key = { it.transaction.id }) { item ->
                TransactionRowCard(
                    transaction = item.transaction,
                    customerName = item.customerName,
                    onClick = { onCustomerClick(item.transaction.customerId) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ReportMetricCard(
    title: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@Composable
private fun MonthlyBreakdownChartCard(
    buckets: List<DailyBucket>,
    modifier: Modifier = Modifier
) {
    val displayed = buckets.takeLast(12)
    val maxVal = displayed.maxOfOrNull { maxOf(it.credit, it.payment) }?.coerceAtLeast(1.0) ?: 1.0

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "দৈনিক বাকি বনাম জমা",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(CreditRed)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("বাকি", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(PaymentGreen)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("জমা", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = displayed.size
                if (count == 0) return@Canvas
                val groupWidth = size.width / count
                val barWidth = (groupWidth * 0.28f).coerceAtLeast(6f).coerceAtMost(24f)
                val gap = barWidth * 0.35f

                displayed.forEachIndexed { index, bucket ->
                    val centerX = groupWidth * index + groupWidth / 2f
                    val creditH = ((bucket.credit / maxVal) * (size.height - 8f)).toFloat()
                    val paymentH = ((bucket.payment / maxVal) * (size.height - 8f)).toFloat()

                    if (creditH > 0f) {
                        drawRoundRect(
                            color = CreditRed,
                            topLeft = Offset(centerX - barWidth - gap / 2f, size.height - creditH),
                            size = Size(barWidth, creditH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                    if (paymentH > 0f) {
                        drawRoundRect(
                            color = PaymentGreen,
                            topLeft = Offset(centerX + gap / 2f, size.height - paymentH),
                            size = Size(barWidth, paymentH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                displayed.forEach { bucket ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = BengaliFormatter.toBengaliDigits(bucket.dayOfMonth),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
