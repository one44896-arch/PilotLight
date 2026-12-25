package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale

object PasswordHasher {
    fun hashPassword(password: String, existingSalt: String? = null): Pair<String, String> {
        val salt = existingSalt ?: run {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        }
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt.toByteArray(Charsets.UTF_8))
        val digest = md.digest(password.toByteArray(Charsets.UTF_8))
        val hash = android.util.Base64.encodeToString(digest, android.util.Base64.NO_WRAP)
        return hash to salt
    }
}

data class CartLine(
    val product: ProductEntity,
    val quantity: Int
)

class PilotRepository(private val dao: PilotDao) {

    fun observeBusiness(id: String): Flow<BusinessProfile?> = dao.observeBusiness(id)
    fun observeProducts(businessId: String): Flow<List<ProductEntity>> = dao.observeProducts(businessId)
    fun observeCustomers(businessId: String): Flow<List<CustomerEntity>> = dao.observeCustomers(businessId)
    fun observeSuppliers(businessId: String): Flow<List<SupplierEntity>> = dao.observeSuppliers(businessId)
    fun observeSupplierPrices(businessId: String): Flow<List<SupplierPriceEntity>> = dao.observeSupplierPrices(businessId)
    fun observeInvoices(businessId: String): Flow<List<SaleInvoiceEntity>> = dao.observeInvoices(businessId)
    fun observeAllSaleItems(): Flow<List<SaleItemEntity>> = dao.observeAllSaleItems()
    fun observeTransactions(businessId: String): Flow<List<TransactionEntity>> = dao.observeTransactions(businessId)
    fun observeChatMessages(businessId: String): Flow<List<ChatMessageEntity>> = dao.observeChatMessages(businessId)

    suspend fun registerBusiness(
        ownerName: String,
        email: String,
        password: String,
        businessName: String,
        businessType: String,
        currency: String,
        startDateMillis: Long
    ): Result<BusinessProfile> = withContext(Dispatchers.IO) {
        val existing = dao.getBusinessByEmail(email.trim())
        if (existing != null) {
            return@withContext Result.failure(IllegalArgumentException("Email already registered"))
        }
        val (hash, salt) = PasswordHasher.hashPassword(password)
        val profile = BusinessProfile(
            id = DemoDataSeeder.newBusinessId(),
            name = businessName.trim(),
            ownerName = ownerName.trim(),
            email = email.trim(),
            passwordHash = hash,
            passwordSalt = salt,
            businessType = businessType.trim().ifBlank { "General" },
            currency = currency.ifBlank { "SAR" },
            startDateMillis = startDateMillis,
            isDemoData = false
        )
        dao.upsertBusiness(profile)
        Result.success(profile)
    }

    suspend fun login(email: String, password: String): BusinessProfile? = withContext(Dispatchers.IO) {
        val profile = dao.getBusinessByEmail(email.trim()) ?: return@withContext null
        val (hash, _) = PasswordHasher.hashPassword(password, profile.passwordSalt)
        if (hash == profile.passwordHash) profile else null
    }

    suspend fun loadDemo(isArabic: Boolean): String = withContext(Dispatchers.IO) {
        DemoDataSeeder.seedDemoData(dao, isArabic)
    }

    suspend fun updateBusinessProfile(profile: BusinessProfile) = dao.upsertBusiness(profile)

    // Products
    suspend fun saveProduct(product: ProductEntity) = dao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteProduct(product: ProductEntity) = dao.deleteProduct(product)

