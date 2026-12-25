package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PilotDao {
    // Business Profile
    @Query("SELECT * FROM business_profiles WHERE id = :id LIMIT 1")
    fun observeBusiness(id: String): Flow<BusinessProfile?>

    @Query("SELECT * FROM business_profiles WHERE id = :id LIMIT 1")
    suspend fun getBusiness(id: String): BusinessProfile?

    @Query("SELECT * FROM business_profiles WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getBusinessByEmail(email: String): BusinessProfile?

    @Query("SELECT * FROM business_profiles ORDER BY createdAt DESC")
    fun observeAllBusinesses(): Flow<List<BusinessProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusiness(profile: BusinessProfile)

    @Query("DELETE FROM business_profiles WHERE id = :id")
    suspend fun deleteBusiness(id: String)

    // Products
    @Query("SELECT * FROM products WHERE businessId = :businessId ORDER BY updatedAt DESC")
    fun observeProducts(businessId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE businessId = :businessId")
    suspend fun getProductsSnapshot(businessId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET quantity = MAX(0, quantity - :delta), updatedAt = :now WHERE id = :productId")
    suspend fun decrementStock(productId: Long, delta: Int, now: Long = System.currentTimeMillis())

    // Customers
    @Query("SELECT * FROM customers WHERE businessId = :businessId ORDER BY name ASC")
    fun observeCustomers(businessId: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE businessId = :businessId")
    suspend fun getCustomersSnapshot(businessId: String): List<CustomerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    // Suppliers
    @Query("SELECT * FROM suppliers WHERE businessId = :businessId ORDER BY name ASC")
    fun observeSuppliers(businessId: String): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE businessId = :businessId")
    suspend fun getSuppliersSnapshot(businessId: String): List<SupplierEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuppliers(suppliers: List<SupplierEntity>)

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Delete
    suspend fun deleteSupplier(supplier: SupplierEntity)

    // Supplier Price Comparisons
    @Query("SELECT * FROM supplier_prices WHERE businessId = :businessId ORDER BY productName ASC, price ASC")
    fun observeSupplierPrices(businessId: String): Flow<List<SupplierPriceEntity>>

    @Query("SELECT * FROM supplier_prices WHERE businessId = :businessId")
    suspend fun getSupplierPricesSnapshot(businessId: String): List<SupplierPriceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplierPrice(price: SupplierPriceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplierPrices(prices: List<SupplierPriceEntity>)

    @Delete
    suspend fun deleteSupplierPrice(price: SupplierPriceEntity)

    // Sales & Items
    @Query("SELECT * FROM sale_invoices WHERE businessId = :businessId ORDER BY dateMillis DESC")
    fun observeInvoices(businessId: String): Flow<List<SaleInvoiceEntity>>

    @Query("SELECT * FROM sale_invoices WHERE businessId = :businessId")
    suspend fun getInvoicesSnapshot(businessId: String): List<SaleInvoiceEntity>

    @Query("SELECT * FROM sale_invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceById(id: Long): SaleInvoiceEntity?

    @Query("SELECT * FROM sale_items ORDER BY id ASC")
    fun observeAllSaleItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items WHERE invoiceId = :invoiceId")
    suspend fun getItemsForInvoice(invoiceId: Long): List<SaleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: SaleInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    @Update
    suspend fun updateInvoice(invoice: SaleInvoiceEntity)

    // Transactions
    @Query("SELECT * FROM transactions WHERE businessId = :businessId ORDER BY dateMillis DESC")
    fun observeTransactions(businessId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE businessId = :businessId")
    suspend fun getTransactionsSnapshot(businessId: String): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<TransactionEntity>)

    @Delete
    suspend fun deleteTransaction(tx: TransactionEntity)

    // Chat History
    @Query("SELECT * FROM chat_messages WHERE businessId = :businessId ORDER BY timestamp ASC")
    fun observeChatMessages(businessId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(msg: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE businessId = :businessId")
    suspend fun clearChatMessages(businessId: String)

    // Bulk Clear for Business
    @Query("DELETE FROM products WHERE businessId = :businessId")
    suspend fun clearProducts(businessId: String)

    @Query("DELETE FROM customers WHERE businessId = :businessId")
    suspend fun clearCustomers(businessId: String)

    @Query("DELETE FROM suppliers WHERE businessId = :businessId")
    suspend fun clearSuppliers(businessId: String)

    @Query("DELETE FROM supplier_prices WHERE businessId = :businessId")
    suspend fun clearSupplierPrices(businessId: String)

    @Query("DELETE FROM sale_items WHERE invoiceId IN (SELECT id FROM sale_invoices WHERE businessId = :businessId)")
    suspend fun clearSaleItems(businessId: String)

    @Query("DELETE FROM sale_invoices WHERE businessId = :businessId")
    suspend fun clearInvoices(businessId: String)

    @Query("DELETE FROM transactions WHERE businessId = :businessId")
    suspend fun clearTransactions(businessId: String)
}
