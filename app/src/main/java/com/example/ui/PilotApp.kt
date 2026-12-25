package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ArabicStrings
import com.example.core.EnglishStrings
import com.example.core.LocalAppStrings
import com.example.ui.screens.AuthFlowScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PilotAiScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SalesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartDecisionsScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotLightTheme
import com.example.ui.theme.PureWhite

enum class AppRoute {
    DASHBOARD,
    SALES,
    INVENTORY,
    FINANCE,
    PILOT_AI,
    CUSTOMERS,
    SUPPLIERS,
    REPORTS,
    DECISIONS,
    SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PilotLightApp(viewModel: PilotViewModel) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val decisionState by viewModel.decisionState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    val isArabic = snapshot.prefs.isArabic
    val strings = if (isArabic) ArabicStrings else EnglishStrings
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        PilotLightTheme(darkTheme = snapshot.prefs.isDarkMode, isArabic = isArabic) {
            if (!snapshot.prefs.isLoggedIn || snapshot.prefs.activeBusinessId.isBlank()) {
                AuthFlowScreen(
                    isArabic = isArabic,
                    onToggleLanguage = { viewModel.setArabic(it) },
                    onLogin = { e, p, onErr -> viewModel.login(e, p, onErr) },
                    onRegister = { owner, email, pw, bizName, bizType, curr, onErr ->
                        viewModel.registerBusiness(owner, email, pw, bizName, bizType, curr, System.currentTimeMillis(), onErr)
                    },
                    onExploreDemo = { viewModel.exploreDemo() }
                )
            } else {
                var currentRoute by remember { mutableStateOf(AppRoute.DASHBOARD) }
                var showMoreSheet by remember { mutableStateOf(false) }
                var triggerNewSale by remember { mutableStateOf(false) }
                var triggerNewExpense by remember { mutableStateOf(false) }
                var triggerNewProduct by remember { mutableStateOf(false) }

                val isSecondary = currentRoute !in setOf(AppRoute.DASHBOARD, AppRoute.SALES, AppRoute.INVENTORY, AppRoute.FINANCE)
                if (currentRoute != AppRoute.DASHBOARD) {
                    BackHandler { currentRoute = AppRoute.DASHBOARD }
                }

                val topTitle = when (currentRoute) {
                    AppRoute.DASHBOARD -> strings.appName
                    AppRoute.SALES -> strings.salesTitle
                    AppRoute.INVENTORY -> strings.inventoryTitle
                    AppRoute.FINANCE -> strings.financeTitle
                    AppRoute.PILOT_AI -> strings.pilotAiTitle
                    AppRoute.CUSTOMERS -> strings.customersTitle
                    AppRoute.SUPPLIERS -> strings.suppliersTitle
                    AppRoute.REPORTS -> strings.reportsTitle
                    AppRoute.DECISIONS -> strings.decisionsTitle
                    AppRoute.SETTINGS -> strings.settingsTitle
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            navigationIcon = {
                                if (isSecondary) {
                                    IconButton(onClick = { currentRoute = AppRoute.DASHBOARD }) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, strings.back)
                                    }
                                }
                            },
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isSecondary && currentRoute == AppRoute.DASHBOARD) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(CrimsonBright)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = topTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            },
                            actions = {
                                if (currentRoute != AppRoute.PILOT_AI) {
                                    Surface(
                                        onClick = { currentRoute = AppRoute.PILOT_AI },
                                        shape = RoundedCornerShape(50),
                                        color = CrimsonPrimary,
                                        modifier = Modifier.padding(end = 10.dp).height(48.dp).testTag("topbar_pilot_ai_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.AutoAwesome, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("AI", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                                        }
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == AppRoute.DASHBOARD,
                                onClick = { currentRoute = AppRoute.DASHBOARD },
                                icon = { Icon(if (currentRoute == AppRoute.DASHBOARD) Icons.Filled.Dashboard else Icons.Outlined.Dashboard, strings.navDashboard) },
                                label = { Text(strings.navDashboard, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer, selectedIconColor = CrimsonPrimary, selectedTextColor = CrimsonPrimary)
                            )
                            NavigationBarItem(
                                selected = currentRoute == AppRoute.SALES,
                                onClick = { currentRoute = AppRoute.SALES },
                                icon = { Icon(if (currentRoute == AppRoute.SALES) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong, strings.navSales) },
                                label = { Text(strings.navSales, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer, selectedIconColor = CrimsonPrimary, selectedTextColor = CrimsonPrimary)
                            )
                            NavigationBarItem(
                                selected = currentRoute == AppRoute.INVENTORY,
                                onClick = { currentRoute = AppRoute.INVENTORY },
                                icon = { Icon(if (currentRoute == AppRoute.INVENTORY) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2, strings.navInventory) },
                                label = { Text(strings.navInventory, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer, selectedIconColor = CrimsonPrimary, selectedTextColor = CrimsonPrimary)
                            )
                            NavigationBarItem(
                                selected = currentRoute == AppRoute.FINANCE,
                                onClick = { currentRoute = AppRoute.FINANCE },
                                icon = { Icon(if (currentRoute == AppRoute.FINANCE) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet, strings.navFinance) },
                                label = { Text(strings.navFinance, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer, selectedIconColor = CrimsonPrimary, selectedTextColor = CrimsonPrimary)
                            )
                            NavigationBarItem(
                                selected = isSecondary,
                                onClick = { showMoreSheet = true },
                                icon = { Icon(if (isSecondary) Icons.Filled.Menu else Icons.Outlined.Menu, strings.navMore) },
                                label = { Text(strings.navMore, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer, selectedIconColor = CrimsonPrimary, selectedTextColor = CrimsonPrimary),
                                modifier = Modifier.testTag("nav_more_button")
                            )
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        when (currentRoute) {
                            AppRoute.DASHBOARD -> DashboardScreen(
                                snapshot = snapshot,
                                onToggleHideAmounts = { viewModel.setHideAmounts(it) },
                                onQuickNewSale = { triggerNewSale = true; currentRoute = AppRoute.SALES },
                                onQuickAddExpense = { triggerNewExpense = true; currentRoute = AppRoute.FINANCE },
                                onQuickAddProduct = { triggerNewProduct = true; currentRoute = AppRoute.INVENTORY },
                                onOpenPilotAi = { currentRoute = AppRoute.PILOT_AI },
                                onOpenReports = { currentRoute = AppRoute.REPORTS },
                                onExitDemo = { viewModel.logout() }
                            )
                            AppRoute.SALES -> SalesScreen(
                                snapshot = snapshot,
                                initialShowCreate = triggerNewSale,
                                onConsumeInitialCreate = { triggerNewSale = false },
                                onCreateSale = { cust, lines, disc, paid, method, notes ->
                                    viewModel.createSaleInvoice(cust, strings.walkInCustomer, lines, disc, paid, method, notes)
                                },
                                onRecordPayment = { inv, amt, m -> viewModel.recordInvoicePayment(inv, amt, m) }
                            )
                            AppRoute.INVENTORY -> InventoryScreen(
                                snapshot = snapshot,
                                initialShowAdd = triggerNewProduct,
                                onConsumeInitialAdd = { triggerNewProduct = false },
                                onSaveProduct = { viewModel.saveProduct(it) },
                                onDeleteProduct = { viewModel.deleteProduct(it) },
                                onToast = { viewModel.showToast(it) }
                            )
                            AppRoute.FINANCE -> FinanceScreen(
                                snapshot = snapshot,
                                initialShowAddExpense = triggerNewExpense,
                                onConsumeInitialAdd = { triggerNewExpense = false },
                                onAddTransaction = { viewModel.recordTransaction(it) },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                onToast = { viewModel.showToast(it) }
                            )
                            AppRoute.PILOT_AI -> PilotAiScreen(
                                snapshot = snapshot,
                                chatState = aiChatState,
                                onAsk = { viewModel.askPilotAi(it) },
                                onClearChat = { viewModel.clearChat() }
                            )
                            AppRoute.CUSTOMERS -> CustomersScreen(
                                snapshot = snapshot,
                                onSaveCustomer = { viewModel.saveCustomer(it) },
                                onDeleteCustomer = { viewModel.deleteCustomer(it) }
                            )
                            AppRoute.SUPPLIERS -> SuppliersScreen(
                                snapshot = snapshot,
                                onSaveSupplier = { viewModel.saveSupplier(it) },
                                onDeleteSupplier = { viewModel.deleteSupplier(it) },
                                onSavePrice = { viewModel.saveSupplierPrice(it) },
                                onDeletePrice = { viewModel.deleteSupplierPrice(it) }
                            )
                            AppRoute.REPORTS -> ReportsScreen(
                                snapshot = snapshot,
                                repo = viewModel.repo,
                                onToast = { viewModel.showToast(it) }
                            )
                            AppRoute.DECISIONS -> SmartDecisionsScreen(
                                snapshot = snapshot,
                                decisionState = decisionState,
                                onAnalyze = { viewModel.analyzeDecision(it) }
                            )
                            AppRoute.SETTINGS -> SettingsScreen(
                                snapshot = snapshot,
                                onToggleArabic = { viewModel.setArabic(it) },
                                onToggleDarkMode = { viewModel.setDarkMode(it) },
                                onTogglePrivacy = { viewModel.setHideAmounts(it) },
                                onSaveBusiness = { viewModel.updateBusiness(it) },
                                onExportBackup = { viewModel.exportBackup(context) },
                                onRestoreBackup = { viewModel.restoreBackup(context) },
                                onLoadDemo = { viewModel.exploreDemo() },
                                onResetData = { viewModel.resetAllData() },
                                onLogout = { viewModel.logout() }
                            )
                        }
                    }
                }

                if (showMoreSheet) {
                    ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings.navMore, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(bottom = 4.dp))
                            MoreMenuItem(strings.navPilotAi, strings.pilotAiSubtitle, Icons.Outlined.AutoAwesome) {
                                currentRoute = AppRoute.PILOT_AI; showMoreSheet = false
                            }
                            MoreMenuItem(strings.navDecisions, strings.decisionsSubtitle, Icons.Outlined.Psychology) {
                                currentRoute = AppRoute.DECISIONS; showMoreSheet = false
                            }
                            MoreMenuItem(strings.navReports, "${strings.exportPdf} / ${strings.exportCsv}", Icons.Outlined.Assessment) {
                                currentRoute = AppRoute.REPORTS; showMoreSheet = false
                            }
                            MoreMenuItem(strings.navCustomers, "${snapshot.customers.size}", Icons.Outlined.People) {
                                currentRoute = AppRoute.CUSTOMERS; showMoreSheet = false
                            }
                            MoreMenuItem(strings.navSuppliers, "${snapshot.suppliers.size} • ${strings.priceComparison}", Icons.Outlined.LocalShipping) {
                                currentRoute = AppRoute.SUPPLIERS; showMoreSheet = false
                            }
                            MoreMenuItem(strings.navSettings, "${strings.language} / ${strings.darkMode}", Icons.Outlined.Settings) {
                                currentRoute = AppRoute.SETTINGS; showMoreSheet = false
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(CrimsonPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = CrimsonPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
