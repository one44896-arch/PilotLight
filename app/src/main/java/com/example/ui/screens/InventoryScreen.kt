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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.data.ExportReportDocument
import com.example.data.ProductEntity
import com.example.data.ReportExporter
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.PilotCard
import com.example.ui.components.PilotHeroGradientBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite
import java.util.Locale

@Composable
fun InventoryScreen(
    snapshot: BusinessUiSnapshot,
    initialShowAdd: Boolean = false,
    onConsumeInitialAdd: () -> Unit = {},
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onToast: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val m = snapshot.metrics
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    var query by remember { mutableStateOf("") }
    var stockFilter by remember { mutableStateOf("ALL") } // ALL, LOW, OUT
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showDialog by remember { mutableStateOf(initialShowAdd) }
    var exportDoc by remember { mutableStateOf<ExportReportDocument?>(null) }

    val filtered = remember(snapshot.products, query, stockFilter) {
        snapshot.products.filter { p ->
            val matchQ = query.isBlank() || p.name.contains(query, true) || p.code.contains(query, true) || p.category.contains(query, true)
            val matchS = when (stockFilter) {
                "LOW" -> p.quantity in 1..p.minStockLevel
                "OUT" -> p.quantity <= 0
                else -> true
            }
            matchQ && matchS
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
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
                            Text(s.inventoryValue, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.72f))
                            Text(
                                formatCurrency(m.totalInventoryValue, currency, hidden),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureWhite
                            )
                        }
                        IconButton(
                            onClick = {
                                exportDoc = ReportExporter.buildInventoryReport(
                                    business = snapshot.business,
                                    products = snapshot.products,
                                    metrics = m,
                                    isArabic = s.isArabic
                                )
                            },
                            modifier = Modifier.testTag("inventory_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = s.exportPdf,
                                tint = PureWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.expectedRevenue, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.65f))
                            Text(formatCurrency(m.expectedInventoryRevenue, currency, hidden), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.expectedProfit, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.65f))
                            Text(formatCurrency(m.expectedInventoryGrossProfit, currency, hidden), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = androidx.compose.ui.graphics.Color(0xFF6EE7B7))
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchProducts) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = stockFilter == "ALL", onClick = { stockFilter = "ALL" }, label = { Text("${s.all} (${snapshot.products.size})") })
                    FilterChip(selected = stockFilter == "LOW", onClick = { stockFilter = "LOW" }, label = { Text("${s.lowStock} (${m.lowStockProducts.size})") })
                    FilterChip(selected = stockFilter == "OUT", onClick = { stockFilter = "OUT" }, label = { Text("${s.outOfStock} (${m.outOfStockProducts.size})") })
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        title = s.noProducts,
                        icon = Icons.Outlined.Inventory2,
                        actionLabel = s.addProduct,
                        onAction = { editingProduct = null; showDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { product ->
                    val marginPct = if (product.sellingPrice > 0) ((product.sellingPrice - product.purchasePrice) / product.sellingPrice) * 100.0 else 0.0
                    val (statusLabel, fg, bg) = when {
                        product.quantity <= 0 -> Triple(s.outOfStock, colors.loss, colors.lossBg)
                        product.quantity <= product.minStockLevel -> Triple(s.lowStock, colors.warning, colors.warningBg)
                        else -> Triple(s.inStock, colors.profit, colors.profitBg)
                    }
                    PilotCard(contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${product.code} • ${product.category} • ${product.supplierName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(statusLabel, fg, bg)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${s.purchasePrice}: ${formatCurrency(product.purchasePrice, currency, hidden)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${s.sellingPrice}: ${formatCurrency(product.sellingPrice, currency, hidden)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${product.quantity} ${s.units}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                                Text("${s.margin}: ${String.format(Locale.US, "%.0f%%", marginPct)}", style = MaterialTheme.typography.labelSmall, color = colors.profit)
                            }
                            Row {
                                IconButton(onClick = { editingProduct = product; showDialog = true }) {
                                    Icon(Icons.Outlined.Edit, s.editProduct, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDeleteProduct(product) }) {
                                    Icon(Icons.Outlined.DeleteOutline, s.deleteProduct, tint = colors.loss, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingProduct = null; showDialog = true },
            containerColor = CrimsonPrimary,
            contentColor = PureWhite,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 18.dp).testTag("inventory_add_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = s.addProduct)
        }
    }

    if (showDialog) {
        ProductEditorDialog(
            existing = editingProduct,
            onDismiss = { showDialog = false; editingProduct = null; onConsumeInitialAdd() },
            onSave = {
                onSaveProduct(it)
                showDialog = false
                editingProduct = null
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
private fun ProductEditorDialog(
    existing: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val s = LocalAppStrings.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var buyPrice by remember { mutableStateOf(existing?.purchasePrice?.toString() ?: "") }
    var sellPrice by remember { mutableStateOf(existing?.sellingPrice?.toString() ?: "") }
    var qty by remember { mutableStateOf(existing?.quantity?.toString() ?: "") }
    var minStock by remember { mutableStateOf(existing?.minStockLevel?.toString() ?: "5") }
    var supplier by remember { mutableStateOf(existing?.supplierName ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) s.addProduct else s.editProduct) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text(s.productName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("product_name_input"))
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text(s.productCode) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(s.category) }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = buyPrice, onValueChange = { buyPrice = it }, label = { Text(s.purchasePrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sellPrice, onValueChange = { sellPrice = it }, label = { Text(s.sellingPrice) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text(s.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minStock, onValueChange = { minStock = it }, label = { Text(s.minStock) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(value = supplier, onValueChange = { supplier = it }, label = { Text(s.supplierName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                err?.let { item { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bp = buyPrice.toDoubleOrNull() ?: -1.0
                    val sp = sellPrice.toDoubleOrNull() ?: -1.0
                    val q = qty.toIntOrNull() ?: -1
                    if (name.isBlank() || bp < 0 || sp < 0 || q < 0) {
                        err = s.fillRequiredFields
                    } else {
                        onSave(
                            ProductEntity(
                                id = existing?.id ?: 0,
                                businessId = existing?.businessId ?: "",
                                name = name.trim(),
                                code = code.trim().ifBlank { "PRD-${System.currentTimeMillis() % 1000}" },
                                purchasePrice = bp,
                                sellingPrice = sp,
                                quantity = q,
                                minStockLevel = minStock.toIntOrNull() ?: 5,
                                supplierName = supplier.trim(),
                                category = category.trim().ifBlank { if (s.isArabic) "عام" else "General" }
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.testTag("product_save_button")
            ) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
