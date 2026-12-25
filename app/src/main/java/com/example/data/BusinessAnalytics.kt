package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class AlertSeverity { CRITICAL, WARNING, OPPORTUNITY }

data class SmartAlert(
    val id: String,
    val severity: AlertSeverity,
    val titleAr: String,
    val titleEn: String,
    val messageAr: String,
    val messageEn: String,
    val metricBadge: String
)

data class ChartPoint(
    val label: String,
    val value: Double,
    val secondaryValue: Double = 0.0
)

data class CategorySlice(
    val category: String,
    val amount: Double,
    val percentage: Float
)

data class SupplierBestPrice(
    val productName: String,
    val offers: List<SupplierPriceEntity>,
    val lowestPrice: Double,
    val highestPrice: Double,
    val bestSupplier: String,
    val savingsPerUnit: Double
)

data class DashboardMetrics(
    val totalRevenue: Double = 0.0,
    val cogsTotal: Double = 0.0,
    val grossProfit: Double = 0.0,
    val operatingExpenses: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val totalSupplierPayments: Double = 0.0,
    val totalCustomerPayments: Double = 0.0,
    val netProfit: Double = 0.0,
    val availableCashBalance: Double = 0.0,
    val customerReceivables: Double = 0.0,
    val supplierPayables: Double = 0.0,
    val totalInventoryValue: Double = 0.0,
    val expectedInventoryRevenue: Double = 0.0,
    val expectedInventoryGrossProfit: Double = 0.0,
    val salesCount: Int = 0,
    val unpaidInvoicesCount: Int = 0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val outOfStockProducts: List<ProductEntity> = emptyList(),
    val profitMarginPct: Double = 0.0,
    val healthScore: Int = 0,
    val dailySales7Days: List<ChartPoint> = emptyList(),
    val monthlyRevVsExp: List<ChartPoint> = emptyList(),
    val monthlyProfitTrend: List<ChartPoint> = emptyList(),
    val expensesBreakdown: List<CategorySlice> = emptyList(),
    val alerts: List<SmartAlert> = emptyList(),
    val topProductsByProfit: List<Pair<String, Double>> = emptyList(),
    val bestSupplierDeals: List<SupplierBestPrice> = emptyList()
)

object BusinessAnalytics {