    // Customers & Suppliers
    suspend fun saveCustomer(customer: CustomerEntity) = dao.insertCustomer(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = dao.deleteCustomer(customer)
    suspend fun saveSupplier(supplier: SupplierEntity) = dao.insertSupplier(supplier)
    suspend fun deleteSupplier(supplier: SupplierEntity) = dao.deleteSupplier(supplier)
    suspend fun saveSupplierPrice(price: SupplierPriceEntity) = dao.insertSupplierPrice(price)
    suspend fun deleteSupplierPrice(price: SupplierPriceEntity) = dao.deleteSupplierPrice(price)

    // Transactions
    suspend fun recordTransaction(tx: TransactionEntity) = withContext(Dispatchers.IO) {
        dao.insertTransaction(tx)
        // If linked to a specific invoice as customer payment, also update invoice paidAmount
        if (tx.type == TxType.CUSTOMER_PAYMENT && tx.relatedEntityId != null) {
            val inv = dao.getInvoiceById(tx.relatedEntityId)
            if (inv != null) {
                val newPaid = (inv.paidAmount + tx.amount).coerceAtMost(inv.total)
                val newStatus = when {
                    newPaid >= inv.total -> InvoiceStatus.PAID
                    newPaid > 0 -> InvoiceStatus.PARTIAL
                    else -> InvoiceStatus.UNPAID
                }
                dao.updateInvoice(inv.copy(paidAmount = newPaid, status = newStatus))
            }
        }
    }

    suspend fun deleteTransaction(tx: TransactionEntity) = dao.deleteTransaction(tx)

    // Atomic Sale Creation
    suspend fun createSaleInvoice(
        businessId: String,
        customer: CustomerEntity?,
        walkInName: String,
        lines: List<CartLine>,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String
    ): SaleInvoiceEntity = withContext(Dispatchers.IO) {
        val subtotal = lines.sumOf { it.product.sellingPrice * it.quantity }
        val cogs = lines.sumOf { it.product.purchasePrice * it.quantity }
        val total = (subtotal - discount).coerceAtLeast(0.0)
        val clampedPaid = paidAmount.coerceIn(0.0, total)
        val status = when {
            clampedPaid >= total -> InvoiceStatus.PAID
            clampedPaid > 0 -> InvoiceStatus.PARTIAL
            else -> InvoiceStatus.UNPAID
        }
        val existingCount = dao.getInvoicesSnapshot(businessId).size
        val invNumber = "INV-${1001 + existingCount}"

        val invoice = SaleInvoiceEntity(
            businessId = businessId,
            invoiceNumber = invNumber,
            customerId = customer?.id,
            customerName = customer?.name ?: walkInName,
            subtotal = subtotal,
            discount = discount,
            total = total,
            paidAmount = clampedPaid,
            cogsTotal = cogs,
            paymentMethod = paymentMethod,
            status = status,
            notes = notes,
            dateMillis = System.currentTimeMillis()
        )
        val invId = dao.insertInvoice(invoice)
        val items = lines.map { line ->
            SaleItemEntity(
                invoiceId = invId,
                productId = line.product.id,
                productName = line.product.name,
                quantity = line.quantity,
                unitPrice = line.product.sellingPrice,
                unitCost = line.product.purchasePrice,
                lineTotal = line.product.sellingPrice * line.quantity
            )
        }
        dao.insertSaleItems(items)
        // Deduct inventory stock automatically
        lines.forEach { line ->
            dao.decrementStock(line.product.id, line.quantity)
        }
        invoice.copy(id = invId)
    }

    suspend fun recordInvoicePayment(invoice: SaleInvoiceEntity, amount: Double, method: String) = withContext(Dispatchers.IO) {
        val remaining = (invoice.total - invoice.paidAmount).coerceAtLeast(0.0)
        val pay = amount.coerceIn(0.0, remaining)
        if (pay <= 0.0) return@withContext
        val newPaid = invoice.paidAmount + pay
        val status = if (newPaid >= invoice.total - 0.01) InvoiceStatus.PAID else InvoiceStatus.PARTIAL
        dao.updateInvoice(invoice.copy(paidAmount = newPaid, status = status))
        dao.insertTransaction(
            TransactionEntity(
                businessId = invoice.businessId,
                type = TxType.CUSTOMER_PAYMENT,
                amount = pay,
                category = "Invoice Payment",
                description = "${invoice.invoiceNumber} - ${invoice.customerName}",
                paymentMethod = method,
                relatedEntityId = invoice.id,
                relatedEntityName = invoice.customerName
            )
        )
    }

    suspend fun addChatMessage(businessId: String, role: String, content: String) {
        dao.insertChatMessage(ChatMessageEntity(businessId = businessId, role = role, content = content))
    }

    suspend fun clearChat(businessId: String) = dao.clearChatMessages(businessId)

    suspend fun resetBusinessData(businessId: String) = withContext(Dispatchers.IO) {
        dao.clearSaleItems(businessId)
        dao.clearInvoices(businessId)
        dao.clearTransactions(businessId)
        dao.clearSupplierPrices(businessId)
        dao.clearSuppliers(businessId)
        dao.clearCustomers(businessId)
        dao.clearProducts(businessId)
        dao.clearChatMessages(businessId)
        dao.getBusiness(businessId)?.let {
            dao.upsertBusiness(it.copy(isDemoData = false))
        }
    }

    suspend fun exportJsonBackup(context: Context, businessId: String): File = withContext(Dispatchers.IO) {
        val root = JSONObject()
        val biz = dao.getBusiness(businessId)
        root.put("businessName", biz?.name ?: "")
        root.put("currency", biz?.currency ?: "SAR")
        root.put("exportedAt", System.currentTimeMillis())

        val prodArr = JSONArray()
        dao.getProductsSnapshot(businessId).forEach { p ->
            prodArr.put(JSONObject().apply {
                put("name", p.name); put("code", p.code)
                put("purchasePrice", p.purchasePrice); put("sellingPrice", p.sellingPrice)
                put("quantity", p.quantity); put("minStockLevel", p.minStockLevel)
                put("supplierName", p.supplierName); put("category", p.category)
            })
        }
        root.put("products", prodArr)

        val txArr = JSONArray()
        dao.getTransactionsSnapshot(businessId).forEach { t ->
            txArr.put(JSONObject().apply {
                put("type", t.type); put("amount", t.amount); put("dateMillis", t.dateMillis)
                put("category", t.category); put("description", t.description)
                put("paymentMethod", t.paymentMethod); put("notes", t.notes)
            })
        }
        root.put("transactions", txArr)

        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "pilotlight_backup.json")
        file.writeText(root.toString(2))
        file
    }

