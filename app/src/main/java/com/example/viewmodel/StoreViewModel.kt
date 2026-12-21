package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Address
import com.example.data.CartItem
import com.example.data.Category
import com.example.data.Coupon
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PRIMARY_ADMIN_EMAIL
import com.example.data.PaymentStatus
import com.example.data.Product
import com.example.data.ResolvedCartItem
import com.example.data.StoreConfig
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ProductSort(val label: String) {
    FEATURED("Featured"),
    PRICE_LOW("Price: Low"),
    PRICE_HIGH("Price: High"),
    NAME_ASC("Name A–Z")
}

data class FeedbackMessage(
    val text: String,
    val isError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: StoreRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    private val initialDisplayName: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        currentUserEmail.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _feedback = MutableSharedFlow<FeedbackMessage>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Search & filter state
    val searchQuery = MutableStateFlow("")
    val selectedCategoryId = MutableStateFlow<String?>(null)
    val inStockOnly = MutableStateFlow(false)
    val featuredOnly = MutableStateFlow(false)
    val sortOption = MutableStateFlow(ProductSort.FEATURED)

    // Coupon state in cart
    val appliedCouponCode = MutableStateFlow("")

    // Buy-now single item override (null = normal cart checkout)
    val buyNowItem = MutableStateFlow<ResolvedCartItem?>(null)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName, currentUserEmail)
            if (!_isAdmin.value) {
                _isAdmin.value = repository.checkFirestoreAdmin(currentUserId)
            }
        }
    }

    private fun <T> Flow<T>.asUiState(defaultMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error).ifBlank { defaultMessage }))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val categoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeCategories().asUiState("Failed to load categories")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts().asUiState("Failed to load products")

    val couponsState: StateFlow<UiState<List<Coupon>>> =
        repository.observeCoupons().asUiState("Failed to load offers")

    val storeConfig: StateFlow<StoreConfig> =
        repository.observeStoreConfig()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(StoreConfig())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StoreConfig())

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("Failed to load profile")

    val addressesState: StateFlow<UiState<List<Address>>> =
        repository.observeAddresses(currentUserId).asUiState("Failed to load addresses")

    val cartItemsRawState: StateFlow<UiState<List<CartItem>>> =
        repository.observeCart(currentUserId).asUiState("Failed to load cart")

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).asUiState("Failed to load orders")

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllOrders() else flowOf(emptyList())
        }.asUiState("Failed to load store orders")

    val adminCustomersState: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllCustomers() else flowOf(emptyList())
        }.asUiState("Failed to load customers")

    val resolvedCart: StateFlow<List<ResolvedCartItem>> = combine(
        productsState,
        cartItemsRawState
    ) { productsUi, cartUi ->
        val products = (productsUi as? UiState.Success)?.data ?: return@combine emptyList()
        val rawCart = (cartUi as? UiState.Success)?.data ?: return@combine emptyList()
        val productMap = products.associateBy { it.id }
        rawCart.mapNotNull { c ->
            val p = productMap[c.productId] ?: return@mapNotNull null
            if (!p.active) return@mapNotNull null
            ResolvedCartItem(product = p, quantity = c.quantity.toInt().coerceIn(1, 99))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val cartBadgeCount: StateFlow<Int> = resolvedCart.map { list ->
        list.sumOf { it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    val filteredProducts: StateFlow<List<Product>> = combine(
        productsState,
        searchQuery,
        selectedCategoryId,
        inStockOnly,
        combine(featuredOnly, sortOption) { feat, sort -> feat to sort }
    ) { productsUi, query, catId, stockOnly, (featOnly, sort) ->
        val list = (productsUi as? UiState.Success)?.data ?: return@combine emptyList()
        val q = query.trim().lowercase()
        val filtered = list.filter { p ->
            p.active &&
                (catId == null || p.categoryId == catId) &&
                (!stockOnly || p.availableInStock) &&
                (!featOnly || p.featured) &&
                (q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.description.lowercase().contains(q) ||
                    p.categoryName.lowercase().contains(q))
        }
        when (sort) {
            ProductSort.FEATURED -> filtered.sortedWith(compareByDescending<Product> { it.featured }.thenByDescending { it.availableInStock })
            ProductSort.PRICE_LOW -> filtered.sortedBy { it.pricePaise }
            ProductSort.PRICE_HIGH -> filtered.sortedByDescending { it.pricePaise }
            ProductSort.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun findProduct(productId: String): Product? =
        (productsState.value as? UiState.Success)?.data?.firstOrNull { it.id == productId }

    fun findOrder(orderId: String): Order? {
        val cust = (customerOrdersState.value as? UiState.Success)?.data?.firstOrNull { it.id == orderId }
        if (cust != null) return cust
        return (adminOrdersState.value as? UiState.Success)?.data?.firstOrNull { it.id == orderId }
    }

    fun emitMessage(text: String, isError: Boolean = false) {
        _feedback.tryEmit(FeedbackMessage(text, isError))
    }

    private fun runMutation(
        successMsg: String? = null,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successMsg != null) emitMessage(successMsg, false)
                onSuccess?.invoke()
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err), true)
            }
        }
    }

    // --- CUSTOMER CART & ORDER ACTIONS ---
    fun addToCart(product: Product, deltaQty: Int = 1) {
        if (!product.availableInStock) {
            emitMessage("This item is currently out of stock.", true)
            return
        }
        val current = resolvedCart.value.firstOrNull { it.product.id == product.id }?.quantity ?: 0
        val target = (current + deltaQty).coerceAtMost(product.stockQty.toInt().coerceAtMost(99))
        if (target == current && deltaQty > 0) {
            emitMessage("Maximum available stock (${product.stockQty}) already in cart.", true)
            return
        }
        runMutation(successMsg = if (deltaQty > 0 && current == 0) "Added ${product.name} to cart" else null) {
            repository.setCartQuantity(currentUserId, product.id, target)
        }
    }

    fun updateCartQty(productId: String, newQty: Int) {
        val product = findProduct(productId)
        val clamped = if (product != null && newQty > 0) {
            newQty.coerceAtMost(product.stockQty.toInt().coerceAtLeast(1).coerceAtMost(99))
        } else newQty
        runMutation {
            repository.setCartQuantity(currentUserId, productId, clamped)
        }
    }

    fun startBuyNow(product: Product, quantity: Int) {
        if (!product.availableInStock) {
            emitMessage("This item is currently out of stock.", true)
            return
        }
        buyNowItem.value = ResolvedCartItem(product, quantity.coerceIn(1, product.stockQty.toInt().coerceAtMost(99)))
    }

    fun clearBuyNow() {
        buyNowItem.value = null
    }

    fun applyCoupon(code: String) {
        val cleaned = code.trim().uppercase()
        if (cleaned.isEmpty()) {
            appliedCouponCode.value = ""
            return
        }
        val coupons = (couponsState.value as? UiState.Success)?.data ?: emptyList()
        val match = coupons.firstOrNull { it.active && it.code.equals(cleaned, ignoreCase = true) }
        if (match == null) {
            emitMessage("Coupon '$cleaned' is invalid or inactive.", true)
        } else {
            appliedCouponCode.value = match.code
            emitMessage("Offer '${match.code}' applied!")
        }
    }

    fun placeOrder(
        items: List<ResolvedCartItem>,
        address: Address,
        couponCode: String,
        clearCart: Boolean,
        onOrderCreated: (String) -> Unit
    ) {
        val cfg = storeConfig.value
        val subtotal = items.sumOf { it.lineTotalPaise }
        val coupons = (couponsState.value as? UiState.Success)?.data ?: emptyList()
        val coupon = coupons.firstOrNull { it.active && it.code.equals(couponCode, ignoreCase = true) }
        val discount = coupon?.calculateDiscountPaise(subtotal) ?: 0L
        val delivery = if (subtotal - discount >= cfg.freeDeliveryAbovePaise) 0L else cfg.deliveryFeePaise
        val total = (subtotal - discount + delivery).coerceAtLeast(0L)

        val profileName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?.ifBlank { initialDisplayName } ?: initialDisplayName

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createOrder(
                userId = currentUserId,
                customerName = profileName.ifBlank { address.recipientName },
                customerEmail = currentUserEmail,
                customerPhone = address.phone,
                items = items,
                subtotalPaise = subtotal,
                discountPaise = discount,
                deliveryFeePaise = delivery,
                totalPaise = total,
                couponCode = if (discount > 0L) coupon?.code.orEmpty() else "",
                shippingAddress = address.formatFull(),
                clearCartAfter = clearCart
            )
            _isBusy.value = false
            result.onSuccess { orderId ->
                if (!clearCart) buyNowItem.value = null
                appliedCouponCode.value = ""
                emitMessage("Order placed! Complete UPI payment to proceed.")
                onOrderCreated(orderId)
            }.onFailure { err ->
                emitMessage(friendlyFirestoreMessage(err), true)
            }
        }
    }

    fun submitUpiReference(orderId: String, utr: String, onDone: () -> Unit = {}) {
        runMutation(
            successMsg = "UPI reference submitted for verification!",
            onSuccess = onDone
        ) {
            repository.submitOrderUpiRef(orderId, utr)
        }
    }

    fun cancelOrder(orderId: String, reason: String, onDone: () -> Unit = {}) {
        runMutation(
            successMsg = "Order cancelled.",
            onSuccess = onDone
        ) {
            repository.cancelOrder(orderId, reason)
        }
    }

    fun updateProfile(name: String, phone: String, onDone: () -> Unit = {}) {
        runMutation(successMsg = "Profile updated.", onSuccess = onDone) {
            repository.updateUserProfile(currentUserId, name, phone)
        }
    }

    fun saveAddress(address: Address, onDone: () -> Unit = {}) {
        runMutation(successMsg = "Delivery address saved.", onSuccess = onDone) {
            repository.saveAddress(currentUserId, address)
        }
    }

    fun deleteAddress(addressId: String) {
        runMutation(successMsg = "Address removed.") {
            repository.deleteAddress(currentUserId, addressId)
        }
    }

    // --- ADMIN ACTIONS ---
    fun saveCategory(category: Category, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Category saved.", onSuccess = onDone) {
            repository.saveCategory(category)
        }
    }

    fun deleteCategory(categoryId: String) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Category deleted.") {
            repository.deleteCategory(categoryId)
        }
    }

    fun saveProduct(product: Product, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Product saved.", onSuccess = onDone) {
            repository.saveProduct(product)
        }
    }

    fun deleteProduct(productId: String) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Product deleted.") {
            repository.deleteProduct(productId)
        }
    }

    fun saveCoupon(coupon: Coupon, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Offer saved.", onSuccess = onDone) {
            repository.saveCoupon(coupon)
        }
    }

    fun deleteCoupon(couponId: String) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Offer deleted.") {
            repository.deleteCoupon(couponId)
        }
    }

    fun saveStoreConfig(config: StoreConfig, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Store UPI & support settings updated.", onSuccess = onDone) {
            repository.saveStoreConfig(config)
        }
    }

    fun updateOrderStatusAdmin(
        orderId: String,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus,
        trackingNote: String,
        onDone: () -> Unit = {}
    ) {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Order updated to ${newStatus.label}.", onSuccess = onDone) {
            repository.updateOrderAdmin(orderId, newStatus, newPaymentStatus, trackingNote)
        }
    }

    fun seedStarterCatalog() {
        if (!_isAdmin.value) return
        runMutation(successMsg = "Starter catalog, coupons & store settings loaded!") {
            repository.seedStarterCatalog()
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
