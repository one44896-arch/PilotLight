package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.data.AlertSeverity
import com.example.data.SmartAlert
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ExpensesDonutChart
import com.example.ui.components.HealthGaugeCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PilotBarChart
import com.example.ui.components.PilotCard
import com.example.ui.components.PilotHeroGradientBox
import com.example.ui.components.PilotLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite

@Composable
fun DashboardScreen(
    snapshot: BusinessUiSnapshot,
    onToggleHideAmounts: (Boolean) -> Unit,
    onQuickNewSale: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddProduct: () -> Unit,
    onOpenPilotAi: () -> Unit,
    onOpenReports: () -> Unit,
    onExitDemo: () -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val m = snapshot.metrics
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (snapshot.business?.isDemoData == true) {
            item { DemoModeBanner(onExitDemo = onExitDemo) }
        }

        // Executive Navy Hero Card (Cash Balance clearly separated from Net Profit & Revenue)
        item {
            PilotHeroGradientBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snapshot.business?.name ?: s.appName,
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = s.cashBalance,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.65f)
                        )
                    }
                    IconButton(
                        onClick = { onToggleHideAmounts(!hidden) },
                        modifier = Modifier.testTag("toggle_privacy_button")
                    ) {
                        Icon(
                            imageVector = if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = s.hideAmounts,
                            tint = PureWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatCurrency(m.availableCashBalance, currency, hidden),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroSubMetric(
                        label = s.netProfit,
                        value = formatCurrency(m.netProfit, currency, hidden),
                        positive = m.netProfit >= 0,
                        modifier = Modifier.weight(1f)
                    )
                    HeroSubMetric(
                        label = s.customerReceivables,
                        value = formatCurrency(m.customerReceivables, currency, hidden),
                        positive = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = s.clearDistinctionNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite.copy(alpha = 0.68f)
                )
            }
        }

        // Quick Actions strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(s.newSale, Icons.Outlined.AddShoppingCart, CrimsonPrimary, PureWhite, onQuickNewSale, "quick_new_sale")
                QuickActionPill(s.addExpense, Icons.Outlined.RemoveCircleOutline, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, onQuickAddExpense, "quick_add_expense")
                QuickActionPill(s.addProduct, Icons.Outlined.Inventory2, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, onQuickAddProduct, "quick_add_product")
                QuickActionPill(s.askAi, Icons.Outlined.AutoAwesome, NavyPrimary, PureWhite, onOpenPilotAi, "quick_ask_ai")
            }
        }

        // 2-column KPI grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = s.totalRevenue,
                        value = formatCurrency(m.totalRevenue, currency, hidden),
                        subtitle = "${m.salesCount} ${s.salesCount}",
                        icon = Icons.Outlined.TrendingUp,
                        accentColor = colors.profit,
                        accentBg = colors.profitBg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = s.totalExpenses,
                        value = formatCurrency(m.operatingExpenses, currency, hidden),
                        subtitle = s.operatingCosts,
                        icon = Icons.Outlined.TrendingDown,
                        accentColor = colors.loss,
                        accentBg = colors.lossBg,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = s.inventoryValue,
                        value = formatCurrency(m.totalInventoryValue, currency, hidden),
                        subtitle = "${s.lowStock}: ${m.lowStockProducts.size + m.outOfStockProducts.size}",
                        icon = Icons.Outlined.Inventory2,
                        accentColor = colors.info,
                        accentBg = colors.infoBg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = s.grossProfit,
                        value = formatCurrency(m.grossProfit, currency, hidden),
                        subtitle = "${s.margin}: ${String.format(java.util.Locale.US, "%.1f%%", m.profitMarginPct)}",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accentColor = colors.warning,
                        accentBg = colors.warningBg,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Financial Health Indicator
        item {
            HealthGaugeCard(score = m.healthScore, marginPct = m.profitMarginPct)
        }

        // Smart Financial Alerts
        item {
            SectionHeader(title = "${s.smartAlerts} (${m.alerts.size})")
            Spacer(modifier = Modifier.height(6.dp))
            if (m.alerts.isEmpty()) {
                PilotCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.profitBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = colors.profit, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(s.noAlertsTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(s.noAlertsSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    m.alerts.forEach { alert ->
                        AlertRowCard(alert = alert, isArabic = s.isArabic)
                    }
                }
            }
        }

        // Charts Section
        item {
            PilotBarChart(
                title = s.dailySalesChart,
                points = m.dailySales7Days,
                primaryColor = if (colors.isDark) Color(0xFF60A5FA) else NavyPrimary,
                secondaryColor = null,
                primaryLegend = null
            )
        }

        item {
            PilotBarChart(
                title = s.monthlyRevenueChart,
                points = m.monthlyRevVsExp,
                primaryColor = if (colors.isDark) Color(0xFF93C5FD) else NavyPrimary,
                secondaryColor = if (colors.isDark) CrimsonBright else CrimsonPrimary,
                primaryLegend = s.revenueLabel,
                secondaryLegend = s.expenseLabel
            )
        }

        item {
            ExpensesDonutChart(
                title = s.expensesBreakdown,
                slices = m.expensesBreakdown,
                currency = currency,
                hidden = hidden
            )
        }

        item {
            PilotLineChart(
                title = s.profitTrend,
                points = m.monthlyProfitTrend,
                lineColor = if (m.netProfit >= 0) colors.profit else colors.loss
            )
        }
    }
}

@Composable
private fun HeroSubMetric(
    label: String,
    value: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.14f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.72f), maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (positive) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (bg == MaterialTheme.colorScheme.surface) BorderStroke(1.dp, PilotThemeExtras.colors.cardBorder) else null,
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
}

@Composable
private fun AlertRowCard(alert: SmartAlert, isArabic: Boolean) {
    val colors = PilotThemeExtras.colors
    val (fg, bg, icon) = when (alert.severity) {
        AlertSeverity.CRITICAL -> Triple(colors.loss, colors.lossBg, Icons.Outlined.WarningAmber)
        AlertSeverity.WARNING -> Triple(colors.warning, colors.warningBg, Icons.Outlined.Schedule)
        AlertSeverity.OPPORTUNITY -> Triple(colors.profit, colors.profitBg, Icons.Outlined.Lightbulb)
    }
    PilotCard(
        borderColor = fg.copy(alpha = 0.3f),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) alert.titleAr else alert.titleEn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isArabic) alert.messageAr else alert.messageEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            StatusBadge(text = alert.metricBadge, fg = fg, bg = bg)
        }
    }
}
