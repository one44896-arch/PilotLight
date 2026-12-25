package com.example.data

import java.util.Calendar
import java.util.UUID

object DemoDataSeeder {
    const val DEMO_BUSINESS_ID = "demo_pilotlight_business"

    suspend fun seedDemoData(dao: PilotDao, isArabic: Boolean = true): String {
        val id = DEMO_BUSINESS_ID
        // Clear previous demo data cleanly
        dao.clearSaleItems(id)
        dao.clearInvoices(id)
        dao.clearTransactions(id)
        dao.clearSupplierPrices(id)
        dao.clearSuppliers(id)
        dao.clearCustomers(id)
        dao.clearProducts(id)
        dao.clearChatMessages(id)

        val (hash, salt) = PasswordHasher.hashPassword("demo1234")
        dao.upsertBusiness(
            BusinessProfile(
                id = id,
                name = if (isArabic) "متجر النور للإلكترونيات (تجريبي)" else "Al-Noor Electronics (Demo)",
                ownerName = if (isArabic) "أحمد المنصور" else "Ahmed Al-Mansoor",
                email = "demo@pilotlight.app",
                passwordHash = hash,
                passwordSalt = salt,
                businessType = if (isArabic) "تجارة تجزئة وإلكترونيات" else "Retail & Electronics",
                currency = "SAR",
                startDateMillis = monthsAgo(6),
                isDemoData = true
            )
        )

        // Products
        val p1 = dao.insertProduct(ProductEntity(businessId = id, name = if (isArabic) "سماعة بلوتوث برو" else "Bluetooth Headphones Pro", code = "EL-101", purchasePrice = 110.0, sellingPrice = 195.0, quantity = 18, minStockLevel = 8, supplierName = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co", category = if (isArabic) "صوتيات" else "Audio"))
        val p2 = dao.insertProduct(ProductEntity(businessId = id, name = if (isArabic) "شاحن سريع 65W" else "65W Fast Charger", code = "EL-102", purchasePrice = 42.0, sellingPrice = 85.0, quantity = 4, minStockLevel = 10, supplierName = if (isArabic) "موزع الخليج الذكي" else "Gulf Smart Supply", category = if (isArabic) "إكسسوارات" else "Accessories"))
        val p3 = dao.insertProduct(ProductEntity(businessId = id, name = if (isArabic) "ساعة ذكية سبورت" else "Smart Watch Sport", code = "EL-103", purchasePrice = 180.0, sellingPrice = 320.0, quantity = 9, minStockLevel = 5, supplierName = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co", category = if (isArabic) "أجهزة ذكية" else "Wearables"))
        val p4 = dao.insertProduct(ProductEntity(businessId = id, name = if (isArabic) "كابل USB-C أصلي" else "USB-C Braided Cable", code = "EL-104", purchasePrice = 12.0, sellingPrice = 35.0, quantity = 0, minStockLevel = 15, supplierName = if (isArabic) "دار الإمداد التجاري" else "Commercial Supply Hub", category = if (isArabic) "إكسسوارات" else "Accessories"))
        val p5 = dao.insertProduct(ProductEntity(businessId = id, name = if (isArabic) "حامل هاتف مكتبي" else "Aluminum Phone Stand", code = "EL-105", purchasePrice = 24.0, sellingPrice = 59.0, quantity = 26, minStockLevel = 8, supplierName = if (isArabic) "دار الإمداد التجاري" else "Commercial Supply Hub", category = if (isArabic) "إكسسوارات" else "Accessories"))
        val p6 = dao.insertProduct(ProductEntity(businessId = id, name = if (isArabic) "بطارية متنقلة 20000" else "Power Bank 20000mAh", code = "EL-106", purchasePrice = 78.0, sellingPrice = 149.0, quantity = 6, minStockLevel = 7, supplierName = if (isArabic) "موزع الخليج الذكي" else "Gulf Smart Supply", category = if (isArabic) "طاقة" else "Power"))

        // Customers
        val c1 = dao.insertCustomer(CustomerEntity(businessId = id, name = if (isArabic) "مؤسسة الأفق التجارية" else "Horizon Trading Est.", phone = "0501234567", address = if (isArabic) "الرياض - طريق الملك فهد" else "Riyadh - King Fahd Rd"))
        val c2 = dao.insertCustomer(CustomerEntity(businessId = id, name = if (isArabic) "متجر روائع المستقبل" else "Future Wonders Shop", phone = "0559876543", address = if (isArabic) "جدة - حي التحلية" else "Jeddah - Tahlia St"))
        val c3 = dao.insertCustomer(CustomerEntity(businessId = id, name = if (isArabic) "خالد العتيبي" else "Khalid Al-Otaibi", phone = "0542233445", address = if (isArabic) "الدمام" else "Dammam"))

        // Suppliers
        val s1 = dao.insertSupplier(SupplierEntity(businessId = id, name = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co", phone = "0114455667", address = if (isArabic) "الرياض" else "Riyadh"))
        val s2 = dao.insertSupplier(SupplierEntity(businessId = id, name = if (isArabic) "موزع الخليج الذكي" else "Gulf Smart Supply", phone = "0126677889", address = if (isArabic) "جدة" else "Jeddah"))
        val s3 = dao.insertSupplier(SupplierEntity(businessId = id, name = if (isArabic) "دار الإمداد التجاري" else "Commercial Supply Hub", phone = "0138899001", address = if (isArabic) "الخبر" else "Khobar"))

        // Supplier price comparisons
        val itemCharger = if (isArabic) "شاحن سريع 65W" else "65W Fast Charger"
        val itemHeadphones = if (isArabic) "سماعة بلوتوث برو" else "Bluetooth Headphones Pro"
        val itemPowerBank = if (isArabic) "بطارية متنقلة 20000" else "Power Bank 20000mAh"
        dao.insertSupplierPrices(
            listOf(
                SupplierPriceEntity(businessId = id, supplierId = s1, supplierName = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co", productName = itemCharger, price = 48.0),
                SupplierPriceEntity(businessId = id, supplierId = s2, supplierName = if (isArabic) "موزع الخليج الذكي" else "Gulf Smart Supply", productName = itemCharger, price = 42.0),
                SupplierPriceEntity(businessId = id, supplierId = s3, supplierName = if (isArabic) "دار الإمداد التجاري" else "Commercial Supply Hub", productName = itemCharger, price = 45.0),
                SupplierPriceEntity(businessId = id, supplierId = s1, supplierName = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co", productName = itemHeadphones, price = 110.0),
                SupplierPriceEntity(businessId = id, supplierId = s2, supplierName = if (isArabic) "موزع الخليج الذكي" else "Gulf Smart Supply", productName = itemHeadphones, price = 122.0),
                SupplierPriceEntity(businessId = id, supplierId = s2, supplierName = if (isArabic) "موزع الخليج الذكي" else "Gulf Smart Supply", productName = itemPowerBank, price = 78.0),
                SupplierPriceEntity(businessId = id, supplierId = s3, supplierName = if (isArabic) "دار الإمداد التجاري" else "Commercial Supply Hub", productName = itemPowerBank, price = 72.0)
            )
        )

        // Invoices across last 5 months + last 7 days
        suspend fun addDemoSale(
            num: String,
            custId: Long?,
            custName: String,
            items: List<Triple<Long, String, Int>>,
            unitPrices: List<Double>,
            unitCosts: List<Double>,
            discount: Double,
            paid: Double,
            method: String,
            dateMs: Long
        ) {
            val sub = items.indices.sumOf { unitPrices[it] * items[it].third }
            val cogs = items.indices.sumOf { unitCosts[it] * items[it].third }
            val tot = (sub - discount).coerceAtLeast(0.0)
            val status = when {
                paid >= tot -> InvoiceStatus.PAID
                paid > 0 -> InvoiceStatus.PARTIAL
                else -> InvoiceStatus.UNPAID
            }
            val invId = dao.insertInvoice(
                SaleInvoiceEntity(
                    businessId = id,
                    invoiceNumber = num,
                    customerId = custId,
                    customerName = custName,
                    subtotal = sub,
                    discount = discount,
                    total = tot,
                    paidAmount = paid.coerceAtMost(tot),
                    cogsTotal = cogs,
                    paymentMethod = method,
                    status = status,
                    dateMillis = dateMs
                )
            )
            dao.insertSaleItems(
                items.indices.map { i ->
                    SaleItemEntity(
                        invoiceId = invId,
                        productId = items[i].first,
                        productName = items[i].second,
                        quantity = items[i].third,
                        unitPrice = unitPrices[i],
                        unitCost = unitCosts[i],
                        lineTotal = unitPrices[i] * items[i].third
                    )
                }
            )
        }

        val c1Name = if (isArabic) "مؤسسة الأفق التجارية" else "Horizon Trading Est."
        val c2Name = if (isArabic) "متجر روائع المستقبل" else "Future Wonders Shop"
        val c3Name = if (isArabic) "خالد العتيبي" else "Khalid Al-Otaibi"
        val walkIn = if (isArabic) "عميل نقدي مباشر" else "Walk-in Cash"

        // Historical months
        addDemoSale("INV-1001", c1, c1Name, listOf(Triple(p1, if (isArabic) "سماعة بلوتوث برو" else "Bluetooth Headphones Pro", 10), Triple(p3, if (isArabic) "ساعة ذكية سبورت" else "Smart Watch Sport", 6)), listOf(195.0, 320.0), listOf(110.0, 180.0), 100.0, 3770.0, PaymentMethod.BANK, monthsAgo(3))
        addDemoSale("INV-1002", c2, c2Name, listOf(Triple(p2, if (isArabic) "شاحن سريع 65W" else "65W Fast Charger", 25), Triple(p5, if (isArabic) "حامل هاتف مكتبي" else "Aluminum Phone Stand", 18)), listOf(85.0, 59.0), listOf(42.0, 24.0), 50.0, 3137.0, PaymentMethod.CASH, monthsAgo(2))
        addDemoSale("INV-1003", c1, c1Name, listOf(Triple(p3, if (isArabic) "ساعة ذكية سبورت" else "Smart Watch Sport", 12), Triple(p6, if (isArabic) "بطارية متنقلة 20000" else "Power Bank 20000mAh", 10)), listOf(320.0, 149.0), listOf(180.0, 78.0), 150.0, 5180.0, PaymentMethod.BANK, monthsAgo(1))
        addDemoSale("INV-1004", c2, c2Name, listOf(Triple(p1, if (isArabic) "سماعة بلوتوث برو" else "Bluetooth Headphones Pro", 14)), listOf(195.0), listOf(110.0), 0.0, 1200.0, PaymentMethod.CREDIT, daysAgo(14))
        // Last 7 days
        addDemoSale("INV-1005", null, walkIn, listOf(Triple(p1, if (isArabic) "سماعة بلوتوث برو" else "Bluetooth Headphones Pro", 4), Triple(p5, if (isArabic) "حامل هاتف مكتبي" else "Aluminum Phone Stand", 5)), listOf(195.0, 59.0), listOf(110.0, 24.0), 20.0, 1055.0, PaymentMethod.CASH, daysAgo(5))
        addDemoSale("INV-1006", c3, c3Name, listOf(Triple(p3, if (isArabic) "ساعة ذكية سبورت" else "Smart Watch Sport", 5)), listOf(320.0), listOf(180.0), 0.0, 900.0, PaymentMethod.CREDIT, daysAgo(4))
        addDemoSale("INV-1007", null, walkIn, listOf(Triple(p6, if (isArabic) "بطارية متنقلة 20000" else "Power Bank 20000mAh", 8), Triple(p2, if (isArabic) "شاحن سريع 65W" else "65W Fast Charger", 6)), listOf(149.0, 85.0), listOf(78.0, 42.0), 0.0, 1702.0, PaymentMethod.CARD, daysAgo(2))
        addDemoSale("INV-1008", c1, c1Name, listOf(Triple(p1, if (isArabic) "سماعة بلوتوث برو" else "Bluetooth Headphones Pro", 6), Triple(p4, if (isArabic) "كابل USB-C أصلي" else "USB-C Braided Cable", 15)), listOf(195.0, 35.0), listOf(110.0, 12.0), 45.0, 0.0, PaymentMethod.CREDIT, daysAgo(1))
        addDemoSale("INV-1009", null, walkIn, listOf(Triple(p3, if (isArabic) "ساعة ذكية سبورت" else "Smart Watch Sport", 3), Triple(p5, if (isArabic) "حامل هاتف مكتبي" else "Aluminum Phone Stand", 4)), listOf(320.0, 59.0), listOf(180.0, 24.0), 0.0, 1196.0, PaymentMethod.CARD, daysAgo(0))

        // Expenses, Purchases & Supplier Payments
        dao.insertTransactions(
            listOf(
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 1800.0, dateMillis = monthsAgo(3), category = if (isArabic) "إيجار" else "Rent", description = if (isArabic) "إيجار المتجر الشهري" else "Monthly store rent", paymentMethod = PaymentMethod.BANK),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 2200.0, dateMillis = monthsAgo(2), category = if (isArabic) "رواتب" else "Salaries", description = if (isArabic) "راتب موظف مبيعات" else "Sales staff salary", paymentMethod = PaymentMethod.BANK),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 1800.0, dateMillis = monthsAgo(1), category = if (isArabic) "إيجار" else "Rent", description = if (isArabic) "إيجار المتجر الشهري" else "Monthly store rent", paymentMethod = PaymentMethod.BANK),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 650.0, dateMillis = monthsAgo(1), category = if (isArabic) "تسويق" else "Marketing", description = if (isArabic) "حملة إعلانات سوشيال" else "Social media ads", paymentMethod = PaymentMethod.CARD),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 1800.0, dateMillis = daysAgo(10), category = if (isArabic) "إيجار" else "Rent", description = if (isArabic) "إيجار المتجر الشهري" else "Monthly store rent", paymentMethod = PaymentMethod.BANK),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 2400.0, dateMillis = daysAgo(6), category = if (isArabic) "رواتب" else "Salaries", description = if (isArabic) "رواتب الفريق" else "Team payroll", paymentMethod = PaymentMethod.BANK),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 1250.0, dateMillis = daysAgo(3), category = if (isArabic) "تسويق" else "Marketing", description = if (isArabic) "حملة عروض نهاية الشهر" else "Month-end promo campaign", paymentMethod = PaymentMethod.CARD),
                TransactionEntity(businessId = id, type = TxType.EXPENSE, amount = 420.0, dateMillis = daysAgo(2), category = if (isArabic) "كهرباء وإنترنت" else "Utilities", description = if (isArabic) "فواتير الكهرباء والإنترنت" else "Electricity & internet bills", paymentMethod = PaymentMethod.CASH),
                TransactionEntity(businessId = id, type = TxType.PURCHASE, amount = 3200.0, dateMillis = daysAgo(18), category = if (isArabic) "مشتريات بضاعة" else "Stock Purchase", description = if (isArabic) "توريد دفعة سماعات وساعات" else "Headphones & watches batch", paymentMethod = PaymentMethod.CREDIT, relatedEntityId = s1, relatedEntityName = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co"),
                TransactionEntity(businessId = id, type = TxType.SUPPLIER_PAYMENT, amount = 1500.0, dateMillis = daysAgo(8), category = if (isArabic) "دفعة مورد" else "Supplier Payment", description = if (isArabic) "سداد جزئي لشركة التقنية الحديثة" else "Partial payment to Modern Tech", paymentMethod = PaymentMethod.BANK, relatedEntityId = s1, relatedEntityName = if (isArabic) "شركة التقنية الحديثة" else "Modern Tech Co")
            )
        )
        return id
    }

    fun newBusinessId(): String = "biz_${UUID.randomUUID().toString().take(8)}"

    private fun daysAgo(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -days)
        }.timeInMillis
    }

    private fun monthsAgo(months: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.MONTH, -months)
        }.timeInMillis
    }
}
