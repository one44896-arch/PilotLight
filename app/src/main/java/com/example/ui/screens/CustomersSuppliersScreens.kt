package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.data.CustomerEntity
import com.example.data.SupplierEntity
import com.example.data.SupplierPriceEntity
import com.example.data.TxType
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PilotCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite
import kotlin.math.max

@Composable
fun CustomersScreen(
    snapshot: BusinessUiSnapshot,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts
    var showAdd by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (snapshot.customers.isEmpty()) {
            EmptyStateView(s.noCustomers, icon = Icons.Outlined.People, actionLabel = s.addCustomer, onAction = { showAdd = true })
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(snapshot.customers, key = { it.id }) { cust ->
                    val custInvoices = snapshot.invoices.filter { it.customerId == cust.id }
                    val totalBought = custInvoices.sumOf { it.total }
                    val owed = custInvoices.sumOf { max(0.0, it.total - it.paidAmount) }

                    PilotCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.infoBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cust.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.info)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cust.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                if (cust.phone.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Phone, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(cust.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    "${s.purchaseHistory}: ${custInvoices.size} (${formatCurrency(totalBought, currency, hidden)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (owed > 0.01) {
                                    StatusBadge(formatCurrency(owed, currency, hidden), colors.loss, colors.lossBg)
                                } else {
                                    StatusBadge(s.paid, colors.profit, colors.profitBg)
                                }
                                IconButton(onClick = { onDeleteCustomer(cust) }) {
                                    Icon(Icons.Outlined.DeleteOutline, s.delete, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = CrimsonPrimary,
            contentColor = PureWhite,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 18.dp).testTag("customers_add_fab")
        ) {
            Icon(Icons.Outlined.Add, s.addCustomer)
        }
    }

    if (showAdd) {
        ContactDialog(
            title = s.addCustomer,
            onDismiss = { showAdd = false },
            onSave = { n, p, a ->
                onSaveCustomer(CustomerEntity(businessId = "", name = n, phone = p, address = a))
                showAdd = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    snapshot: BusinessUiSnapshot,
    onSaveSupplier: (SupplierEntity) -> Unit,
    onDeleteSupplier: (SupplierEntity) -> Unit,
    onSavePrice: (SupplierPriceEntity) -> Unit,
    onDeletePrice: (SupplierPriceEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    var tab by remember { mutableIntStateOf(0) }
    var showAddSupplier by remember { mutableStateOf(false) }
    var showAddPrice by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(s.suppliersTitle) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(s.priceComparison) })
            }

            if (tab == 0) {
                if (snapshot.suppliers.isEmpty()) {
                    EmptyStateView(s.noSuppliers, icon = Icons.Outlined.LocalShipping, actionLabel = s.addSupplier, onAction = { showAddSupplier = true })
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(snapshot.suppliers, key = { it.id }) { sup ->
                            val purchases = snapshot.transactions.filter { it.type == TxType.PURCHASE && (it.relatedEntityId == sup.id || it.relatedEntityName == sup.name) }.sumOf { it.amount }
                            val paid = snapshot.transactions.filter { it.type == TxType.SUPPLIER_PAYMENT && (it.relatedEntityId == sup.id || it.relatedEntityName == sup.name) }.sumOf { it.amount }
                            val balance = max(0.0, purchases - paid)

                            PilotCard(contentPadding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.warningBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.LocalShipping, null, tint = colors.warning, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sup.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                        if (sup.phone.isNotBlank()) Text(sup.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${s.purchase}: ${formatCurrency(purchases, currency, hidden)} | ${s.paid}: ${formatCurrency(paid, currency, hidden)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        if (balance > 0.01) {
                                            StatusBadge(formatCurrency(balance, currency, hidden), colors.loss, colors.lossBg)
                                        }
                                        IconButton(onClick = { onDeleteSupplier(sup) }) {
                                            Icon(Icons.Outlined.DeleteOutline, s.delete, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val grouped = remember(snapshot.supplierPrices) {
                    snapshot.supplierPrices.groupBy { it.productName.trim() }
                }
                if (grouped.isEmpty()) {
                    EmptyStateView(s.priceComparison, icon = Icons.Outlined.CompareArrows, actionLabel = s.addSupplierPrice, onAction = { showAddPrice = true })
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(grouped.entries.toList(), key = { it.key }) { (productName, offers) ->
                            val sorted = offers.sortedBy { it.price }
                            val minPrice = sorted.first().price
                            val maxPrice = sorted.last().price
                            PilotCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(productName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    if (sorted.size > 1 && maxPrice > minPrice) {
                                        StatusBadge(
                                            if (s.isArabic) "وفر ${formatCurrency(maxPrice - minPrice, currency, hidden)}"
                                            else "Save ${formatCurrency(maxPrice - minPrice, currency, hidden)}",
                                            colors.profit,
                                            colors.profitBg
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                sorted.forEachIndexed { idx, offer ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (idx == 0) {
                                                Icon(Icons.Outlined.Star, s.bestPrice, tint = colors.profit, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(offer.supplierName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(formatCurrency(offer.price, currency, hidden), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = if (idx == 0) colors.profit else MaterialTheme.colorScheme.onSurface)
                                            IconButton(onClick = { onDeletePrice(offer) }) {
                                                Icon(Icons.Outlined.DeleteOutline, s.delete, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { if (tab == 0) showAddSupplier = true else showAddPrice = true },
            containerColor = CrimsonPrimary,
            contentColor = PureWhite,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 18.dp)
        ) {
            Icon(Icons.Outlined.Add, if (tab == 0) s.addSupplier else s.addSupplierPrice)
        }
    }

    if (showAddSupplier) {
        ContactDialog(
            title = s.addSupplier,
            onDismiss = { showAddSupplier = false },
            onSave = { n, p, a ->
                onSaveSupplier(SupplierEntity(businessId = "", name = n, phone = p, address = a))
                showAddSupplier = false
            }
        )
    }

    if (showAddPrice) {
        var prodName by remember { mutableStateOf("") }
        var supName by remember { mutableStateOf(snapshot.suppliers.firstOrNull()?.name ?: "") }
        var supId by remember { mutableStateOf(snapshot.suppliers.firstOrNull()?.id ?: 0L) }
        var priceText by remember { mutableStateOf("") }
        var supExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddPrice = false },
            title = { Text(s.addSupplierPrice) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text(s.productName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(expanded = supExpanded, onExpandedChange = { supExpanded = it }) {
                        OutlinedTextField(
                            value = supName,
                            onValueChange = { supName = it },
                            label = { Text(s.supplierName) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(supExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = supExpanded, onDismissRequest = { supExpanded = false }) {
                            snapshot.suppliers.forEach { sup ->
                                DropdownMenuItem(text = { Text(sup.name) }, onClick = { supName = sup.name; supId = sup.id; supExpanded = false })
                            }
                        }
                    }
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text(s.purchasePrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = priceText.toDoubleOrNull() ?: 0.0
                    if (prodName.isNotBlank() && supName.isNotBlank() && p > 0) {
                        onSavePrice(SupplierPriceEntity(businessId = "", supplierId = supId, supplierName = supName.trim(), productName = prodName.trim(), price = p))
                        showAddPrice = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showAddPrice = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun ContactDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (s.isArabic) "الاسم" else "Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(s.phone) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(s.address) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim(), phone.trim(), address.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
            ) { Text(s.save) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
