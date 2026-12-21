package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun handleStreamError(error: Throwable, op: OperationType, path: String) {
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreErr == null && error is CancellationException) throw error
        val toLog = firestoreErr ?: (error as? Exception)
        if (toLog != null && auth.currentUser != null) {
            handleFirestoreError(toLog, op, path)
        }
    }

    // --- ADMIN CHECK ---
    suspend fun checkFirestoreAdmin(uid: String): Boolean {
        if (uid.isBlank()) return false
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- PUBLIC CATALOG STREAMS ---
    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, estimate)
                    .sortedBy { it.sortOrder }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "categories")
                throw error
            }

    fun observeProducts(): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "products")
                throw error
            }

    fun observeCoupons(): Flow<List<Coupon>> =
        db.collection("coupons")
            .snapshots()
            .map { snap ->
                snap.toObjects(Coupon::class.java, estimate)
                    .sortedByDescending { it.active }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "coupons")
                throw error
            }

    fun observeStoreConfig(): Flow<StoreConfig> =
        db.collection("store_settings").document("config")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(StoreConfig::class.java, estimate) ?: StoreConfig()
                } else {
                    StoreConfig()
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, "store_settings/config")
                throw error
            }

    // --- CUSTOMER PROFILE & ADDRESSES & CART ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, "users/$userId")
                throw error
            }

    suspend fun ensureUserProfile(userId: String, displayName: String, email: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val ref = db.collection("users").document(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { email.substringBefore("@") }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.trim().take(150),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(userId: String, displayName: String, phone: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val name = displayName.trim()
            require(name.length in 1..80) { "Name must be between 1 and 80 characters." }
            val cleanPhone = phone.trim()
            require(cleanPhone.length <= 25) { "Phone number is too long." }
            val payload = mutableMapOf<String, Any>(
                "displayName" to name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhone.isNotEmpty()) payload["phone"] = cleanPhone
            db.collection("users").document(userId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAddresses(userId: String): Flow<List<Address>> =
        db.collection("users").document(userId).collection("addresses")
            .snapshots()
            .map { snap ->
                snap.toObjects(Address::class.java, estimate)
                    .sortedByDescending { it.defaultAddress }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/addresses")
                throw error
            }

    suspend fun saveAddress(userId: String, address: Address): Result<Unit> {
        val isNew = address.id.isBlank()
        val col = db.collection("users").document(userId).collection("addresses")
        val ref = if (isNew) col.document() else col.document(address.id)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(address.label.trim().length in 1..30) { "Label is required (max 30 chars)." }
            require(address.recipientName.trim().length in 2..80) { "Recipient name must be 2–80 characters." }
            require(address.phone.trim().length in 8..20) { "Enter a valid phone number." }
            require(address.line1.trim().length in 3..200) { "Street address is required." }
            require(address.city.trim().length in 2..60) { "City is required." }
            require(address.state.trim().length in 2..60) { "State is required." }
            require(address.pincode.trim().matches(Regex("^[0-9]{6}$"))) { "PIN code must be 6 digits." }

            val base = mutableMapOf<String, Any>(
                "label" to address.label.trim(),
                "recipientName" to address.recipientName.trim(),
                "phone" to address.phone.trim(),
                "line1" to address.line1.trim(),
                "city" to address.city.trim(),
                "state" to address.state.trim(),
                "pincode" to address.pincode.trim(),
                "defaultAddress" to address.defaultAddress,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val l2 = address.line2.trim()
            if (l2.isNotEmpty()) base["line2"] = l2

            if (isNew) {
                base["createdAt"] = FieldValue.serverTimestamp()
                ref.set(base).await()
            } else {
                ref.update(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val path = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(userId).collection("addresses").document(addressId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCart(userId: String): Flow<List<CartItem>> =
        db.collection("users").document(userId).collection("cart")
            .snapshots()
            .map { snap -> snap.toObjects(CartItem::class.java, estimate) }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users/$userId/cart")
                throw error
            }

    suspend fun setCartQuantity(userId: String, productId: String, quantity: Int): Result<Unit> {
        val ref = db.collection("users").document(userId).collection("cart").document(productId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            if (quantity <= 0) {
                ref.delete().await()
            } else {
                val safeQty = quantity.coerceIn(1, 99).toLong()
                val existingSnap = ref.get().await()
                if (existingSnap.exists()) {
                    ref.update(
                        mapOf(
                            "quantity" to safeQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    ref.set(
                        mapOf(
                            "productId" to productId,
                            "quantity" to safeQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(userId: String, productIds: List<String>): Result<Unit> {
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val batch = db.batch()
            productIds.forEach { pid ->
                batch.delete(db.collection("users").document(userId).collection("cart").document(pid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---
    fun observeCustomerOrders(userId: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "orders")
                throw error
            }

    fun observeAllOrders(): Flow<List<Order>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "orders")
                throw error
            }

    fun observeAllCustomers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, "users")
                throw error
            }

    suspend fun createOrder(
        userId: String,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        items: List<ResolvedCartItem>,
        subtotalPaise: Long,
        discountPaise: Long,
        deliveryFeePaise: Long,
        totalPaise: Long,
        couponCode: String,
        shippingAddress: String,
        clearCartAfter: Boolean
    ): Result<String> {
        val docRef = db.collection("orders").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(items.isNotEmpty() && items.size <= 50) { "Order must contain 1–50 items." }
            require(shippingAddress.length in 10..500) { "Please select a valid delivery address." }
            require(customerPhone.trim().length in 8..25) { "Valid phone number is required." }

            val datePart = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            val randPart = Random.nextInt(1000, 9999)
            val orderNumber = "JSR-$datePart-$randPart"

            val lineMaps = items.map { resolved ->
                OrderLineItem(
                    productId = resolved.product.id,
                    name = resolved.product.name.take(100),
                    pricePaise = resolved.product.pricePaise,
                    quantity = resolved.quantity,
                    unitLabel = resolved.product.unitLabel.take(40),
                    imageUrl = resolved.product.imageUrl
                ).toMap()
            }

            val payload = mutableMapOf<String, Any>(
                "orderNumber" to orderNumber,
                "userId" to uid,
                "customerName" to customerName.trim().ifBlank { "Customer" }.take(80),
                "customerEmail" to customerEmail.trim().take(150),
                "customerPhone" to customerPhone.trim().take(25),
                "items" to lineMaps,
                "subtotalPaise" to subtotalPaise,
                "discountPaise" to discountPaise.coerceIn(0L, subtotalPaise),
                "deliveryFeePaise" to deliveryFeePaise.coerceAtLeast(0L),
                "totalPaise" to totalPaise.coerceAtLeast(0L),
                "paymentMethod" to "UPI_ONLY",
                "paymentStatus" to PaymentStatus.PENDING_PAYMENT.name,
                "status" to OrderStatus.ORDER_PLACED.name,
                "shippingAddress" to shippingAddress.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (couponCode.isNotBlank()) payload["couponCode"] = couponCode.trim().uppercase().take(24)

            docRef.set(payload).await()
            if (clearCartAfter) {
                clearCart(userId, items.map { it.product.id })
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitOrderUpiRef(orderId: String, upiRefId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val cleaned = upiRefId.trim()
            require(cleaned.length in 6..64) { "Enter a valid UPI Transaction Ref / UTR (6–64 chars)." }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "upiRefId" to cleaned,
                    "paymentStatus" to PaymentStatus.PENDING_VERIFICATION.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String, reason: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val cleaned = reason.trim().ifBlank { "Cancelled by customer" }.take(200)
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "cancelReason" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN CRUD ---
    suspend fun updateOrderAdmin(
        orderId: String,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus,
        trackingNote: String
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "paymentStatus" to newPaymentStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val note = trackingNote.trim().take(250)
            if (note.isNotEmpty()) payload["trackingNote"] = note
            db.collection("orders").document(orderId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: Category): Result<Unit> {
        val isNew = category.id.isBlank()
        val ref = if (isNew) db.collection("categories").document() else db.collection("categories").document(category.id)
        return try {
            requireUserId()
            require(category.name.trim().length in 2..50) { "Category name must be 2–50 characters." }
            val payload = mutableMapOf<String, Any>(
                "name" to category.name.trim(),
                "imageKey" to category.imageKey.ifBlank { "res:pooja" },
                "sortOrder" to category.sortOrder.coerceIn(0L, 10000L),
                "active" to category.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val desc = category.description.trim().take(200)
            if (desc.isNotEmpty()) payload["description"] = desc
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product): Result<Unit> {
        val isNew = product.id.isBlank()
        val ref = if (isNew) db.collection("products").document() else db.collection("products").document(product.id)
        return try {
            requireUserId()
            require(product.name.trim().length in 2..120) { "Product name must be 2–120 characters." }
            require(product.categoryId.isNotBlank()) { "Select a category for this product." }
            require(product.pricePaise > 0L) { "Selling price must be greater than ₹0." }
            require(product.mrpPaise >= product.pricePaise) { "MRP must be greater than or equal to selling price." }
            require(product.stockQty >= 0L) { "Stock quantity cannot be negative." }
            require(product.unitLabel.trim().length in 1..40) { "Unit/pack size is required." }

            val payload = mutableMapOf<String, Any>(
                "name" to product.name.trim(),
                "description" to product.description.trim().take(1500),
                "categoryId" to product.categoryId,
                "categoryName" to product.categoryName.trim().take(60),
                "pricePaise" to product.pricePaise,
                "mrpPaise" to product.mrpPaise,
                "stockQty" to product.stockQty,
                "unitLabel" to product.unitLabel.trim().take(40),
                "imageUrl" to product.imageUrl.ifBlank { "res:pooja" },
                "active" to product.active,
                "featured" to product.featured,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val sku = product.sku.trim().take(40)
            if (sku.isNotEmpty()) payload["sku"] = sku

            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon): Result<Unit> {
        val isNew = coupon.id.isBlank()
        val ref = if (isNew) db.collection("coupons").document() else db.collection("coupons").document(coupon.id)
        return try {
            requireUserId()
            val code = coupon.code.trim().uppercase()
            require(code.length in 2..24) { "Coupon code must be 2–24 characters." }
            require(coupon.title.trim().length in 2..80) { "Coupon title must be 2–80 characters." }
            require(coupon.discountPercent in 0L..90L) { "Discount percentage must be between 0% and 90%." }
            val payload = mutableMapOf<String, Any>(
                "code" to code,
                "title" to coupon.title.trim(),
                "discountPercent" to coupon.discountPercent,
                "flatDiscountPaise" to coupon.flatDiscountPaise.coerceAtLeast(0L),
                "minOrderPaise" to coupon.minOrderPaise.coerceAtLeast(0L),
                "maxDiscountPaise" to coupon.maxDiscountPaise.coerceAtLeast(0L),
                "active" to coupon.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val desc = coupon.description.trim().take(200)
            if (desc.isNotEmpty()) payload["description"] = desc
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        val path = "coupons/$couponId"
        return try {
            requireUserId()
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(config: StoreConfig): Result<Unit> {
        val ref = db.collection("store_settings").document("config")
        return try {
            requireUserId()
            require(config.businessName.trim().length in 2..100) { "Business name is required." }
            require(config.upiId.trim().length in 3..80) { "Valid merchant UPI ID is required." }
            require(config.supportPhone.trim().length in 5..30) { "Support phone is required." }
            require(config.supportEmail.trim().length in 5..120) { "Support email is required." }
            require(config.address.trim().length in 5..300) { "Business address is required." }

            val payload = mutableMapOf<String, Any>(
                "businessName" to config.businessName.trim(),
                "upiId" to config.upiId.trim(),
                "upiMerchantName" to config.upiMerchantName.trim().ifBlank { config.businessName.trim() },
                "supportPhone" to config.supportPhone.trim(),
                "supportEmail" to config.supportEmail.trim(),
                "address" to config.address.trim(),
                "deliveryFeePaise" to config.deliveryFeePaise.coerceAtLeast(0L),
                "freeDeliveryAbovePaise" to config.freeDeliveryAbovePaise.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (config.gstin.isNotBlank()) payload["gstin"] = config.gstin.trim().take(30)
            if (config.businessHours.isNotBlank()) payload["businessHours"] = config.businessHours.trim().take(120)

            val snap = ref.get().await()
            if (snap.exists()) ref.update(payload).await() else ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // Owner one-tap starter catalog bootstrap (writes genuine Firestore documents)
    suspend fun seedStarterCatalog(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()

            val catPooja = mapOf(
                "name" to "Pooja Essentials",
                "description" to "Pure ritual diyas, kumkum, chandan, and daily temple supplies.",
                "imageKey" to "res:pooja",
                "sortOrder" to 1L,
                "active" to true,
                "createdAt" to ts,
                "updatedAt" to ts
            )
            val catSpices = mapOf(
                "name" to "Saffron & Pure Ghee",
                "description" to "Authentic Kashmiri Mongra saffron, bilona ghee, and whole spices.",
                "imageKey" to "res:spices",
                "sortOrder" to 2L,
                "active" to true,
                "createdAt" to ts,
                "updatedAt" to ts
            )
            val catBrass = mapOf(
                "name" to "Handcrafted Brass",
                "description" to "Artisanal temple bells, urlis, and incense burners from master craftsmen.",
                "imageKey" to "res:brass",
                "sortOrder" to 3L,
                "active" to true,
                "createdAt" to ts,
                "updatedAt" to ts
            )

            batch.set(db.collection("categories").document("cat_pooja"), catPooja)
            batch.set(db.collection("categories").document("cat_spices"), catSpices)
            batch.set(db.collection("categories").document("cat_brass"), catBrass)

            val starterProducts = listOf(
                "prod_akhand_diya" to mapOf(
                    "name" to "Antique Brass Aarti Diya & Kumkum Set",
                    "description" to "Hand-cast pure brass oil lamp paired with a two-chamber engraved kumkum and chandan dibbi. Designed for daily morning aarti and festive gifting.",
                    "categoryId" to "cat_pooja",
                    "categoryName" to "Pooja Essentials",
                    "pricePaise" to 69900L,
                    "mrpPaise" to 94900L,
                    "stockQty" to 35L,
                    "unitLabel" to "1 Gift Set",
                    "sku" to "JSR-PJ-001",
                    "imageUrl" to "res:pooja",
                    "active" to true,
                    "featured" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                ),
                "prod_kashmiri_saffron" to mapOf(
                    "name" to "Pure Kashmiri Mongra Saffron",
                    "description" to "Single-origin Grade A1 Pampore saffron strands with rich aroma, deep crimson color, and natural potency. Sealed fresh in food-grade glass.",
                    "categoryId" to "cat_spices",
                    "categoryName" to "Saffron & Pure Ghee",
                    "pricePaise" to 59900L,
                    "mrpPaise" to 79900L,
                    "stockQty" to 42L,
                    "unitLabel" to "1 g Jar",
                    "sku" to "JSR-SP-002",
                    "imageUrl" to "res:spices",
                    "active" to true,
                    "featured" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                ),
                "prod_temple_bell" to mapOf(
                    "name" to "Carved Brass Temple Bell & Dhoop Stand",
                    "description" to "Resonant solid brass garuda ghanti paired with a filigree incense cone holder and mini hammered urli bowl for peaceful home sanctuaries.",
                    "categoryId" to "cat_brass",
                    "categoryName" to "Handcrafted Brass",
                    "pricePaise" to 129900L,
                    "mrpPaise" to 169900L,
                    "stockQty" to 18L,
                    "unitLabel" to "3-Piece Set",
                    "sku" to "JSR-BR-003",
                    "imageUrl" to "res:brass",
                    "active" to true,
                    "featured" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                ),
                "prod_festive_hamper" to mapOf(
                    "name" to "Ayodhya Heritage Festive Pooja Box",
                    "description" to "Signature Jay Shree Ram Enterprises curated box containing multi-wick brass diya stand, pure Mysore sandalwood sticks, brass kalash, and select saffron.",
                    "categoryId" to "cat_pooja",
                    "categoryName" to "Pooja Essentials",
                    "pricePaise" to 219900L,
                    "mrpPaise" to 299900L,
                    "stockQty" to 12L,
                    "unitLabel" to "1 Deluxe Box",
                    "sku" to "JSR-HM-004",
                    "imageUrl" to "res:hero",
                    "active" to true,
                    "featured" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                ),
                "prod_a2_ghee" to mapOf(
                    "name" to "Artisanal A2 Bilona Desi Ghee",
                    "description" to "Slow-churned cultured cow ghee prepared in small batches for aromatic purity in prasad, festive sweets, and daily nourishment.",
                    "categoryId" to "cat_spices",
                    "categoryName" to "Saffron & Pure Ghee",
                    "pricePaise" to 89900L,
                    "mrpPaise" to 109900L,
                    "stockQty" to 28L,
                    "unitLabel" to "500 ml Jar",
                    "sku" to "JSR-SP-005",
                    "imageUrl" to "res:spices",
                    "active" to true,
                    "featured" to false,
                    "createdAt" to ts,
                    "updatedAt" to ts
                ),
                "prod_brass_urli" to mapOf(
                    "name" to "Hammered Brass Urli Decor Bowl",
                    "description" to "Warm golden handcrafted brass urli designed for floating marigolds and tealights at home entrances and temple altars.",
                    "categoryId" to "cat_brass",
                    "categoryName" to "Handcrafted Brass",
                    "pricePaise" to 79900L,
                    "mrpPaise" to 99900L,
                    "stockQty" to 9L,
                    "unitLabel" to "8 Inch Bowl",
                    "sku" to "JSR-BR-006",
                    "imageUrl" to "res:brass",
                    "active" to true,
                    "featured" to false,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )
            starterProducts.forEach { (id, data) ->
                batch.set(db.collection("products").document(id), data)
            }

            batch.set(
                db.collection("coupons").document("cpn_welcome10"),
                mapOf(
                    "code" to "JSR10",
                    "title" to "10% Off First Heritage Order",
                    "description" to "Valid on orders above ₹799 (max ₹250 off).",
                    "discountPercent" to 10L,
                    "flatDiscountPaise" to 0L,
                    "minOrderPaise" to 79900L,
                    "maxDiscountPaise" to 25000L,
                    "active" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )
            batch.set(
                db.collection("coupons").document("cpn_fest100"),
                mapOf(
                    "code" to "SHREE100",
                    "title" to "Flat ₹100 Off Festive Savings",
                    "description" to "Valid on orders above ₹1,299.",
                    "discountPercent" to 0L,
                    "flatDiscountPaise" to 10000L,
                    "minOrderPaise" to 129900L,
                    "maxDiscountPaise" to 10000L,
                    "active" to true,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            )

            batch.set(
                db.collection("store_settings").document("config"),
                mapOf(
                    "businessName" to "Jay Shree Ram Enterprises",
                    "upiId" to "jsrenterprises@upi",
                    "upiMerchantName" to "Jay Shree Ram Enterprises",
                    "supportPhone" to "+91 98765 43210",
                    "supportEmail" to PRIMARY_ADMIN_EMAIL,
                    "address" to "Shop 12, Main Heritage Market, Ayodhya, Uttar Pradesh - 224123",
                    "gstin" to "09ABCDE1234F1Z5",
                    "businessHours" to "Mon - Sat • 9:00 AM - 8:00 PM IST",
                    "deliveryFeePaise" to 4900L,
                    "freeDeliveryAbovePaise" to 99900L,
                    "updatedAt" to ts
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "starter_catalog")
            Result.failure(e)
        }
    }
}
