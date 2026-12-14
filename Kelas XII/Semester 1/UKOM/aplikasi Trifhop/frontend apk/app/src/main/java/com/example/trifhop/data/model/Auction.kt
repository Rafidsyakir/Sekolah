package com.example.trifhop.data.model

import com.google.gson.annotations.SerializedName
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class Auction(
    val id: Int,
    @SerializedName("product_id") val productId: Int,
    @SerializedName("seller_id") val sellerId: Int,
    @SerializedName("start_price") val startPrice: Long = 0,
    @SerializedName("current_price") val currentPrice: Long = 0,
    @SerializedName("min_increment") val minIncrement: Long = 0,
    @SerializedName("buyout_price") val buyoutPrice: Long? = null,
    @SerializedName("duration_days") val durationDays: Int = 0,
    val status: String = "pending_review",
    @SerializedName("status_label") val statusLabel: String = "",
    val round: Int = 1,
    @SerializedName("bids_count") val bidsCount: Int = 0,
    @SerializedName("starts_at") val startsAt: String? = null,
    @SerializedName("ends_at") val endsAt: String? = null,
    @SerializedName("closed_at") val closedAt: String? = null,
    @SerializedName("remaining_seconds") val remainingSeconds: Long = 0,
    @SerializedName("server_time") val serverTime: String? = null,
    @SerializedName("ends_at_epoch") val endsAtEpoch: Long? = null,
    @SerializedName("min_next_bid") val minNextBid: Long = 0,
    @SerializedName("shipping_estimate") val shippingEstimate: Long = 20000,
    @SerializedName("total_with_shipping") val totalWithShipping: Long = 0,
    @SerializedName("extension_count") val extensionCount: Int = 0,
    @SerializedName("order_id") val orderId: Int? = null,
    @SerializedName("payment_deadline") val paymentDeadline: String? = null,
    @SerializedName("shipping_address") val shippingAddress: String? = null,
    @SerializedName("shipping_recipient") val shippingRecipient: String? = null,
    @SerializedName("order_payment_status") val orderPaymentStatus: String? = null,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("cancellation_reason") val cancellationReason: String? = null,
    @SerializedName("cancelled_at") val cancelledAt: String? = null,
    @SerializedName("can_relist") val canRelist: Boolean = false,
    @SerializedName("can_bid") val canBid: Boolean = false,
    @SerializedName("is_seller") val isSeller: Boolean = false,
    @SerializedName("is_leading") val isLeading: Boolean = false,
    @SerializedName("is_winner") val isWinner: Boolean = false,
    @SerializedName("viewer_id") val viewerId: Int? = null,
    @SerializedName("is_watching") val isWatching: Boolean = false,
    @SerializedName("my_status") val myStatus: String? = null,
    @SerializedName("my_bid") val myBid: AuctionBid? = null,
    @SerializedName("current_winner") val currentWinner: AuctionUser? = null,
    val winner: AuctionUser? = null,
    val product: Product? = null,
    val seller: SellerInfo? = null,
    val bids: List<AuctionBid> = emptyList(),
    @SerializedName("created_at") val createdAt: String? = null
) {
    fun formattedPrice(): String = formatRupiah(currentPrice)
    fun formattedStartPrice(): String = formatRupiah(startPrice)
    fun formattedMinNextBid(): String = formatRupiah(minNextBid)
    fun formattedBuyout(): String? = buyoutPrice?.let { formatRupiah(it) }
    fun formattedShipping(): String = formatRupiah(shippingEstimate)
    fun formattedTotal(): String = formatRupiah(totalWithShipping)

    fun remainingAt(nowMillis: Long = System.currentTimeMillis()): Long {
        val endEpoch = endsAtEpoch
        return if (endEpoch != null) ((endEpoch - nowMillis).coerceAtLeast(0L)) / 1000 else remainingSeconds
    }

    fun isLive(nowMillis: Long = System.currentTimeMillis()): Boolean = status == "active" && remainingAt(nowMillis) > 0
    fun isEnded(): Boolean = status in listOf("ended", "sold", "unsold", "cancelled")
    fun statusColor(): Long = when {
        isLive() -> 0xFF16A34A
        status == "pending_review" -> 0xFFF59E0B
        status == "rejected" || status == "cancelled" -> 0xFFDC2626
        status == "sold" -> 0xFF16A34A
        status == "ended" -> 0xFFF59E0B
        status == "unsold" -> 0xFF64748B
        else -> 0xFF2563EB
    }

    fun countdownText(nowMillis: Long = System.currentTimeMillis()): String {
        val remaining = remainingAt(nowMillis)
        if (remaining <= 0) return "Lelang berakhir"
        val days = remaining / 86400
        val hours = (remaining % 86400) / 3600
        val minutes = (remaining % 3600) / 60
        val seconds = remaining % 60
        return when {
            days > 0 -> "$days hari " + twoDigits(hours) + " jam"
            hours > 0 -> twoDigits(hours) + " : " + twoDigits(minutes) + " : " + twoDigits(seconds)
            else -> twoDigits(minutes) + " : " + twoDigits(seconds)
        }
    }


    fun paymentDeadlineMillis(): Long? {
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

    fun paymentRemainingAt(nowMillis: Long = System.currentTimeMillis()): Long {
        val deadline = paymentDeadlineMillis() ?: return 0L
        return ((deadline - nowMillis).coerceAtLeast(0L)) / 1000
    }

    fun paymentCountdownText(nowMillis: Long = System.currentTimeMillis()): String {
        val remaining = paymentRemainingAt(nowMillis)
        if (remaining <= 0) return "Batas pembayaran terlewat"
        val days = remaining / 86400
        val hours = (remaining % 86400) / 3600
        val minutes = (remaining % 3600) / 60
        val seconds = remaining % 60
        return when {
            days > 0 -> "$days hari " + twoDigits(hours) + " jam"
            hours > 0 -> twoDigits(hours) + " : " + twoDigits(minutes) + " : " + twoDigits(seconds)
            else -> twoDigits(minutes) + " : " + twoDigits(seconds)
        }
    }

    fun paymentDeadlineText(): String? {
        val millis = paymentDeadlineMillis() ?: return null
        return try {
            SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(millis)
        } catch (_: Exception) {
            null
        }
    }

    fun isPaid(): Boolean = orderPaymentStatus?.lowercase(Locale.US) in
        setOf("paid", "settlement", "capture", "success", "settled")

    fun canRelistNow(): Boolean = canRelist && status in setOf("unsold", "cancelled")

    private fun twoDigits(value: Long): String = value.toString().padStart(2, '0')

    private fun formatRupiah(value: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return "Rp " + formatter.format(value)
    }
}

data class AuctionBid(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("user_name") val userName: String = "",
    val amount: Long = 0,
    val status: String = "active",
    @SerializedName("is_buyout") val isBuyout: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AuctionUser(
    val id: Int = 0,
    val name: String = ""
)

data class AuctionBidRequest(val amount: Long)

data class AuctionAddressRequest(@SerializedName("address_id") val addressId: Int)

data class AuctionWatchData(
    @SerializedName("is_watching") val isWatching: Boolean = false
)

data class AuctionListResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: List<Auction> = emptyList()
)

data class AuctionDetailResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: Auction? = null
)

data class AuctionActionResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: Auction? = null
)

data class AuctionWatchResponse(
    val success: Boolean = false,
    val message: String = "",
    val data: AuctionWatchData? = null
)