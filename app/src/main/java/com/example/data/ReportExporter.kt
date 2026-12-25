package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.formatCurrency
import com.example.core.formatDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class ExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", "application/pdf"),
    CSV("csv", "text/csv")
}

data class ExportColumn(
    val title: String,
    val weight: Float,
    val alignEnd: Boolean = false
)

data class ExportReportDocument(
    val fileBaseName: String,
    val title: String,
    val subtitle: String,
    val businessName: String,
    val currency: String,
    val generatedAtLabel: String,
    val isArabic: Boolean,
    val summaryCards: List<Pair<String, String>>,
    val columns: List<ExportColumn>,
    val rows: List<List<String>>,
    val footerNote: String
)

object ReportExporter {

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"") || clean.contains(";")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun nowStamp(): String = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())

    private fun nowReadable(isArabic: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.US
        return SimpleDateFormat("d MMM yyyy • HH:mm", locale).format(Date())
    }

    private fun num(v: Double): String = String.format(Locale.US, "%.2f", v)

    fun buildProfitAndLossReport(
        business: BusinessProfile?,
        metrics: DashboardMetrics,
        rangeLabel: String,
        rangeRevenue: Double,
        rangeCogs: Double,
        rangeExpenses: Double,
        rangePurchases: Double,
        rangeSupplierPayments: Double,
        rangeCustomerPayments: Double,
        isArabic: Boolean
    ): ExportReportDocument {
        val currency = business?.currency ?: "SAR"
        val gross = rangeRevenue - rangeCogs
        val net = gross - rangeExpenses
        val marginPct = if (rangeRevenue > 0) (net / rangeRevenue) * 100.0 else 0.0

        val rows = listOf(
            listOf(if (isArabic) "إجمالي الإيرادات (شاملة الآجل)" else "Total Revenue (incl. credit)", num(rangeRevenue), currency, if (isArabic) "دخل تشغيلي" else "Revenue"),
            listOf(if (isArabic) "تكلفة البضاعة المباعة (COGS)" else "Cost of Goods Sold (COGS)", num(rangeCogs), currency, if (isArabic) "تكلفة مباشرة" else "Direct Cost"),
            listOf(if (isArabic) "مجمل الربح" else "Gross Profit", num(gross), currency, if (isArabic) "هامش إجمالي" else "Gross Margin"),
            listOf(if (isArabic) "المصروفات التشغيلية" else "Operating Expenses", num(rangeExpenses), currency, if (isArabic) "مصروفات" else "OpEx"),
            listOf(if (isArabic) "صافي الربح" else "Net Profit", num(net), currency, String.format(Locale.US, "%.1f%%", marginPct)),
            listOf(if (isArabic) "المشتريات المسجلة" else "Recorded Purchases", num(rangePurchases), currency, if (isArabic) "مخزون" else "Purchasing"),
            listOf(if (isArabic) "دفعات الموردين" else "Supplier Payments", num(rangeSupplierPayments), currency, if (isArabic) "تدفق خارج" else "Outflow"),
            listOf(if (isArabic) "تحصيلات العملاء" else "Customer Payments", num(rangeCustomerPayments), currency, if (isArabic) "تدفق داخل" else "Inflow"),
            listOf(if (isArabic) "الرصيد النقدي المتاح حالياً" else "Current Available Cash Balance", num(metrics.availableCashBalance), currency, if (isArabic) "سيولة فعلية" else "Cash Position"),
            listOf(if (isArabic) "مستحقات العملاء غير المحصلة" else "Outstanding Customer Receivables", num(metrics.customerReceivables), currency, "${metrics.unpaidInvoicesCount}"),
            listOf(if (isArabic) "مستحقات الموردين" else "Outstanding Supplier Payables", num(metrics.supplierPayables), currency, if (isArabic) "التزامات" else "Liability"),
            listOf(if (isArabic) "قيمة المخزون بالتكلفة" else "Inventory Value (at cost)", num(metrics.totalInventoryValue), currency, if (isArabic) "أصل متداول" else "Asset")
        )

        return ExportReportDocument(
            fileBaseName = "pilotlight_financial_pnl_${nowStamp()}",
            title = if (isArabic) "تقرير الأرباح والخسائر والملخص المالي" else "Financial Profit & Loss Report",
            subtitle = rangeLabel,
            businessName = business?.name ?: "PILOTLIGHT",
            currency = currency,
            generatedAtLabel = nowReadable(isArabic),
            isArabic = isArabic,
            summaryCards = listOf(
                (if (isArabic) "الإيرادات" else "Revenue") to formatCurrency(rangeRevenue, currency),
                (if (isArabic) "المصروفات" else "Expenses") to formatCurrency(rangeExpenses, currency),
                (if (isArabic) "صافي الربح" else "Net Profit") to formatCurrency(net, currency),
                (if (isArabic) "الرصيد النقدي" else "Cash Balance") to formatCurrency(metrics.availableCashBalance, currency)
            ),
            columns = listOf(
                ExportColumn(if (isArabic) "البند المالي" else "Metric", 2.4f),
                ExportColumn(if (isArabic) "المبلغ" else "Amount", 1.1f, alignEnd = true),
                ExportColumn(if (isArabic) "العملة" else "Currency", 0.7f, alignEnd = true),
                ExportColumn(if (isArabic) "ملاحظة" else "Note", 1.1f)
            ),
            rows = rows,
            footerNote = if (isArabic) {
                "ملاحظة: الإيرادات تشمل الفواتير الآجلة، بينما الرصيد النقدي يعكس المبالغ المحصلة والمدفوعة فعلياً."
            } else {
                "Note: Revenue includes credit invoices, while Available Cash reflects collected and paid amounts."
            }
        )
    }

    fun buildFinancialLedgerReport(
        business: BusinessProfile?,
        transactions: List<TransactionEntity>,
        rangeLabel: String,
        isArabic: Boolean
    ): ExportReportDocument {
        val currency = business?.currency ?: "SAR"
        val inflow = transactions.filter { it.type == TxType.INCOME || it.type == TxType.CUSTOMER_PAYMENT }.sumOf { it.amount }
        val outflow = transactions.filter { it.type == TxType.EXPENSE || it.type == TxType.SUPPLIER_PAYMENT || it.type == TxType.PURCHASE }.sumOf { it.amount }

        fun typeLabel(t: String) = when (t) {
            TxType.INCOME -> if (isArabic) "إيراد" else "Income"
            TxType.EXPENSE -> if (isArabic) "مصروف" else "Expense"
            TxType.PURCHASE -> if (isArabic) "مشتريات" else "Purchase"
            TxType.SUPPLIER_PAYMENT -> if (isArabic) "دفعة مورد" else "Supplier Payment"
            TxType.CUSTOMER_PAYMENT -> if (isArabic) "تحصيل عميل" else "Customer Payment"
            else -> t
        }

        val rows = transactions.map { tx ->
            listOf(
                formatDate(tx.dateMillis, isArabic),
                typeLabel(tx.type),
                tx.category,
                tx.description.ifBlank { tx.relatedEntityName.ifBlank { "-" } },
                tx.paymentMethod,
                num(tx.amount)
            )
        }

        return ExportReportDocument(
            fileBaseName = "pilotlight_financial_ledger_${nowStamp()}",
            title = if (isArabic) "سجل الحركات المالية التفصيلي" else "Financial Transactions Ledger",
            subtitle = "$rangeLabel • ${transactions.size}",
            businessName = business?.name ?: "PILOTLIGHT",
            currency = currency,
            generatedAtLabel = nowReadable(isArabic),
            isArabic = isArabic,
            summaryCards = listOf(
                (if (isArabic) "عدد الحركات" else "Entries") to "${transactions.size}",
                (if (isArabic) "إجمالي الداخل" else "Inflows") to formatCurrency(inflow, currency),
                (if (isArabic) "إجمالي الخارج" else "Outflows") to formatCurrency(outflow, currency),
                (if (isArabic) "الصافي" else "Net Flow") to formatCurrency(inflow - outflow, currency)
            ),
            columns = listOf(
                ExportColumn(if (isArabic) "التاريخ" else "Date", 1.1f),
                ExportColumn(if (isArabic) "النوع" else "Type", 1.1f),
                ExportColumn(if (isArabic) "التصنيف" else "Category", 1.0f),
                ExportColumn(if (isArabic) "الوصف" else "Description", 1.8f),
                ExportColumn(if (isArabic) "الدفع" else "Method", 0.7f),
                ExportColumn(if (isArabic) "المبلغ" else "Amount", 1.0f, alignEnd = true)
            ),
            rows = rows,
            footerNote = if (isArabic) "جميع المبالغ بالعملة: $currency" else "All amounts expressed in $currency."
        )
    }

    fun buildInventoryReport(
        business: BusinessProfile?,
        products: List<ProductEntity>,
        metrics: DashboardMetrics,
        isArabic: Boolean
    ): ExportReportDocument {
        val currency = business?.currency ?: "SAR"
        val totalUnits = products.sumOf { it.quantity }
        val alertCount = metrics.lowStockProducts.size + metrics.outOfStockProducts.size

        val rows = products.map { p ->
            val stockValue = p.purchasePrice * p.quantity
            val margin = if (p.sellingPrice > 0) ((p.sellingPrice - p.purchasePrice) / p.sellingPrice) * 100.0 else 0.0
            val status = when {
                p.quantity <= 0 -> if (isArabic) "نفد" else "Out"
                p.quantity <= p.minStockLevel -> if (isArabic) "منخفض" else "Low"
                else -> if (isArabic) "متوفر" else "OK"
            }
            listOf(
                p.code,
                p.name,
                "${p.quantity}",
                num(p.purchasePrice),
                num(p.sellingPrice),
                num(stockValue),
                String.format(Locale.US, "%.0f%%", margin),
                status
            )
        }

        return ExportReportDocument(
            fileBaseName = "pilotlight_inventory_report_${nowStamp()}",
            title = if (isArabic) "تقرير المخزون وتقييم المنتجات" else "Inventory Valuation Report",
            subtitle = if (isArabic) "${products.size} منتج • $totalUnits قطعة" else "${products.size} products • $totalUnits units",
            businessName = business?.name ?: "PILOTLIGHT",
            currency = currency,
            generatedAtLabel = nowReadable(isArabic),
            isArabic = isArabic,
            summaryCards = listOf(
                (if (isArabic) "قيمة المخزون" else "Inventory Value") to formatCurrency(metrics.totalInventoryValue, currency),
                (if (isArabic) "الإيراد المتوقع" else "Expected Rev.") to formatCurrency(metrics.expectedInventoryRevenue, currency),
                (if (isArabic) "الربح المتوقع" else "Expected Profit") to formatCurrency(metrics.expectedInventoryGrossProfit, currency),
                (if (isArabic) "تنبيهات المخزون" else "Stock Alerts") to "$alertCount"
            ),
            columns = listOf(
                ExportColumn(if (isArabic) "الكود" else "Code", 0.8f),
                ExportColumn(if (isArabic) "المنتج" else "Product", 1.8f),
                ExportColumn(if (isArabic) "الكمية" else "Qty", 0.6f, alignEnd = true),
                ExportColumn(if (isArabic) "التكلفة" else "Cost", 0.8f, alignEnd = true),
                ExportColumn(if (isArabic) "البيع" else "Price", 0.8f, alignEnd = true),
                ExportColumn(if (isArabic) "القيمة" else "Value", 0.9f, alignEnd = true),
                ExportColumn(if (isArabic) "الهامش" else "Margin", 0.65f, alignEnd = true),
                ExportColumn(if (isArabic) "الحالة" else "Status", 0.65f)
            ),
            rows = rows,
            footerNote = if (isArabic) {
                "إجمالي المنتجات: ${products.size} | إجمالي الوحدات: $totalUnits | منتجات منخفضة أو نافدة: $alertCount"
            } else {
                "Total SKUs: ${products.size} | Total Units: $totalUnits | Low/Out-of-stock SKUs: $alertCount"
            }
        )
    }

    fun buildSalesReport(
        business: BusinessProfile?,
        invoices: List<SaleInvoiceEntity>,
        rangeLabel: String,
        isArabic: Boolean
    ): ExportReportDocument {
        val currency = business?.currency ?: "SAR"
        val totalSales = invoices.sumOf { it.total }
        val totalPaid = invoices.sumOf { it.paidAmount }
        val remaining = max(0.0, totalSales - totalPaid)

        val rows = invoices.map { inv ->
            val status = when (inv.status) {
                InvoiceStatus.PAID -> if (isArabic) "مدفوعة" else "Paid"
                InvoiceStatus.PARTIAL -> if (isArabic) "جزئية" else "Partial"
                else -> if (isArabic) "غير مدفوعة" else "Unpaid"
            }
            listOf(
                inv.invoiceNumber,
                inv.customerName,
                formatDate(inv.dateMillis, isArabic),
                num(inv.total),
                num(inv.paidAmount),
                num(max(0.0, inv.total - inv.paidAmount)),
                status
            )
        }

        return ExportReportDocument(
            fileBaseName = "pilotlight_sales_report_${nowStamp()}",
            title = if (isArabic) "تقرير المبيعات والفواتير" else "Sales & Invoices Report",
            subtitle = rangeLabel,
            businessName = business?.name ?: "PILOTLIGHT",
            currency = currency,
            generatedAtLabel = nowReadable(isArabic),
            isArabic = isArabic,
            summaryCards = listOf(
                (if (isArabic) "الفواتير" else "Invoices") to "${invoices.size}",
                (if (isArabic) "إجمالي المبيعات" else "Total Sales") to formatCurrency(totalSales, currency),
                (if (isArabic) "المحصل" else "Collected") to formatCurrency(totalPaid, currency),
                (if (isArabic) "المتبقي" else "Remaining") to formatCurrency(remaining, currency)
            ),
            columns = listOf(
                ExportColumn(if (isArabic) "رقم" else "Invoice", 0.9f),
                ExportColumn(if (isArabic) "العميل" else "Customer", 1.7f),
                ExportColumn(if (isArabic) "التاريخ" else "Date", 1.0f),
                ExportColumn(if (isArabic) "الإجمالي" else "Total", 0.85f, alignEnd = true),
                ExportColumn(if (isArabic) "المدفوع" else "Paid", 0.85f, alignEnd = true),
                ExportColumn(if (isArabic) "المتبقي" else "Due", 0.85f, alignEnd = true),
                ExportColumn(if (isArabic) "الحالة" else "Status", 0.8f)
            ),
            rows = rows,
            footerNote = if (isArabic) "جميع القيم بالعملة: $currency" else "All figures in $currency."
        )
    }

    fun buildCustomerDebtReport(
        business: BusinessProfile?,
        invoices: List<SaleInvoiceEntity>,
        isArabic: Boolean
    ): ExportReportDocument {
        val currency = business?.currency ?: "SAR"
        val unpaid = invoices.filter { it.status != InvoiceStatus.PAID }
        val totalDue = unpaid.sumOf { max(0.0, it.total - it.paidAmount) }

        val rows = unpaid.map { inv ->
            listOf(
                inv.invoiceNumber,
                inv.customerName,
                formatDate(inv.dateMillis, isArabic),
                num(inv.total),
                num(inv.paidAmount),
                num(max(0.0, inv.total - inv.paidAmount))
            )
        }

        return ExportReportDocument(
            fileBaseName = "pilotlight_customer_debts_${nowStamp()}",
            title = if (isArabic) "تقرير ديون ومستحقات العملاء" else "Customer Receivables Report",
            subtitle = if (isArabic) "${unpaid.size} فاتورة غير مكتملة" else "${unpaid.size} open invoices",
            businessName = business?.name ?: "PILOTLIGHT",
            currency = currency,
            generatedAtLabel = nowReadable(isArabic),
            isArabic = isArabic,
            summaryCards = listOf(
                (if (isArabic) "فواتير مفتوحة" else "Open Invoices") to "${unpaid.size}",
                (if (isArabic) "إجمالي المستحق" else "Total Due") to formatCurrency(totalDue, currency)
            ),
            columns = listOf(
                ExportColumn(if (isArabic) "رقم" else "Invoice", 0.9f),
                ExportColumn(if (isArabic) "العميل" else "Customer", 1.8f),
                ExportColumn(if (isArabic) "التاريخ" else "Date", 1.0f),
                ExportColumn(if (isArabic) "الإجمالي" else "Total", 0.9f, alignEnd = true),
                ExportColumn(if (isArabic) "المدفوع" else "Paid", 0.9f, alignEnd = true),
                ExportColumn(if (isArabic) "المتبقي" else "Remaining", 0.95f, alignEnd = true)
            ),
            rows = rows,
            footerNote = if (isArabic) "يرجى متابعة الفواتير المتأخرة لتحسين التدفق النقدي." else "Follow up on overdue invoices to protect cash flow."
        )
    }

    fun buildSupplierDebtReport(
        business: BusinessProfile?,
        transactions: List<TransactionEntity>,
        metrics: DashboardMetrics,
        isArabic: Boolean
    ): ExportReportDocument {
        val currency = business?.currency ?: "SAR"
        val supTxs = transactions.filter { it.type == TxType.PURCHASE || it.type == TxType.SUPPLIER_PAYMENT }

        val rows = supTxs.map { tx ->
            listOf(
                formatDate(tx.dateMillis, isArabic),
                tx.relatedEntityName.ifBlank { tx.description },
                if (tx.type == TxType.PURCHASE) (if (isArabic) "مشتريات" else "Purchase") else (if (isArabic) "سداد" else "Payment"),
                tx.paymentMethod,
                num(tx.amount)
            )
        }

        return ExportReportDocument(
            fileBaseName = "pilotlight_supplier_debts_${nowStamp()}",
            title = if (isArabic) "تقرير مستحقات الموردين والمشتريات" else "Supplier Payables Report",
            subtitle = if (isArabic) "${supTxs.size} حركة" else "${supTxs.size} entries",
            businessName = business?.name ?: "PILOTLIGHT",
            currency = currency,
            generatedAtLabel = nowReadable(isArabic),
            isArabic = isArabic,
            summaryCards = listOf(
                (if (isArabic) "إجمالي المشتريات" else "Purchases") to formatCurrency(metrics.totalPurchases, currency),
                (if (isArabic) "المدفوع للموردين" else "Paid") to formatCurrency(metrics.totalSupplierPayments, currency),
                (if (isArabic) "المستحق الحالي" else "Payables") to formatCurrency(metrics.supplierPayables, currency)
            ),
            columns = listOf(
                ExportColumn(if (isArabic) "التاريخ" else "Date", 1.1f),
                ExportColumn(if (isArabic) "المورد" else "Supplier", 1.8f),
                ExportColumn(if (isArabic) "النوع" else "Type", 0.9f),
                ExportColumn(if (isArabic) "الدفع" else "Method", 0.8f),
                ExportColumn(if (isArabic) "المبلغ" else "Amount", 1.0f, alignEnd = true)
            ),
            rows = rows,
            footerNote = if (isArabic) "جميع القيم بالعملة: $currency" else "All figures in $currency."
        )
    }

    fun generateCsvString(doc: ExportReportDocument): String = buildString {
        append("\uFEFF") // UTF-8 BOM for Arabic Excel compatibility
        appendLine("${escapeCsv(doc.title)},${escapeCsv(doc.businessName)},${escapeCsv(doc.subtitle)}")
        appendLine(if (doc.isArabic) "تاريخ الإصدار,${escapeCsv(doc.generatedAtLabel)},العملة,${doc.currency}" else "Generated,${escapeCsv(doc.generatedAtLabel)},Currency,${doc.currency}")
        appendLine()
        if (doc.summaryCards.isNotEmpty()) {
            appendLine(doc.summaryCards.joinToString(",") { escapeCsv(it.first) })
            appendLine(doc.summaryCards.joinToString(",") { escapeCsv(it.second) })
            appendLine()
        }
        appendLine(doc.columns.joinToString(",") { escapeCsv(it.title) })
        doc.rows.forEach { row ->
            appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        if (doc.footerNote.isNotBlank()) {
            appendLine()
            appendLine(escapeCsv(doc.footerNote))
        }
    }

    suspend fun exportToCacheFile(
        context: Context,
        doc: ExportReportDocument,
        format: ExportFormat
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "${doc.fileBaseName}.${format.extension}")
        when (format) {
            ExportFormat.CSV -> file.writeText(generateCsvString(doc), Charsets.UTF_8)
            ExportFormat.PDF -> {
                val pdf = renderBrandedPdf(context, doc)
                FileOutputStream(file).use { pdf.writeTo(it) }
                pdf.close()
            }
        }
        file
    }

    suspend fun writeToUri(
        context: Context,
        uri: Uri,
        doc: ExportReportDocument,
        format: ExportFormat
    ): Unit = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            when (format) {
                ExportFormat.CSV -> out.write(generateCsvString(doc).toByteArray(Charsets.UTF_8))
                ExportFormat.PDF -> {
                    val pdf = renderBrandedPdf(context, doc)
                    pdf.writeTo(out)
                    pdf.close()
                }
            }
        } ?: throw IllegalStateException("Could not open output stream for selected file.")
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun renderBrandedPdf(context: Context, doc: ExportReportDocument): PdfDocument {
        val pdf = PdfDocument()
        // Landscape A4 when many columns (e.g. Inventory 8 cols) for crisp readability
        val useLandscape = doc.columns.size >= 7
        val pageWidth = if (useLandscape) 842 else 595
        val pageHeight = if (useLandscape) 595 else 842
        val marginX = 32f
        val contentWidth = pageWidth - marginX * 2f

        val fontRes = if (doc.isArabic) R.font.cairo else R.font.plus_jakarta_sans
        val baseTypeface = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: Typeface.DEFAULT
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        val navy = Color.rgb(11, 23, 42)
        val crimson = Color.rgb(185, 28, 28)
        val white = Color.WHITE
        val zebra = Color.rgb(245, 247, 250)
        val borderColor = Color.rgb(203, 213, 225)
        val textDark = Color.rgb(15, 23, 42)
        val textMuted = Color.rgb(71, 85, 105)
        val cardBg = Color.rgb(248, 250, 252)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 0.7f
        }

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface; textSize = 11f; color = Color.rgb(252, 165, 165)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface; textSize = 17f; color = white
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface; textSize = 9.5f; color = Color.rgb(226, 232, 240)
        }
        val cardLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface; textSize = 8f; color = textMuted
        }
        val cardValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface; textSize = 11.5f; color = navy
        }
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface; textSize = 8.5f; color = white
        }
        val tdPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface; textSize = 8.2f; color = textDark
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = baseTypeface; textSize = 7.8f; color = textMuted
        }

        val orderedCols = if (doc.isArabic) doc.columns.reversed() else doc.columns
        val totalWeight = orderedCols.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
        val colWidths = orderedCols.map { (it.weight / totalWeight) * contentWidth }

        fun drawTextInBox(canvas: Canvas, text: String, x: Float, y: Float, w: Float, paint: TextPaint, align: Layout.Alignment): Float {
            val widthInt = w.toInt().coerceAtLeast(20)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, widthInt)
                .setAlignment(align)
                .setIncludePad(false)
                .setMaxLines(2)
                .build()
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun drawTableHeader(canvas: Canvas, yStart: Float): Float {
            val headerH = 26f
            fillPaint.color = navy
            canvas.drawRoundRect(RectF(marginX, yStart, pageWidth - marginX, yStart + headerH), 4f, 4f, fillPaint)
            var cx = marginX
            orderedCols.forEachIndexed { idx, col ->
                val cw = colWidths[idx]
                val align = if (doc.isArabic) Layout.Alignment.ALIGN_OPPOSITE else if (col.alignEnd) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                drawTextInBox(canvas, col.title, cx + 6f, yStart + 7f, cw - 12f, thPaint, align)
                cx += cw
            }
            return yStart + headerH
        }

        val maxBodyY = pageHeight - 44f
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        // Draw Executive Navy Header Banner on Page 1
        val bannerH = 82f
        fillPaint.color = navy
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), bannerH, fillPaint)
        fillPaint.color = crimson
        canvas.drawRect(0f, bannerH - 4f, pageWidth.toFloat(), bannerH, fillPaint)

        val headAlign = if (doc.isArabic) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        drawTextInBox(canvas, "PILOTLIGHT  •  ${doc.businessName}", marginX, 14f, contentWidth, brandPaint, headAlign)
        drawTextInBox(canvas, doc.title, marginX, 30f, contentWidth, titlePaint, headAlign)
        drawTextInBox(canvas, "${doc.subtitle}   |   ${doc.generatedAtLabel}", marginX, 57f, contentWidth, subPaint, headAlign)

        var y = bannerH + 16f

        // Summary KPI Cards
        if (doc.summaryCards.isNotEmpty()) {
            val count = doc.summaryCards.size.coerceAtMost(4)
            val gap = 8f
            val cardW = (contentWidth - gap * (count - 1)) / count
            val cardH = 44f
            val orderedCards = if (doc.isArabic) doc.summaryCards.take(count).reversed() else doc.summaryCards.take(count)
            orderedCards.forEachIndexed { idx, (label, value) ->
                val cx = marginX + idx * (cardW + gap)
                fillPaint.color = cardBg
                val rect = RectF(cx, y, cx + cardW, y + cardH)
                canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
                canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
                fillPaint.color = crimson
                canvas.drawRoundRect(RectF(cx, y, cx + 3.5f, y + cardH), 2f, 2f, fillPaint)
                drawTextInBox(canvas, label, cx + 10f, y + 7f, cardW - 16f, cardLabelPaint, headAlign)
                drawTextInBox(canvas, value, cx + 10f, y + 21f, cardW - 16f, cardValuePaint, headAlign)
            }
            y += cardH + 16f
        }

        // Table Header
        y = drawTableHeader(canvas, y)

        fun drawFooter(c: Canvas, pNum: Int) {
            strokePaint.color = borderColor
            c.drawLine(marginX, pageHeight - 30f, pageWidth - marginX, pageHeight - 30f, strokePaint)
            val pLabel = if (doc.isArabic) "صفحة $pNum" else "Page $pNum"
            drawTextInBox(c, doc.footerNote, marginX, pageHeight - 23f, contentWidth - 70f, footerPaint, headAlign)
            drawTextInBox(c, pLabel, pageWidth - marginX - 64f, pageHeight - 23f, 64f, footerPaint, Layout.Alignment.ALIGN_OPPOSITE)
        }

        // Table Rows
        val rowMinH = 22f
        if (doc.rows.isEmpty()) {
            val emptyMsg = if (doc.isArabic) "لا توجد سجلات في هذه الفترة." else "No records found for this period."
            drawTextInBox(canvas, emptyMsg, marginX + 6f, y + 12f, contentWidth - 12f, tdPaint, Layout.Alignment.ALIGN_CENTER)
        } else {
            doc.rows.forEachIndexed { rIdx, rawRow ->
                val orderedRow = if (doc.isArabic) rawRow.reversed() else rawRow
                if (y + rowMinH > maxBodyY) {
                    drawFooter(canvas, pageNum)
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    fillPaint.color = navy
                    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 28f, fillPaint)
                    drawTextInBox(canvas, "PILOTLIGHT  •  ${doc.title}", marginX, 7f, contentWidth, subPaint, headAlign)
                    y = drawTableHeader(canvas, 38f)
                }
                if (rIdx % 2 == 1) {
                    fillPaint.color = zebra
                    canvas.drawRect(marginX, y, pageWidth - marginX, y + rowMinH, fillPaint)
                }
                var cx = marginX
                var rowH = rowMinH
                orderedRow.forEachIndexed { cIdx, cellText ->
                    val cw = colWidths.getOrElse(cIdx) { 60f }
                    val col = orderedCols.getOrNull(cIdx)
                    val align = if (doc.isArabic) Layout.Alignment.ALIGN_OPPOSITE else if (col?.alignEnd == true) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
                    val drawnH = drawTextInBox(canvas, cellText, cx + 6f, y + 6f, cw - 12f, tdPaint, align) + 11f
                    if (drawnH > rowH) rowH = drawnH
                    cx += cw
                }
                canvas.drawLine(marginX, y + rowH, pageWidth - marginX, y + rowH, strokePaint)
                y += rowH
            }
        }

        drawFooter(canvas, pageNum)
        pdf.finishPage(page)
        return pdf
    }
}
