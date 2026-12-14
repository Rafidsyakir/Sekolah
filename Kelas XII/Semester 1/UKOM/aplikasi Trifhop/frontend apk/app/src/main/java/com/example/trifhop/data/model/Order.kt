package com.example.trifhop.data.model

import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class Order(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("invoice_code")
    val invoiceCode: String,
    
    @SerializedName("total_price")
    val totalPrice: Double,
    
    @SerializedName("status")
    val status: String, // pending, packed, sent, finished, cancelled

    @SerializedName("payment_status")
    val paymentStatus: String? = null,

    @SerializedName("refund_status")
    val refundStatus: String? = null, // manual, processing, succeeded, failed

    @SerializedName("refund_amount")
    val refundAmount: Double? = null,

    @SerializedName("courier")
    val courier: String? = null,

    @SerializedName("courier_service")
    val courierService: String? = null,

    @SerializedName("tracking_number")
    val trackingNumber: String? = null,

    @SerializedName("midtrans_order_id")
    val midtransOrderId: String? = null,

    @SerializedName("midtrans_redirect_url")
    val midtransRedirectUrl: String? = null,
    
    @SerializedName("customer_name")
    val customerName: String,
    
    @SerializedName("customer_phone")
    val customerPhone: String,
    
    @SerializedName("shipping_address")
    val shippingAddress: String,
    
    @SerializedName("ordered_at")
    val orderedAt: String,

    @SerializedName("payment_deadline")
    val paymentDeadline: String? = null,
    
    @SerializedName("created_at")
    val createdAt: String,
    
    @SerializedName("user_id")
    val userId: Int? = null,
    
    @SerializedName("user")
    val user: User? = null,
    
    @SerializedName("details")
    val details: List<TransactionDetail>? = null
)

fun Order.paymentDeadlineMillis(): Long? {
    val value = paymentDeadline ?: return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
    )
    for (pattern in patterns) {
        try {
            val formatter = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                if (pattern.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
            }
            return formatter.parse(value)?.time
        } catch (_: Exception) {
            // Coba pola berikutnya.
        }
    }
    return null
}

fun Order.paymentRemainingAt(nowMillis: Long = System.currentTimeMillis()): Long {
    val deadline = paymentDeadlineMillis() ?: return 0L
    return ((deadline - nowMillis).coerceAtLeast(0L)) / 1000
}

fun Order.paymentCountdownText(nowMillis: Long = System.currentTimeMillis()): String {
    val remaining = paymentRemainingAt(nowMillis)
    if (remaining <= 0) return "Batas pembayaran terlewat"
    val hours = remaining / 3600
    val minutes = (remaining % 3600) / 60
    val seconds = remaining % 60
    return hours.toString().padStart(2, '0') + " : " +
        minutes.toString().padStart(2, '0') + " : " +
        seconds.toString().padStart(2, '0')
}

data class TransactionDetail(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("transaction_id")
    val transactionId: Int,
    
    @SerializedName("product_id")
    val productId: Int,
    
    @SerializedName("price_at_purchase")
    val priceAtPurchase: Double,
    
    @SerializedName("quantity")
    val quantity: Int,

    @SerializedName("variant")
    val variant: String? = null,
    
    @SerializedName("product")
    val product: Product? = null
)

// Request untuk create order - match dengan backend
data class CreateOrderRequest(
    @SerializedName("products")
    val products: List<OrderProduct>,

    @SerializedName("client_order_id")
    val clientOrderId: String? = null,

    @SerializedName("coupon_code")
    val couponCode: String? = null,

    @SerializedName("points_used")
    val pointsUsed: Int = 0,
    
    @SerializedName("customer_name")
    val customerName: String,
    
    @SerializedName("customer_phone")
    val customerPhone: String,
    
    @SerializedName("shipping_address")
    val shippingAddress: String,

    @SerializedName("shipping_fee")
    val shippingFee: Int = 10000,

    // Alamat tersimpan: backend akan memakai alamat ini sebagai alamat kirim
    @SerializedName("address_id")
    val addressId: Int? = null,

    @SerializedName("courier")
    val courier: String? = null,

    @SerializedName("courier_service")
    val courierService: String? = null,

    @SerializedName("shipping_weight")
    val shippingWeight: Int? = null
)

data class CheckoutRequest(
    @SerializedName("order_id")
    val orderId: Int
)

// Hasil create order
data class OrderCreateResult(
    val order: Order
)

data class OrderProduct(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("quantity")
    val quantity: Int,

    @SerializedName("variant")
    val variant: String? = null
)
