package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DecisionAnalysis
import com.example.ai.PilotAiService
import com.example.data.BusinessAnalytics
import com.example.data.BusinessProfile
import com.example.data.CartLine
import com.example.data.ChatMessageEntity
import com.example.data.CustomerEntity
import com.example.data.DashboardMetrics
import com.example.data.PilotDatabase
import com.example.data.PilotRepository
import com.example.data.PreferencesStore
import com.example.data.ProductEntity
import com.example.data.SaleInvoiceEntity
import com.example.data.SaleItemEntity
import com.example.data.SupplierEntity
import com.example.data.SupplierPriceEntity
import com.example.data.TransactionEntity
import com.example.data.UserPrefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "PilotViewModel"

sealed interface AiChatState {
    data object Idle : AiChatState
    data object Loading : AiChatState
    data class Streaming(val partialText: String) : AiChatState
    data class Error(val message: String) : AiChatState
}

sealed interface DecisionUiState {
    data object Idle : DecisionUiState
    data object Loading : DecisionUiState
    data class Success(val result: DecisionAnalysis) : DecisionUiState
    data class Error(val message: String) : DecisionUiState
}

data class BusinessUiSnapshot(
    val prefs: UserPrefs = UserPrefs(),
    val business: BusinessProfile? = null,
    val products: List<ProductEntity> = emptyList(),
    val customers: List<CustomerEntity> = emptyList(),
    val suppliers: List<SupplierEntity> = emptyList(),
    val supplierPrices: List<SupplierPriceEntity> = emptyList(),
    val invoices: List<SaleInvoiceEntity> = emptyList(),
    val saleItems: List<SaleItemEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val chatMessages: List<ChatMessageEntity> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics()
)

