package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.core.formatDate
import com.example.data.ExportReportDocument
import com.example.data.PaymentMethod
import com.example.data.ReportExporter
import com.example.data.TransactionEntity
import com.example.data.TxType
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.PilotCard
import com.example.ui.components.PilotHeroGradientBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite

@Composable
fun FinanceScreen(
    snapshot: BusinessUiSnapshot,
    initialShowAddExpense: Boolean = false,
    onConsumeInitialAdd: () -> Unit = {},
    onAddTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onToast: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val m = snapshot.metrics
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    var selectedTab by remember { mutableIntStateOf(0) }
    var filterType by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(initialShowAddExpense) }
    var presetType by remember { mutableStateOf(if (initialShowAddExpense) TxType.EXPENSE else TxType.EXPENSE) }
    var exportDoc by remember { mutableStateOf<ExportReportDocument?>(null) }

    if (initialShowAddExpense && !showAddDialog) {
        onConsumeInitialAdd()
    }

    val filteredTx = remember(snapshot.transactions, filterType) {
        if (filterType == "ALL") snapshot.transactions
        else snapshot.transactions.filter { it.type == filterType }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(s.summaryTab) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(s.ledgerTab) })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        PilotHeroGradientBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.cashBalance, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.72f))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        formatCurrency(m.availableCashBalance, currency, hidden),
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = PureWhite
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        exportDoc = ReportExporter.buildProfitAndLossReport(
                                            business = snapshot.business,
                                            metrics = m,
                                            rangeLabel = if (s.isArabic) "كامل الفترة المسجلة" else "All Recorded Data",
                                            rangeRevenue = m.totalRevenue,
                                            rangeCogs = m.cogsTotal,
                                            rangeExpenses = m.operatingExpenses,
                                            rangePurchases = m.totalPurchases,
                                            rangeSupplierPayments = m.totalSupplierPayments,
                                            rangeCustomerPayments = m.totalCustomerPayments,
                                            isArabic = s.isArabic
                                        )
                                    },
                                    modifier = Modifier.testTag("finance_export_pnl_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FileDownload,
                                        contentDescription = s.exportPdf,
                                        tint = PureWhite
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(s.clearDistinctionNote, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                        }
                    }

                    // P&L Distinction Card
                    item {
                        PilotCard {
                            Text(s.profitAndLoss, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(12.dp))
                            FinanceLineRow(s.totalRevenue, formatCurrency(m.totalRevenue, currency, hidden), colors.profit)
                            FinanceDivider()
                            FinanceLineRow(if (s.isArabic) "تكلفة البضاعة المباعة (COGS)" else "Cost of Goods Sold", formatCurrency(m.cogsTotal, currency, hidden), MaterialTheme.colorScheme.onSurfaceVariant)
                            FinanceDivider()
                            FinanceLineRow(s.grossProfit, formatCurrency(m.grossProfit, currency, hidden), colors.info, bold = true)
                            FinanceDivider()
                            FinanceLineRow(s.operatingCosts, formatCurrency(m.operatingExpenses, currency, hidden), colors.loss)
                            FinanceDivider()
                            FinanceLineRow(s.netProfit, formatCurrency(m.netProfit, currency, hidden), if (m.netProfit >= 0) colors.profit else colors.loss, bold = true)
                        }
                    }

                    // Debts & Balances Card
                    item {
                        PilotCard {
                            Text(if (s.isArabic) "الديون والمستحقات" else "Debts & Balances", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.height(12.dp))
                            FinanceLineRow("${s.customerReceivables} (${m.unpaidInvoicesCount})", formatCurrency(m.customerReceivables, currency, hidden), colors.warning, bold = true)
                            FinanceDivider()
                            FinanceLineRow(s.supplierPayables, formatCurrency(m.supplierPayables, currency, hidden), colors.loss, bold = true)
                            FinanceDivider()
                            FinanceLineRow(s.purchase, formatCurrency(m.totalPurchases, currency, hidden), MaterialTheme.colorScheme.onSurfaceVariant)
                            FinanceDivider()
                            FinanceLineRow(s.supplierPayment, formatCurrency(m.totalSupplierPayments, currency, hidden), colors.info)
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                exportDoc = ReportExporter.buildFinancialLedgerReport(
                                    business = snapshot.business,
                                    transactions = filteredTx,
                                    rangeLabel = if (filterType == "ALL") (if (s.isArabic) "جميع الحركات" else "All Entries") else filterType,
                                    isArabic = s.isArabic
                                )
                            },
                            modifier = Modifier.testTag("finance_export_ledger_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = s.exportPdf,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        val chips = listOf(
                            "ALL" to s.all,
                            TxType.INCOME to s.income,
                            TxType.EXPENSE to s.expense,
                            TxType.PURCHASE to s.purchase,
                            TxType.CUSTOMER_PAYMENT to s.customerPayment,
                            TxType.SUPPLIER_PAYMENT to s.supplierPayment
                        )
                        chips.forEach { (key, label) ->
                            FilterChip(
                                selected = filterType == key,
                                onClick = { filterType = key },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (filteredTx.isEmpty()) {
                        EmptyStateView(
                            title = s.noTransactions,
                            icon = Icons.Outlined.ReceiptLong,
                            actionLabel = s.addTransaction,
                            onAction = { showAddDialog = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredTx, key = { it.id }) { tx ->
                                TransactionRowCard(
                                    tx = tx,
                                    currency = currency,
                                    hidden = hidden,
                                    onDelete = { onDeleteTransaction(tx) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                presetType = TxType.EXPENSE
                showAddDialog = true
            },
            containerColor = CrimsonPrimary,
            contentColor = PureWhite,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("finance_add_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = s.addTransaction)
        }
    }

    if (showAddDialog) {
        AddTransactionDialog(
            initialType = presetType,
            onDismiss = {
                showAddDialog = false
                onConsumeInitialAdd()
            },
            onSave = { tx ->
                onAddTransaction(tx)
                showAddDialog = false
                onConsumeInitialAdd()
            }
        )
    }

    exportDoc?.let { doc ->
        ExportReportSheet(
            document = doc,
            onDismiss = { exportDoc = null },
            onResultToast = onToast
        )
    }
}

@Composable
private fun FinanceLineRow(label: String, value: String, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
    }
}

@Composable
private fun FinanceDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    currency: String,
    hidden: Boolean,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val isInflow = tx.type == TxType.INCOME || tx.type == TxType.CUSTOMER_PAYMENT
    val (typeLabel, fg, bg, icon) = when (tx.type) {
        TxType.INCOME -> Quad(s.income, colors.profit, colors.profitBg, Icons.Outlined.ArrowDownward)
        TxType.CUSTOMER_PAYMENT -> Quad(s.customerPayment, colors.profit, colors.profitBg, Icons.Outlined.Payments)
        TxType.EXPENSE -> Quad(s.expense, colors.loss, colors.lossBg, Icons.Outlined.ArrowUpward)
        TxType.PURCHASE -> Quad(s.purchase, colors.warning, colors.warningBg, Icons.Outlined.ShoppingBag)
        else -> Quad(s.supplierPayment, colors.info, colors.infoBg, Icons.Outlined.AccountBalanceWallet)
    }

    PilotCard(contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tx.description.ifBlank { tx.category.ifBlank { typeLabel } },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(typeLabel, fg, bg)
                    Text(
                        formatDate(tx.dateMillis, s.isArabic),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (isInflow) "+" else "-") + formatCurrency(tx.amount, currency, hidden),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isInflow) colors.profit else colors.loss
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    initialType: String = TxType.EXPENSE,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var type by remember { mutableStateOf(initialType) }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var typeExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val types = listOf(
        TxType.EXPENSE to s.expense,
        TxType.INCOME to s.income,
        TxType.PURCHASE to s.purchase,
        TxType.CUSTOMER_PAYMENT to s.customerPayment,
        TxType.SUPPLIER_PAYMENT to s.supplierPayment
    )
    val methods = listOf(
        PaymentMethod.CASH to s.cash,
        PaymentMethod.BANK to s.bankTransfer,
        PaymentMethod.CARD to s.card,
        PaymentMethod.CREDIT to s.credit
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addTransaction, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = typeExpanded, onExpandedChange = { typeExpanded = it }) {
                    OutlinedTextField(
                        value = types.firstOrNull { it.first == type }?.second ?: type,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (s.isArabic) "نوع الحركة" else "Entry Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                        types.forEach { (k, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { type = k; typeExpanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; err = null },
                    label = { Text(s.amount) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(s.category) },
                    placeholder = { Text(if (s.isArabic) "إيجار، رواتب، تسويق..." else "Rent, Salaries, Marketing...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(s.description) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = methodExpanded, onExpandedChange = { methodExpanded = it }) {
                    OutlinedTextField(
                        value = methods.firstOrNull { it.first == paymentMethod }?.second ?: paymentMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.paymentMethod) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(methodExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(expanded = methodExpanded, onDismissRequest = { methodExpanded = false }) {
                        methods.forEach { (k, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { paymentMethod = k; methodExpanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.notesOptional) },
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        err = s.fillRequiredFields
                    } else {
                        onSave(
                            TransactionEntity(
                                businessId = "",
                                type = type,
                                amount = amt,
                                category = category.trim().ifBlank { types.firstOrNull { it.first == type }?.second ?: type },
                                description = description.trim(),
                                paymentMethod = paymentMethod,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("tx_save_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
