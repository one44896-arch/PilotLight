package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.core.formatDate
import com.example.data.CartLine
import com.example.data.CustomerEntity
import com.example.data.InvoiceStatus
import com.example.data.PaymentMethod
import com.example.data.SaleInvoiceEntity
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PilotCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    snapshot: BusinessUiSnapshot,
    initialShowCreate: Boolean = false,
    onConsumeInitialCreate: () -> Unit = {},
    onCreateSale: (
        customer: CustomerEntity?,
        lines: List<CartLine>,
        discount: Double,
        paidAmount: Double,
        method: String,
        notes: String
    ) -> Unit,
    onRecordPayment: (SaleInvoiceEntity, Double, String) -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val context = LocalContext.current
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    var statusFilter by remember { mutableStateOf("ALL") }
    var showCreateSheet by remember { mutableStateOf(initialShowCreate) }
    var selectedInvoice by remember { mutableStateOf<SaleInvoiceEntity?>(null) }

    val filtered = remember(snapshot.invoices, statusFilter) {
        if (statusFilter == "ALL") snapshot.invoices
        else snapshot.invoices.filter { it.status == statusFilter }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = statusFilter == "ALL", onClick = { statusFilter = "ALL" }, label = { Text("${s.all} (${snapshot.invoices.size})") })
                FilterChip(selected = statusFilter == InvoiceStatus.PAID, onClick = { statusFilter = InvoiceStatus.PAID }, label = { Text(s.paid) })
                FilterChip(selected = statusFilter == InvoiceStatus.PARTIAL, onClick = { statusFilter = InvoiceStatus.PARTIAL }, label = { Text(s.partial) })
                FilterChip(selected = statusFilter == InvoiceStatus.UNPAID, onClick = { statusFilter = InvoiceStatus.UNPAID }, label = { Text(s.unpaid) })
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    title = s.noSales,
                    icon = Icons.Outlined.ReceiptLong,
                    actionLabel = s.createInvoice,
                    onAction = { showCreateSheet = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { inv ->
                        val (statusLabel, fg, bg) = when (inv.status) {
                            InvoiceStatus.PAID -> Triple(s.paid, colors.profit, colors.profitBg)
                            InvoiceStatus.PARTIAL -> Triple(s.partial, colors.warning, colors.warningBg)
                            else -> Triple(s.unpaid, colors.loss, colors.lossBg)
                        }
                        val remaining = (inv.total - inv.paidAmount).coerceAtLeast(0.0)
                        PilotCard(onClick = { selectedInvoice = inv }, contentPadding = PaddingValues(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${inv.invoiceNumber} • ${inv.customerName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(formatDate(inv.dateMillis, s.isArabic), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusBadge(statusLabel, fg, bg)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${s.total}: ${formatCurrency(inv.total, currency, hidden)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                if (remaining > 0.01) {
                                    Text("${s.remaining}: ${formatCurrency(remaining, currency, hidden)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = colors.loss)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = CrimsonPrimary,
            contentColor = PureWhite,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 18.dp).testTag("sales_add_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = s.createInvoice)
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateSheet = false; onConsumeInitialCreate() }) {
            NewInvoiceBuilderContent(
                snapshot = snapshot,
                onSave = { cust, lines, disc, paid, method, notes ->
                    onCreateSale(cust, lines, disc, paid, method, notes)
                    showCreateSheet = false
                    onConsumeInitialCreate()
                },
                onCancel = { showCreateSheet = false; onConsumeInitialCreate() }
            )
        }
    }

    selectedInvoice?.let { inv ->
        val items = snapshot.saleItems.filter { it.invoiceId == inv.id }
        var showPayDialog by remember(inv.id) { mutableStateOf(false) }
        val remaining = (inv.total - inv.paidAmount).coerceAtLeast(0.0)

        ModalBottomSheet(onDismissRequest = { selectedInvoice = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${s.invoiceDetails} ${inv.invoiceNumber}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    IconButton(onClick = {
                        val txt = buildString {
                            appendLine("PILOTLIGHT Invoice ${inv.invoiceNumber}")
                            appendLine("Customer: ${inv.customerName}")
                            appendLine("Date: ${formatDate(inv.dateMillis, s.isArabic)}")
                            items.forEach { appendLine("- ${it.productName} x${it.quantity} = ${it.lineTotal} $currency") }
                            appendLine("Discount: ${inv.discount} $currency")
                            appendLine("Total: ${inv.total} $currency")
                            appendLine("Paid: ${inv.paidAmount} $currency | Remaining: $remaining $currency")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        context.startActivity(Intent.createChooser(intent, s.shareInvoice))
                    }) {
                        Icon(Icons.Outlined.Share, s.shareInvoice)
                    }
                }
                Text(inv.customerName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                items.forEach { line ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${line.productName} × ${line.quantity}", style = MaterialTheme.typography.bodyMedium)
                        Text(formatCurrency(line.lineTotal, currency, hidden), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.subtotal); Text(formatCurrency(inv.subtotal, currency, hidden))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.discount); Text("-${formatCurrency(inv.discount, currency, hidden)}", color = colors.loss)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.total, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(formatCurrency(inv.total, currency, hidden), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.paidAmount, color = colors.profit)
                    Text(formatCurrency(inv.paidAmount, currency, hidden), color = colors.profit, fontWeight = FontWeight.Bold)
                }
                if (remaining > 0.01) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.remaining, color = colors.loss)
                        Text(formatCurrency(remaining, currency, hidden), color = colors.loss, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showPayDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Payments, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.recordPayment)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (showPayDialog) {
            var payText by remember { mutableStateOf(remaining.toString()) }
            AlertDialog(
                onDismissRequest = { showPayDialog = false },
                title = { Text(s.recordPayment) },
                text = {
                    OutlinedTextField(
                        value = payText,
                        onValueChange = { payText = it },
                        label = { Text(s.amount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        val amt = payText.toDoubleOrNull() ?: 0.0
                        if (amt > 0) {
                            onRecordPayment(inv, amt, PaymentMethod.CASH)
                            showPayDialog = false
                            selectedInvoice = null
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)) { Text(s.confirm) }
                },
                dismissButton = { TextButton(onClick = { showPayDialog = false }) { Text(s.cancel) } }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewInvoiceBuilderContent(
    snapshot: BusinessUiSnapshot,
    onSave: (CustomerEntity?, List<CartLine>, Double, Double, String, String) -> Unit,
    onCancel: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = snapshot.business?.currency ?: "SAR"
    val cart = remember { mutableStateMapOf<Long, Int>() }
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var custExpanded by remember { mutableStateOf(false) }
    var discountStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }

    val lines = snapshot.products.mapNotNull { p ->
        val q = cart[p.id] ?: 0
        if (q > 0) CartLine(p, q) else null
    }
    val subtotal = lines.sumOf { it.product.sellingPrice * it.quantity }
    val discount = discountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val total = (subtotal - discount).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(s.createInvoice, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        }
        item {
            ExposedDropdownMenuBox(expanded = custExpanded, onExpandedChange = { custExpanded = it }) {
                OutlinedTextField(
                    value = selectedCustomer?.name ?: s.walkInCustomer,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(s.selectCustomer) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(custExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = custExpanded, onDismissRequest = { custExpanded = false }) {
                    DropdownMenuItem(text = { Text(s.walkInCustomer) }, onClick = { selectedCustomer = null; custExpanded = false })
                    snapshot.customers.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedCustomer = c; custExpanded = false })
                    }
                }
            }
        }
        item {
            Text(s.addItems, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        }
        items(snapshot.products, key = { it.id }) { p ->
            val q = cart[p.id] ?: 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(p.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    Text("${formatCurrency(p.sellingPrice, currency)} • ${p.quantity} ${s.units}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (q > 0) cart[p.id] = q - 1 }) {
                        Icon(Icons.Outlined.RemoveCircleOutline, "-", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("$q", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    IconButton(onClick = { if (q < p.quantity || p.quantity == 0) cart[p.id] = q + 1 }) {
                        Icon(Icons.Outlined.AddCircleOutline, "+", tint = CrimsonPrimary)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = discountStr, onValueChange = { discountStr = it }, label = { Text(s.discount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text(s.paidAmount) }, placeholder = { Text("$total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf(PaymentMethod.CASH to s.cash, PaymentMethod.CARD to s.card, PaymentMethod.BANK to s.bankTransfer, PaymentMethod.CREDIT to s.credit).forEach { (k, label) ->
                    FilterChip(selected = method == k, onClick = { method = k }, label = { Text(label) })
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s.total, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(formatCurrency(total, currency), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = CrimsonPrimary)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) { Text(s.cancel) }
                Button(
                    onClick = {
                        val paid = if (paidStr.isBlank()) {
                            if (method == PaymentMethod.CREDIT) 0.0 else total
                        } else paidStr.toDoubleOrNull() ?: 0.0
                        onSave(selectedCustomer, lines, discount, paid, method, notes)
                    },
                    enabled = lines.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("invoice_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(s.save) }
            }
        }
    }
}