    fun compute(
        products: List<ProductEntity>,
        invoices: List<SaleInvoiceEntity>,
        saleItems: List<SaleItemEntity>,
        transactions: List<TransactionEntity>,
        supplierPrices: List<SupplierPriceEntity>,
        isArabic: Boolean,
        currency: String
    ): DashboardMetrics {
        val invoiceIds = invoices.map { it.id }.toSet()
        val relevantItems = saleItems.filter { it.invoiceId in invoiceIds }

        val salesRevenue = invoices.sumOf { it.total }
        val otherIncome = transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val totalRevenue = salesRevenue + otherIncome

        val cogsTotal = invoices.sumOf { it.cogsTotal }
        val grossProfit = totalRevenue - cogsTotal

        val operatingExpenses = transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val totalPurchases = transactions.filter { it.type == TxType.PURCHASE }.sumOf { it.amount }
        val totalSupplierPayments = transactions.filter { it.type == TxType.SUPPLIER_PAYMENT }.sumOf { it.amount }
        val totalCustomerPayments = transactions.filter { it.type == TxType.CUSTOMER_PAYMENT }.sumOf { it.amount }

        val netProfit = grossProfit - operatingExpenses

        // Cash flow strictly distinguishes collected/paid money from accrual revenue & unpaid invoices
        val invoiceCashCollected = invoices.sumOf { it.paidAmount }
        val cashPurchases = transactions.filter {
            it.type == TxType.PURCHASE && it.paymentMethod != PaymentMethod.CREDIT
        }.sumOf { it.amount }

        // Customer payments logged separately might already update invoice.paidAmount in our atomic flow;
        // we avoid double counting by using invoice.paidAmount as source of truth for invoice collections,
        // and only adding standalone CUSTOMER_PAYMENT transactions that have no related invoice id.
        val standaloneCustomerPayments = transactions.filter {
            it.type == TxType.CUSTOMER_PAYMENT && it.relatedEntityId == null
        }.sumOf { it.amount }

        val availableCashBalance =
            invoiceCashCollected + otherIncome + standaloneCustomerPayments -
                operatingExpenses - cashPurchases - totalSupplierPayments

        val customerReceivables = invoices.sumOf { max(0.0, it.total - it.paidAmount) }
        val creditPurchases = transactions.filter {
            it.type == TxType.PURCHASE && it.paymentMethod == PaymentMethod.CREDIT
        }.sumOf { it.amount }
        val supplierPayables = max(0.0, creditPurchases - totalSupplierPayments)

        val totalInventoryValue = products.sumOf { it.purchasePrice * it.quantity }
        val expectedInventoryRevenue = products.sumOf { it.sellingPrice * it.quantity }
        val expectedInventoryGrossProfit = expectedInventoryRevenue - totalInventoryValue

        val outOfStock = products.filter { it.quantity <= 0 }
        val lowStock = products.filter { it.quantity in 1..it.minStockLevel }
        val unpaidInvoicesCount = invoices.count { it.status != InvoiceStatus.PAID }

        val profitMarginPct = if (totalRevenue > 0.0) (netProfit / totalRevenue) * 100.0 else 0.0

        // Health score 0-100 combining profitability, liquidity, receivables risk & stock health
        val healthScore = computeHealthScore(
            totalRevenue = totalRevenue,
            netProfit = netProfit,
            profitMarginPct = profitMarginPct,
            cashBalance = availableCashBalance,
            receivables = customerReceivables,
            operatingExpenses = operatingExpenses,
            outOfStockCount = outOfStock.size,
            lowStockCount = lowStock.size
        )

        // Daily Sales (last 7 days)
        val dayFmt = SimpleDateFormat(if (isArabic) "EEE" else "EEE", if (isArabic) Locale("ar") else Locale.US)
        val dailySales = (6 downTo 0).map { offset ->
            val calStart = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = calStart.timeInMillis
            val endMs = startMs + 86_400_000L
            val sum = invoices.filter { it.dateMillis in startMs until endMs }.sumOf { it.total }
            ChartPoint(label = dayFmt.format(Date(startMs)), value = sum)
        }

        // Monthly Revenue vs Expenses & Profit Trend (last 6 months)
        val monthFmt = SimpleDateFormat("MMM", if (isArabic) Locale("ar") else Locale.US)
        val monthlyRevExp = mutableListOf<ChartPoint>()
        val monthlyProfit = mutableListOf<ChartPoint>()
        for (offset in 5 downTo 0) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -offset)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = cal.timeInMillis
            val calEnd = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            val endMs = calEnd.timeInMillis

