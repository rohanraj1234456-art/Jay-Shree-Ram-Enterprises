package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    ORDER_PLACED("Order Placed", 0),
    PAYMENT_CONFIRMED("Payment Confirmed", 1),
    PROCESSING("Processing", 2),
    SHIPPED("Shipped", 3),
    OUT_FOR_DELIVERY("Out for Delivery", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", -1);

    companion object {
        val activeFlow = listOf(
            ORDER_PLACED,
            PAYMENT_CONFIRMED,
            PROCESSING,
            SHIPPED,
            OUT_FOR_DELIVERY,
            DELIVERED
        )

        fun fromRaw(raw: String?): OrderStatus =
            enumValues<OrderStatus>().firstOrNull { it.name == raw } ?: ORDER_PLACED
    }
}

enum class PaymentStatus(val label: String) {
    PENDING_PAYMENT("Awaiting UPI Payment"),
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Payment Verified"),
    FAILED("Payment Failed"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            enumValues<PaymentStatus>().firstOrNull { it.name == raw } ?: PENDING_PAYMENT
    }
}

enum class UpiApp(val displayName: String, val packageName: String?) {
    GPAY("Google Pay", "com.google.android.apps.nbu.paisa.user"),
    PHONEPE("PhonePe", "com.phonepe.app"),
    PAYTM("Paytm", "net.one97.paytm"),
    BHIM("BHIM", "in.org.npci.upiapp"),
    ANY("Any UPI App", null)
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val imageKey: String = "res:pooja",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val pricePaise: Long = 0L,
    val mrpPaise: Long = 0L,
    val stockQty: Long = 0L,
    val unitLabel: String = "1 Unit",
    val sku: String = "",
    val imageUrl: String = "res:pooja",
    val active: Boolean = true,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (mrpPaise > pricePaise && mrpPaise > 0L) {
            (((mrpPaise - pricePaise) * 100L) / mrpPaise).toInt()
        } else 0

    val availableInStock: Boolean
        get() = stockQty > 0L
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountPercent: Long = 0L,
    val flatDiscountPaise: Long = 0L,
    val minOrderPaise: Long = 0L,
    val maxDiscountPaise: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculateDiscountPaise(subtotalPaise: Long): Long {
        if (!active || subtotalPaise < minOrderPaise || subtotalPaise <= 0L) return 0L
        val raw = if (discountPercent > 0L) {
            (subtotalPaise * discountPercent) / 100L
        } else {
            flatDiscountPaise
        }
        val capped = if (maxDiscountPaise > 0L) minOf(raw, maxDiscountPaise) else raw
        return minOf(capped, subtotalPaise)
    }
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    val businessName: String = "Jay Shree Ram Enterprises",
    val upiId: String = "jsrenterprises@upi",
    val upiMerchantName: String = "Jay Shree Ram Enterprises",
    val supportPhone: String = "+91 98765 43210",
    val supportEmail: String = "rohanraj1234456@gmail.com",
    val address: String = "Shop 12, Main Heritage Market, Ayodhya, Uttar Pradesh - 224123",
    val gstin: String = "09ABCDE1234F1Z5",
    val businessHours: String = "Mon - Sat • 9:00 AM - 8:00 PM IST",
    val deliveryFeePaise: Long = 4900L,
    val freeDeliveryAbovePaise: Long = 99900L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Address(
    @DocumentId val id: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formatFull(): String = buildString {
        append(recipientName)
        append(", ")
        append(line1)
        if (line2.isNotBlank()) {
            append(", ")
            append(line2)
        }
        append(", ")
        append(city)
        append(", ")
        append(state)
        append(" - ")
        append(pincode)
        append(" (Ph: ")
        append(phone)
        append(")")
    }
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ResolvedCartItem(
    val product: Product,
    val quantity: Int
) {
    val lineTotalPaise: Long get() = product.pricePaise * quantity.toLong()
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotalPaise: Long = 0L,
    val discountPaise: Long = 0L,
    val deliveryFeePaise: Long = 0L,
    val totalPaise: Long = 0L,
    val couponCode: String = "",
    val paymentMethod: String = "UPI_ONLY",
    val paymentStatus: String = PaymentStatus.PENDING_PAYMENT.name,
    val upiRefId: String = "",
    val status: String = OrderStatus.ORDER_PLACED.name,
    val shippingAddress: String = "",
    val trackingNote: String = "",
    val cancelReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    val parsedItems: List<OrderLineItem>
        get() = items.map { map ->
            OrderLineItem(
                productId = map["productId"] as? String ?: "",
                name = map["name"] as? String ?: "Item",
                pricePaise = (map["pricePaise"] as? Number)?.toLong() ?: 0L,
                quantity = (map["quantity"] as? Number)?.toInt() ?: 1,
                unitLabel = map["unitLabel"] as? String ?: "",
                imageUrl = map["imageUrl"] as? String ?: "res:pooja"
            )
        }
}

data class OrderLineItem(
    val productId: String,
    val name: String,
    val pricePaise: Long,
    val quantity: Int,
    val unitLabel: String,
    val imageUrl: String
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "pricePaise" to pricePaise,
        "quantity" to quantity.toLong(),
        "unitLabel" to unitLabel,
        "imageUrl" to imageUrl
    )
}

fun formatInr(paise: Long): String {
    val rupees = paise / 100.0
    val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    format.maximumFractionDigits = if (paise % 100L == 0L) 0 else 2
    format.minimumFractionDigits = if (paise % 100L == 0L) 0 else 2
    return format.format(rupees)
}

fun formatPaiseDecimal(paise: Long): String {
    val rupees = paise / 100L
    val rem = kotlin.math.abs(paise % 100L)
    return "%d.%02d".format(Locale.US, rupees, rem)
}

fun formatDate(timestamp: Timestamp?): String {
    val date = (timestamp ?: return "Just now").toDate()
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(date)
}

fun rupeesInputToPaise(input: String): Long? {
    val cleaned = input.trim().replace(",", "").replace("₹", "")
    if (cleaned.isEmpty()) return null
    val parsed = cleaned.toDoubleOrNull() ?: return null
    if (parsed < 0.0) return null
    return kotlin.math.round(parsed * 100.0).toLong()
}