    suspend fun restoreLatestJsonBackup(context: Context, businessId: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, "backups/pilotlight_backup.json")
        if (!file.exists()) return@withContext false
        val root = JSONObject(file.readText())
        val prodArr = root.optJSONArray("products") ?: JSONArray()
        for (i in 0 until prodArr.length()) {
            val o = prodArr.getJSONObject(i)
            dao.insertProduct(
                ProductEntity(
                    businessId = businessId,
                    name = o.getString("name"),
                    code = o.optString("code"),
                    purchasePrice = o.optDouble("purchasePrice", 0.0),
                    sellingPrice = o.optDouble("sellingPrice", 0.0),
                    quantity = o.optInt("quantity", 0),
                    minStockLevel = o.optInt("minStockLevel", 5),
                    supplierName = o.optString("supplierName"),
                    category = o.optString("category")
                )
            )
        }
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.getJSONObject(i)
            dao.insertTransaction(
                TransactionEntity(
                    businessId = businessId,
                    type = o.getString("type"),
                    amount = o.optDouble("amount", 0.0),
                    dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                    category = o.optString("category"),
                    description = o.optString("description"),
                    paymentMethod = o.optString("paymentMethod", PaymentMethod.CASH),
                    notes = o.optString("notes")
                )
            )
        }
        true
    }

    suspend fun exportCsvReport(context: Context, fileName: String, header: String, rows: List<String>): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.csv")
        val content = buildString {
            append("\uFEFF") // UTF-8 BOM for Arabic Excel compatibility
            appendLine(header)
            rows.forEach { appendLine(it) }
        }
        file.writeText(content)
        file
    }

    suspend fun exportPdfReport(
        context: Context,
        fileName: String,
        title: String,
        lines: List<String>
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.pdf")
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        val titlePaint = Paint().apply {
            textSize = 20f
            isFakeBoldText = true
            color = android.graphics.Color.rgb(11, 23, 42)
        }
        val bodyPaint = Paint().apply {
            textSize = 12f
            color = android.graphics.Color.rgb(30, 41, 59)
        }
        var y = 60f
        canvas.drawText("PILOTLIGHT — $title", 40f, y, titlePaint)
        y += 32f
        lines.forEach { line ->
            if (y > pageHeight - 50) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 50f
            }
            canvas.drawText(line.take(90), 40f, y, bodyPaint)
            y += 22f
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }
}