            val mInvoices = invoices.filter { it.dateMillis in startMs until endMs }
            val mRev = mInvoices.sumOf { it.total } +
                transactions.filter { it.type == TxType.INCOME && it.dateMillis in startMs until endMs }.sumOf { it.amount }
            val mCogs = mInvoices.sumOf { it.cogsTotal }
            val mExp = transactions.filter { it.type == TxType.EXPENSE && it.dateMillis in startMs until endMs }.sumOf { it.amount }
            val label = monthFmt.format(Date(startMs))
            monthlyRevExp.add(ChartPoint(label = label, value = mRev, secondaryValue = mExp))
            monthlyProfit.add(ChartPoint(label = label, value = (mRev - mCogs - mExp)))
        }

        // Expenses breakdown
        val expByCat = transactions.filter { it.type == TxType.EXPENSE }
            .groupBy { it.category.ifBlank { if (isArabic) "أخرى" else "Other" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }
        val expSlices = if (operatingExpenses > 0.0) {
            expByCat.take(6).map { (cat, amt) ->
                CategorySlice(cat, amt, ((amt / operatingExpenses) * 100.0).toFloat())
            }
        } else emptyList()

        // Top products by actual gross profit from sale items
        val topProducts = relevantItems
            .groupBy { it.productName }
            .mapValues { (_, items) -> items.sumOf { (it.unitPrice - it.unitCost) * it.quantity } }
            .entries.sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        // Supplier Price Comparison
        val bestDeals = supplierPrices
            .groupBy { it.productName.trim().lowercase() }
            .mapNotNull { (_, offers) ->
                if (offers.size < 2) return@mapNotNull null
                val sorted = offers.sortedBy { it.price }
                val low = sorted.first()
                val high = sorted.last()
                SupplierBestPrice(
                    productName = low.productName,
                    offers = sorted,
                    lowestPrice = low.price,
                    highestPrice = high.price,
                    bestSupplier = low.supplierName,
                    savingsPerUnit = high.price - low.price
                )
            }
            .sortedByDescending { it.savingsPerUnit }

        // Generate smart real-data alerts
        val alerts = buildSmartAlerts(
            monthlyRevExp = monthlyRevExp,
            lowStock = lowStock,
            outOfStock = outOfStock,
            unpaidInvoicesCount = unpaidInvoicesCount,
            customerReceivables = customerReceivables,
            availableCashBalance = availableCashBalance,
            operatingExpenses = operatingExpenses,
            products = products,
            currency = currency
        )

        return DashboardMetrics(
            totalRevenue = totalRevenue,
            cogsTotal = cogsTotal,
            grossProfit = grossProfit,
            operatingExpenses = operatingExpenses,
            totalPurchases = totalPurchases,
            totalSupplierPayments = totalSupplierPayments,
            totalCustomerPayments = totalCustomerPayments,
            netProfit = netProfit,
            availableCashBalance = availableCashBalance,
            customerReceivables = customerReceivables,
            supplierPayables = supplierPayables,
            totalInventoryValue = totalInventoryValue,
            expectedInventoryRevenue = expectedInventoryRevenue,
            expectedInventoryGrossProfit = expectedInventoryGrossProfit,
            salesCount = invoices.size,
            unpaidInvoicesCount = unpaidInvoicesCount,
            lowStockProducts = lowStock,
            outOfStockProducts = outOfStock,
            profitMarginPct = profitMarginPct,
            healthScore = healthScore,
            dailySales7Days = dailySales,
            monthlyRevVsExp = monthlyRevExp,
            monthlyProfitTrend = monthlyProfit,
            expensesBreakdown = expSlices,
            alerts = alerts,
            topProductsByProfit = topProducts,
            bestSupplierDeals = bestDeals
        )
    }

    private fun computeHealthScore(
        totalRevenue: Double,
        netProfit: Double,
        profitMarginPct: Double,
        cashBalance: Double,
        receivables: Double,
        operatingExpenses: Double,
        outOfStockCount: Int,
        lowStockCount: Int
    ): Int {
        if (totalRevenue == 0.0 && operatingExpenses == 0.0) return 50
        var score = 55
        if (netProfit > 0) score += 15 else score -= 20
        if (profitMarginPct >= 25) score += 12 else if (profitMarginPct >= 10) score += 6 else if (profitMarginPct < 0) score -= 10
        if (cashBalance >= operatingExpenses * 0.5) score += 10 else if (cashBalance < 0) score -= 20
        if (totalRevenue > 0 && receivables / totalRevenue > 0.35) score -= 10
        score -= (outOfStockCount * 4).coerceAtMost(16)
        score -= (lowStockCount * 2).coerceAtMost(10)
        return score.coerceIn(5, 100)
    }

    private fun buildSmartAlerts(
        monthlyRevExp: List<ChartPoint>,
        lowStock: List<ProductEntity>,
        outOfStock: List<ProductEntity>,
        unpaidInvoicesCount: Int,
        customerReceivables: Double,
        availableCashBalance: Double,
        operatingExpenses: Double,
        products: List<ProductEntity>,
        currency: String
    ): List<SmartAlert> {
        val list = mutableListOf<SmartAlert>()

        // 1. Out of stock alert
        if (outOfStock.isNotEmpty()) {
            val names = outOfStock.take(2).joinToString("، ") { it.name }
            list.add(
                SmartAlert(
                    id = "out_of_stock",
                    severity = AlertSeverity.CRITICAL,
                    titleAr = "منتجات نفد مخزونها",
                    titleEn = "Out-of-stock products",
                    messageAr = "هناك ${outOfStock.size} منتجات نفدت تماماً ($names) وقد تفوتك مبيعات.",
                    messageEn = "${outOfStock.size} product(s) are completely out of stock ($names).",
                    metricBadge = "${outOfStock.size}"
                )
            )
        }

        // 2. Expense spike vs previous month
        if (monthlyRevExp.size >= 2) {
            val currentExp = monthlyRevExp.last().secondaryValue
            val prevExp = monthlyRevExp[monthlyRevExp.lastIndex - 1].secondaryValue
            if (prevExp > 0 && currentExp > prevExp * 1.15) {
                val pct = (((currentExp - prevExp) / prevExp) * 100.0).roundToInt()
                list.add(
                    SmartAlert(
                        id = "expense_spike",
                        severity = AlertSeverity.WARNING,
                        titleAr = "ارتفاع المصروفات التشغيلية",
                        titleEn = "Operating expenses increased",
                        messageAr = "ارتفعت المصروفات هذا الشهر بنسبة $pct% مقارنة بالشهر الماضي.",
                        messageEn = "Expenses rose by $pct% compared to last month.",
                        metricBadge = "+$pct%"
                    )
                )
            }
        }

        // 3. Cash flow coverage warning
        if (operatingExpenses > 0 && availableCashBalance < operatingExpenses * 0.6) {
            list.add(
                SmartAlert(
                    id = "cash_warning",
                    severity = AlertSeverity.CRITICAL,
                    titleAr = "تنبيه السيولة النقدية",
                    titleEn = "Cash flow alert",
                    messageAr = "الرصيد النقدي المتاح (${availableCashBalance.roundToInt()} $currency) قد لا يكفي لتغطية المصروفات القادمة.",
                    messageEn = "Available cash (${availableCashBalance.roundToInt()} $currency) may not cover upcoming expenses.",
                    metricBadge = if (availableCashBalance < 0) "!" else "Low"
                )
            )
        }

        // 4. Unpaid invoices warning
        if (unpaidInvoicesCount > 0 && customerReceivables > 0) {
            list.add(
                SmartAlert(
                    id = "unpaid_invoices",
                    severity = AlertSeverity.WARNING,
                    titleAr = "فواتير عملاء غير محصّلة",
                    titleEn = "Unpaid customer invoices",
                    messageAr = "لديك $unpaidInvoicesCount فواتير متبقية بقيمة إجمالية ${customerReceivables.roundToInt()} $currency.",
                    messageEn = "You have $unpaidInvoicesCount unpaid/partial invoice(s) totaling ${customerReceivables.roundToInt()} $currency.",
                    metricBadge = "$unpaidInvoicesCount"
                )
            )
        }

        // 5. Low stock warning
        if (lowStock.isNotEmpty()) {
            val top = lowStock.first()
            list.add(
                SmartAlert(
                    id = "low_stock",
                    severity = AlertSeverity.WARNING,
                    titleAr = "منتج قارب على النفاد",
                    titleEn = "Low stock warning",
                    messageAr = "${top.name} متبقٍ منه ${top.quantity} فقط (الحد الأدنى ${top.minStockLevel}).",
                    messageEn = "${top.name} has only ${top.quantity} left (min: ${top.minStockLevel}).",
                    metricBadge = "${top.quantity}"
                )
            )
        }

        // 6. High margin opportunity
        val highMargin = products.filter { it.purchasePrice > 0 && it.sellingPrice > it.purchasePrice }
            .maxByOrNull { (it.sellingPrice - it.purchasePrice) / it.sellingPrice }
        if (highMargin != null) {
            val marginPct = (((highMargin.sellingPrice - highMargin.purchasePrice) / highMargin.sellingPrice) * 100).roundToInt()
            if (marginPct >= 30) {
                list.add(
                    SmartAlert(
                        id = "high_margin_opp",
                        severity = AlertSeverity.OPPORTUNITY,
                        titleAr = "فرصة ربحية عالية",
                        titleEn = "High-margin opportunity",
                        messageAr = "منتج \"${highMargin.name}\" يحقق هامش ربح $marginPct% — أعلى من باقي الأصناف.",
                        messageEn = "\"${highMargin.name}\" delivers a $marginPct% gross margin — consider featuring it.",
                        metricBadge = "$marginPct%"
                    )
                )
            }
        }

        return list
    }

    fun buildAiBusinessContext(
        business: BusinessProfile?,
        metrics: DashboardMetrics,
        products: List<ProductEntity>,
        invoices: List<SaleInvoiceEntity>,
        transactions: List<TransactionEntity>,
        suppliers: List<SupplierEntity>
    ): String {
        val currency = business?.currency ?: "SAR"
        val sb = StringBuilder()
        sb.appendLine("=== REAL BUSINESS SNAPSHOT (GROUND TRUTH — DO NOT INVENT NUMBERS) ===")
        sb.appendLine("Business Name: ${business?.name ?: "Not configured"}")
        sb.appendLine("Business Type: ${business?.businessType ?: "General"}")
        sb.appendLine("Currency: $currency")
        sb.appendLine("Demo Data Mode: ${business?.isDemoData == true}")
        sb.appendLine()
        sb.appendLine("--- KEY FINANCIALS ---")
        sb.appendLine("Total Revenue (incl. credit invoices): %.2f %s".format(Locale.US, metrics.totalRevenue, currency))
        sb.appendLine("Cost of Goods Sold (COGS): %.2f %s".format(Locale.US, metrics.cogsTotal, currency))
        sb.appendLine("Gross Profit: %.2f %s".format(Locale.US, metrics.grossProfit, currency))
        sb.appendLine("Operating Expenses: %.2f %s".format(Locale.US, metrics.operatingExpenses, currency))
        sb.appendLine("Net Profit: %.2f %s (Margin: %.1f%%)".format(Locale.US, metrics.netProfit, currency, metrics.profitMarginPct))
        sb.appendLine("Available Cash Balance (collected - paid): %.2f %s".format(Locale.US, metrics.availableCashBalance, currency))
        sb.appendLine("Outstanding Customer Receivables (unpaid invoices): %.2f %s across %d invoices".format(Locale.US, metrics.customerReceivables, currency, metrics.unpaidInvoicesCount))
        sb.appendLine("Outstanding Supplier Payables: %.2f %s".format(Locale.US, metrics.supplierPayables, currency))
        sb.appendLine("Total Inventory Value (cost): %.2f %s".format(Locale.US, metrics.totalInventoryValue, currency))
        sb.appendLine("Expected Inventory Revenue: %.2f %s".format(Locale.US, metrics.expectedInventoryRevenue, currency))
        sb.appendLine("Sales Invoice Count: ${metrics.salesCount}")
        sb.appendLine("Financial Health Score: ${metrics.healthScore}/100")
        sb.appendLine()
        sb.appendLine("--- EXPENSE BREAKDOWN ---")
        if (metrics.expensesBreakdown.isEmpty()) sb.appendLine("No recorded expenses yet.")
        metrics.expensesBreakdown.forEach {
            sb.appendLine("- ${it.category}: %.2f %s (%.1f%%)".format(Locale.US, it.amount, currency, it.percentage))
        }
        sb.appendLine()
        sb.appendLine("--- INVENTORY (${products.size} items) ---")
        products.take(25).forEach { p ->
            val margin = if (p.sellingPrice > 0) ((p.sellingPrice - p.purchasePrice) / p.sellingPrice) * 100 else 0.0
            sb.appendLine("- ${p.name} [${p.code}]: qty=${p.quantity}, min=${p.minStockLevel}, cost=${p.purchasePrice}, sell=${p.sellingPrice}, margin=%.1f%%, supplier=${p.supplierName}".format(Locale.US, margin))
        }
        if (products.isEmpty()) sb.appendLine("No inventory products recorded yet.")
        sb.appendLine()
        sb.appendLine("--- TOP PROFITABLE PRODUCTS (from sales) ---")
        metrics.topProductsByProfit.forEach { (name, prof) ->
            sb.appendLine("- $name: %.2f %s gross profit".format(Locale.US, prof, currency))
        }
        sb.appendLine()
        sb.appendLine("--- MONTHLY TREND (Revenue / Expenses / Profit) ---")
        metrics.monthlyRevVsExp.zip(metrics.monthlyProfitTrend).forEach { (re, pr) ->
            sb.appendLine("- ${re.label}: rev=%.0f, exp=%.0f, profit=%.0f".format(Locale.US, re.value, re.secondaryValue, pr.value))
        }
        sb.appendLine()
        sb.appendLine("--- UNPAID / PARTIAL INVOICES ---")
        invoices.filter { it.status != InvoiceStatus.PAID }.take(15).forEach {
            sb.appendLine("- ${it.invoiceNumber} (${it.customerName}): total=${it.total}, paid=${it.paidAmount}, remaining=%.2f, status=${it.status}".format(Locale.US, it.total - it.paidAmount))
        }
        sb.appendLine()
        sb.appendLine("--- SUPPLIER PRICE COMPARISONS ---")
        metrics.bestSupplierDeals.take(10).forEach { deal ->
            sb.appendLine("- ${deal.productName}: best=${deal.bestSupplier} @ ${deal.lowestPrice} vs highest @ ${deal.highestPrice} (save ${deal.savingsPerUnit}/unit)")
        }
        sb.appendLine("Suppliers registered: ${suppliers.size}")
        sb.appendLine("Total transactions recorded: ${transactions.size}")
        return sb.toString()
    }
}
