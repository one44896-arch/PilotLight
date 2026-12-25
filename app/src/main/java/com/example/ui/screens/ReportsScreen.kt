package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.core.formatDate
import com.example.data.ExportFormat
import com.example.data.ExportReportDocument
import com.example.data.InvoiceStatus
import com.example.data.PilotRepository
import com.example.data.ReportExporter
import com.example.data.TxType
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.ExpensesDonutChart
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.PilotBarChart
import com.example.ui.components.PilotCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PilotThemeExtras
import java.util.Calendar
import kotlin.math.max

@Composable
fun ReportsScreen(
    snapshot: BusinessUiSnapshot,
    repo: PilotRepository,
    onToast: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    var rangeKey by remember { mutableStateOf("MONTHLY") } // DAILY, WEEKLY, MONTHLY, ANNUAL
    var reportKey by remember { mutableStateOf("PNL") } // PNL, LEDGER, SALES, INVENTORY, CUST_DEBT, SUP_DEBT
    var exportSheetDoc by remember { mutableStateOf<ExportReportDocument?>(null) }
    var exportInitialFormat by remember { mutableStateOf(ExportFormat.PDF) }

    val rangeLabel = when (rangeKey) {
        "DAILY" -> s.daily
        "WEEKLY" -> s.weekly
        "MONTHLY" -> s.monthly
        else -> s.annual
    }

    val startCutoff = remember(rangeKey) {
        Calendar.getInstance().apply {
            when (rangeKey) {
                "DAILY" -> add(Calendar.DAY_OF_YEAR, -1)
                "WEEKLY" -> add(Calendar.DAY_OF_YEAR, -7)
                "MONTHLY" -> add(Calendar.MONTH, -1)
                else -> add(Calendar.YEAR, -1)
            }
        }.timeInMillis
    }

    val rangeInvoices = remember(snapshot.invoices, startCutoff) {
        snapshot.invoices.filter { it.dateMillis >= startCutoff }
    }
    val rangeTxs = remember(snapshot.transactions, startCutoff) {
        snapshot.transactions.filter { it.dateMillis >= startCutoff }
    }

    val rev = rangeInvoices.sumOf { it.total } + rangeTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val cogs = rangeInvoices.sumOf { it.cogsTotal }
    val exp = rangeTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
    val purchases = rangeTxs.filter { it.type == TxType.PURCHASE }.sumOf { it.amount }
    val supPayments = rangeTxs.filter { it.type == TxType.SUPPLIER_PAYMENT }.sumOf { it.amount }
    val custPayments = rangeTxs.filter { it.type == TxType.CUSTOMER_PAYMENT }.sumOf { it.amount }
    val net = rev - cogs - exp

    fun openExport(format: ExportFormat) {
        exportInitialFormat = format
        exportSheetDoc = when (reportKey) {
            "LEDGER" -> ReportExporter.buildFinancialLedgerReport(
                business = snapshot.business,
                transactions = rangeTxs,
                rangeLabel = rangeLabel,
                isArabic = s.isArabic
            )
            "SALES" -> ReportExporter.buildSalesReport(
                business = snapshot.business,
                invoices = rangeInvoices,
                rangeLabel = rangeLabel,
                isArabic = s.isArabic
            )
            "INVENTORY" -> ReportExporter.buildInventoryReport(
                business = snapshot.business,
                products = snapshot.products,
                metrics = snapshot.metrics,
                isArabic = s.isArabic
            )
            "CUST_DEBT" -> ReportExporter.buildCustomerDebtReport(
                business = snapshot.business,
                invoices = snapshot.invoices,
                isArabic = s.isArabic
            )
            "SUP_DEBT" -> ReportExporter.buildSupplierDebtReport(
                business = snapshot.business,
                transactions = snapshot.transactions,
                metrics = snapshot.metrics,
                isArabic = s.isArabic
            )
            else -> ReportExporter.buildProfitAndLossReport(
                business = snapshot.business,
                metrics = snapshot.metrics,
                rangeLabel = rangeLabel,
                rangeRevenue = rev,
                rangeCogs = cogs,
                rangeExpenses = exp,
                rangePurchases = purchases,
                rangeSupplierPayments = supPayments,
                rangeCustomerPayments = custPayments,
                isArabic = s.isArabic
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date Range chips
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAILY" to s.daily, "WEEKLY" to s.weekly, "MONTHLY" to s.monthly, "ANNUAL" to s.annual).forEach { (k, label) ->
                    FilterChip(selected = rangeKey == k, onClick = { rangeKey = k }, label = { Text(label) })
                }
            }
        }

        // Report Type chips
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "PNL" to s.profitAndLoss,
                    "LEDGER" to (if (s.isArabic) "السجل المالي" else "Financial Ledger"),
                    "SALES" to s.salesReport,
                    "INVENTORY" to s.inventoryReport,
                    "CUST_DEBT" to s.customerDebtReport,
                    "SUP_DEBT" to s.supplierDebtReport
                ).forEach { (k, label) ->
                    FilterChip(selected = reportKey == k, onClick = { reportKey = k }, label = { Text(label) })
                }
            }
        }

        // Export Buttons
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { openExport(ExportFormat.PDF) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.exportPdf)
                }
                OutlinedButton(
                    onClick = { openExport(ExportFormat.CSV) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button")
                ) {
                    Icon(Icons.Outlined.Description, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.exportCsv)
                }
            }
        }

        // Dynamic Report Body
        item {
            PilotCard {
                when (reportKey) {
                    "PNL" -> {
                        Text(s.profitAndLoss, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(10.dp))
                        ReportRow(s.totalRevenue, formatCurrency(rev, currency, hidden), colors.profit)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        ReportRow("COGS", formatCurrency(cogs, currency, hidden), MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        ReportRow(s.grossProfit, formatCurrency(rev - cogs, currency, hidden), colors.info)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        ReportRow(s.operatingCosts, formatCurrency(exp, currency, hidden), colors.loss)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        ReportRow(s.netProfit, formatCurrency(net, currency, hidden), if (net >= 0) colors.profit else colors.loss, bold = true)
                    }
                    "LEDGER" -> {
                        Text(
                            if (s.isArabic) "السجل المالي (${rangeTxs.size})" else "Financial Ledger (${rangeTxs.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (rangeTxs.isEmpty()) Text(s.empty, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        rangeTxs.forEach { tx ->
                            val isIn = tx.type == TxType.INCOME || tx.type == TxType.CUSTOMER_PAYMENT
                            ReportRow(
                                "${formatDate(tx.dateMillis, s.isArabic)} • ${tx.description.ifBlank { tx.category }}",
                                (if (isIn) "+" else "-") + formatCurrency(tx.amount, currency, hidden),
                                if (isIn) colors.profit else colors.loss
                            )
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        }
                    }
                    "SALES" -> {
                        Text("${s.salesReport} (${rangeInvoices.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(8.dp))
                        if (rangeInvoices.isEmpty()) Text(s.empty, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        rangeInvoices.forEach {
                            ReportRow("${it.invoiceNumber} • ${it.customerName}", formatCurrency(it.total, currency, hidden), MaterialTheme.colorScheme.onSurface)
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        }
                    }
                    "INVENTORY" -> {
                        Text("${s.inventoryReport} (${snapshot.products.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(8.dp))
                        ReportRow(s.inventoryValue, formatCurrency(snapshot.metrics.totalInventoryValue, currency, hidden), colors.info, true)
                        ReportRow(s.expectedProfit, formatCurrency(snapshot.metrics.expectedInventoryGrossProfit, currency, hidden), colors.profit, true)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        snapshot.products.forEach {
                            ReportRow("${it.name} (${it.quantity})", formatCurrency(it.purchasePrice * it.quantity, currency, hidden), MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    "CUST_DEBT" -> {
                        val unpaid = snapshot.invoices.filter { it.status != InvoiceStatus.PAID }
                        Text(s.customerDebtReport, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(8.dp))
                        if (unpaid.isEmpty()) Text(s.empty, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        unpaid.forEach {
                            ReportRow("${it.invoiceNumber} • ${it.customerName}", formatCurrency(max(0.0, it.total - it.paidAmount), currency, hidden), colors.loss, true)
                        }
                    }
                    "SUP_DEBT" -> {
                        val supTxs = snapshot.transactions.filter { it.type == TxType.PURCHASE || it.type == TxType.SUPPLIER_PAYMENT }
                        Text(s.supplierDebtReport, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(8.dp))
                        ReportRow(s.supplierPayables, formatCurrency(snapshot.metrics.supplierPayables, currency, hidden), colors.loss, true)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        supTxs.forEach {
                            ReportRow(it.description.ifBlank { it.relatedEntityName }, formatCurrency(it.amount, currency, hidden), MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        item {
            PilotBarChart(
                title = s.monthlyRevenueChart,
                points = snapshot.metrics.monthlyRevVsExp,
                primaryColor = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFF93C5FD) else NavyPrimary,
                secondaryColor = CrimsonPrimary,
                primaryLegend = s.revenueLabel,
                secondaryLegend = s.expenseLabel
            )
        }

        item {
            ExpensesDonutChart(
                title = s.expensesBreakdown,
                slices = snapshot.metrics.expensesBreakdown,
                currency = currency,
                hidden = hidden
            )
        }
    }

    exportSheetDoc?.let { doc ->
        ExportReportSheet(
            document = doc,
            initialFormat = exportInitialFormat,
            onDismiss = { exportSheetDoc = null },
            onResultToast = onToast
        )
    }
}

@Composable
private fun ReportRow(label: String, value: String, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium)
        Text(value, style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}