@OptIn(ExperimentalCoroutinesApi::class)
class PilotViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PilotDatabase.getInstance(application)
    val repo = PilotRepository(db.pilotDao())
    private val prefsStore = PreferencesStore(application)
    private val aiService = PilotAiService()

    val prefs: StateFlow<UserPrefs> = prefsStore.prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPrefs()
    )

    private val activeBizId = prefs.flatMapLatest { flowOf(it.activeBusinessId) }

    private val businessFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(null) else repo.observeBusiness(id)
    }
    private val productsFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeProducts(id)
    }
    private val customersFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeCustomers(id)
    }
    private val suppliersFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeSuppliers(id)
    }
    private val supplierPricesFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeSupplierPrices(id)
    }
    private val invoicesFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeInvoices(id)
    }
    private val transactionsFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeTransactions(id)
    }
    private val chatFlow = activeBizId.flatMapLatest { id ->
        if (id.isBlank()) flowOf(emptyList()) else repo.observeChatMessages(id)
    }

    private val coreDataFlow = combine(
        prefs,
        businessFlow,
        productsFlow,
        customersFlow,
        suppliersFlow
    ) { p, b, prods, custs, sups ->
        arrayOf(p, b, prods, custs, sups)
    }

    private val financeDataFlow = combine(
        supplierPricesFlow,
        invoicesFlow,
        repo.observeAllSaleItems(),
        transactionsFlow,
        chatFlow
    ) { prices, invs, items, txs, chats ->
        arrayOf(prices, invs, items, txs, chats)
    }

    @Suppress("UNCHECKED_CAST")
    val snapshot: StateFlow<BusinessUiSnapshot> = combine(coreDataFlow, financeDataFlow) { core, fin ->
        val p = core[0] as UserPrefs
        val b = core[1] as BusinessProfile?
        val prods = core[2] as List<ProductEntity>
        val custs = core[3] as List<CustomerEntity>
        val sups = core[4] as List<SupplierEntity>
        val prices = fin[0] as List<SupplierPriceEntity>
        val invs = fin[1] as List<SaleInvoiceEntity>
        val items = fin[2] as List<SaleItemEntity>
        val txs = fin[3] as List<TransactionEntity>
        val chats = fin[4] as List<ChatMessageEntity>

        val metrics = BusinessAnalytics.compute(
            products = prods,
            invoices = invs,
            saleItems = items,
            transactions = txs,
            supplierPrices = prices,
            isArabic = p.isArabic,
            currency = b?.currency ?: "SAR"
        )
        BusinessUiSnapshot(
            prefs = p,
            business = b,
            products = prods,
            customers = custs,
            suppliers = sups,
            supplierPrices = prices,
            invoices = invs,
            saleItems = items,
            transactions = txs,
            chatMessages = chats,
            metrics = metrics
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessUiSnapshot())

    private val _aiChatState = MutableStateFlow<AiChatState>(AiChatState.Idle)
    val aiChatState: StateFlow<AiChatState> = _aiChatState.asStateFlow()

    private val _decisionState = MutableStateFlow<DecisionUiState>(DecisionUiState.Idle)
    val decisionState: StateFlow<DecisionUiState> = _decisionState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    // Preferences
    fun setArabic(isArabic: Boolean) = viewModelScope.launch { prefsStore.setArabic(isArabic) }
    fun setDarkMode(isDark: Boolean) = viewModelScope.launch { prefsStore.setDarkMode(isDark) }
    fun setHideAmounts(hide: Boolean) = viewModelScope.launch { prefsStore.setHideAmounts(hide) }

    // Auth & Demo
    fun registerBusiness(
        ownerName: String,
        email: String,
        password: String,
        businessName: String,
        businessType: String,
        currency: String,
        startDateMillis: Long,
        onError: (String) -> Unit
    ) = viewModelScope.launch {
        val result = repo.registerBusiness(ownerName, email, password, businessName, businessType, currency, startDateMillis)
        result.onSuccess { profile ->
            prefsStore.setActiveSession(profile.id, true)
        }.onFailure { err ->
            onError(err.localizedMessage ?: "Registration failed")
        }
    }

    fun login(email: String, password: String, onError: () -> Unit) = viewModelScope.launch {
        val profile = repo.login(email, password)
        if (profile != null) {
            prefsStore.setActiveSession(profile.id, true)
        } else {
            onError()
        }
    }

    fun exploreDemo() = viewModelScope.launch {
        val id = repo.loadDemo(prefs.value.isArabic)
        prefsStore.setActiveSession(id, true)
    }

    fun logout() = viewModelScope.launch {
        prefsStore.logout()
    }

    fun updateBusiness(profile: BusinessProfile) = viewModelScope.launch {
        repo.updateBusinessProfile(profile)
        _toastMessage.value = if (prefs.value.isArabic) "تم حفظ بيانات المشروع" else "Business profile updated"
    }

    fun resetAllData() = viewModelScope.launch {
        val id = prefs.value.activeBusinessId
        if (id.isNotBlank()) {
            repo.resetBusinessData(id)
            _decisionState.value = DecisionUiState.Idle
            _aiChatState.value = AiChatState.Idle
            _toastMessage.value = if (prefs.value.isArabic) "تم مسح جميع البيانات" else "All business data cleared"
        }
    }

    // CRUD
    fun saveProduct(product: ProductEntity) = viewModelScope.launch {
        repo.saveProduct(product.copy(businessId = prefs.value.activeBusinessId))
    }
    fun deleteProduct(product: ProductEntity) = viewModelScope.launch { repo.deleteProduct(product) }

    fun saveCustomer(customer: CustomerEntity) = viewModelScope.launch {
        repo.saveCustomer(customer.copy(businessId = prefs.value.activeBusinessId))
    }
    fun deleteCustomer(customer: CustomerEntity) = viewModelScope.launch { repo.deleteCustomer(customer) }

    fun saveSupplier(supplier: SupplierEntity) = viewModelScope.launch {
        repo.saveSupplier(supplier.copy(businessId = prefs.value.activeBusinessId))
    }
    fun deleteSupplier(supplier: SupplierEntity) = viewModelScope.launch { repo.deleteSupplier(supplier) }

    fun saveSupplierPrice(price: SupplierPriceEntity) = viewModelScope.launch {
        repo.saveSupplierPrice(price.copy(businessId = prefs.value.activeBusinessId))
    }
    fun deleteSupplierPrice(price: SupplierPriceEntity) = viewModelScope.launch { repo.deleteSupplierPrice(price) }

    fun recordTransaction(tx: TransactionEntity) = viewModelScope.launch {
        repo.recordTransaction(tx.copy(businessId = prefs.value.activeBusinessId))
    }
    fun deleteTransaction(tx: TransactionEntity) = viewModelScope.launch { repo.deleteTransaction(tx) }

    fun createSaleInvoice(
        customer: CustomerEntity?,
        walkInName: String,
        lines: List<CartLine>,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String,
        onCreated: (SaleInvoiceEntity) -> Unit = {}
    ) = viewModelScope.launch {
        val id = prefs.value.activeBusinessId
        if (id.isBlank() || lines.isEmpty()) return@launch
        val created = repo.createSaleInvoice(id, customer, walkInName, lines, discount, paidAmount, paymentMethod, notes)
        onCreated(created)
    }

    fun recordInvoicePayment(invoice: SaleInvoiceEntity, amount: Double, method: String) = viewModelScope.launch {
        repo.recordInvoicePayment(invoice, amount, method)
    }

    // AI Chat
    fun askPilotAi(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val snap = snapshot.value
        val bizId = snap.prefs.activeBusinessId
        if (bizId.isBlank()) return
        val isArabic = snap.prefs.isArabic

        viewModelScope.launch {
            repo.addChatMessage(bizId, "user", trimmed)
            _aiChatState.value = AiChatState.Loading
            try {
                val contextText = BusinessAnalytics.buildAiBusinessContext(
                    business = snap.business,
                    metrics = snap.metrics,
                    products = snap.products,
                    invoices = snap.invoices,
                    transactions = snap.transactions,
                    suppliers = snap.suppliers
                )
                val history = snap.chatMessages.map { it.role to it.content }
                val reply = aiService.streamAdvisorReply(
                    businessContext = contextText,
                    history = history,
                    userQuestion = trimmed,
                    isArabic = isArabic,
                    onChunk = { partial ->
                        if (partial.isNotBlank()) {
                            _aiChatState.value = AiChatState.Streaming(partial)
                        }
                    }
                )
                if (reply.isNotBlank()) {
                    repo.addChatMessage(bizId, "model", reply)
                    _aiChatState.value = AiChatState.Idle
                } else {
                    _aiChatState.value = AiChatState.Error(
                        if (isArabic) "أعاد النموذج استجابة فارغة." else "Model returned an empty response."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "PILOT AI timed out", e)
                _aiChatState.value = AiChatState.Error(
                    if (isArabic) "انتهت مهلة الاتصال بالمساعد. يرجى المحاولة مرة أخرى."
                    else "Request timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PILOT AI error", e)
                _aiChatState.value = AiChatState.Error(
                    e.localizedMessage ?: if (isArabic) "تعذر الاتصال بالمساعد الذكي." else "AI request failed."
                )
            }
        }
    }

    fun clearChat() = viewModelScope.launch {
        val id = prefs.value.activeBusinessId
        if (id.isNotBlank()) {
            repo.clearChat(id)
            _aiChatState.value = AiChatState.Idle
        }
    }

    // Smart Business Decisions
    fun analyzeDecision(decisionText: String) {
        val trimmed = decisionText.trim()
        if (trimmed.isEmpty()) return
        val snap = snapshot.value
        val isArabic = snap.prefs.isArabic

        viewModelScope.launch {
            _decisionState.value = DecisionUiState.Loading
            try {
                val contextText = BusinessAnalytics.buildAiBusinessContext(
                    business = snap.business,
                    metrics = snap.metrics,
                    products = snap.products,
                    invoices = snap.invoices,
                    transactions = snap.transactions,
                    suppliers = snap.suppliers
                )
                val result = aiService.analyzeDecision(contextText, trimmed, isArabic)
                _decisionState.value = DecisionUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Decision analysis timed out", e)
                _decisionState.value = DecisionUiState.Error(
                    if (isArabic) "انتهت مهلة التحليل. يرجى المحاولة مرة أخرى."
                    else "Analysis timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Decision analysis failed", e)
                _decisionState.value = DecisionUiState.Error(
                    e.localizedMessage ?: if (isArabic) "تعذر تحليل القرار." else "Failed to analyze decision."
                )
            }
        }
    }

    // Backup & Restore
    fun exportBackup(context: Context) = viewModelScope.launch {
        val id = prefs.value.activeBusinessId
        if (id.isBlank()) return@launch
        try {
            val file = repo.exportJsonBackup(context, id)
            repo.shareFile(context, file, "application/json")
            _toastMessage.value = if (prefs.value.isArabic) "تم تصدير النسخة الاحتياطية" else "Backup exported"
        } catch (e: Exception) {
            Log.e(TAG, "Backup export failed", e)
            _toastMessage.value = e.localizedMessage ?: "Export failed"
        }
    }

    fun restoreBackup(context: Context) = viewModelScope.launch {
        val id = prefs.value.activeBusinessId
        if (id.isBlank()) return@launch
        try {
            val ok = repo.restoreLatestJsonBackup(context, id)
            _toastMessage.value = if (ok) {
                if (prefs.value.isArabic) "تمت استعادة النسخة المحفوظة" else "Backup restored"
            } else {
                if (prefs.value.isArabic) "لا توجد نسخة احتياطية محفوظة محلياً" else "No saved backup found"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Backup restore failed", e)
            _toastMessage.value = e.localizedMessage ?: "Restore failed"
        }
    }
}
