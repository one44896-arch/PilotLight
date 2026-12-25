package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object TxType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
    const val PURCHASE = "PURCHASE"
    const val SUPPLIER_PAYMENT = "SUPPLIER_PAYMENT"
    const val CUSTOMER_PAYMENT = "CUSTOMER_PAYMENT"
}

object PaymentMethod {
    const val CASH = "CASH"
    const val BANK = "BANK"
    const val CARD = "CARD"
    const val CREDIT = "CREDIT"
}

object InvoiceStatus {
    const val PAID = "PAID"
    const val PARTIAL = "PARTIAL"
    const val UNPAID = "UNPAID"
}

@Entity(tableName = "business_profiles")
data class BusinessProfile(
    @PrimaryKey val id: String,
    val name: String,
    val ownerName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val businessType: String,
    val currency: String = "SAR",
    val startDateMillis: Long = System.currentTimeMillis(),
    val isDemoData: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val name: String,
    val code: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val quantity: Int,
    val minStockLevel: Int,
    val supplierName: String,
    val category: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "supplier_prices")
data class SupplierPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val supplierId: Long,
    val supplierName: String,
    val productName: String,
    val price: Double,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_invoices")
data class SaleInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val invoiceNumber: String,
    val customerId: Long? = null,
    val customerName: String,
    val subtotal: Double,
    val discount: Double,
    val total: Double,
    val paidAmount: Double,
    val cogsTotal: Double,
    val paymentMethod: String,
    val status: String,
    val notes: String = "",
    val dateMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_items")
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productId: Long,
    val productName: String,
    val quantity: Int,
    val unitPrice: Double,
    val unitCost: Double,
    val lineTotal: Double
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val type: String,
    val amount: Double,
    val dateMillis: Long = System.currentTimeMillis(),
    val category: String,
    val description: String,
    val paymentMethod: String = PaymentMethod.CASH,
    val relatedEntityId: Long? = null,
    val relatedEntityName: String = "",
    val notes: String = ""
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: String,
    val role: String, // "user" or "model"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)
