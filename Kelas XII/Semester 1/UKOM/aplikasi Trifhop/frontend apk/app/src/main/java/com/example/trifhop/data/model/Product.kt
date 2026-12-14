package com.example.trifhop.data.model

import com.google.gson.annotations.SerializedName
import java.text.NumberFormat
import java.util.Locale

/**
 * Model Product - Sesuai dengan API response Laravel
 */
data class Product(
    val id: Int,
    val name: String,
    val price: Double, // Harga dalam Rupiah (DECIMAL di database)
    val description: String,
    val condition: String,
    val size: String,
    val status: String,
    val stock: Int,
    val weight: Int = 500,

    @SerializedName("brand")
    val brand: String? = null,

    @SerializedName("color")
    val color: String? = null,

    @SerializedName("image_url")
    val imageUrl: String,

    @SerializedName("additional_images")
    val additionalImages: List<String> = emptyList(),

    @SerializedName("variants")
    val variants: List<String> = emptyList(),

    @SerializedName("absolute_additional_images")
    val absoluteAdditionalImages: List<String> = emptyList(),

    @SerializedName("category_id")
    val categoryId: Int,

    @SerializedName("user_id")
    val userId: Int? = null,

    @SerializedName("review_status")
    val reviewStatus: String = "approved",

    @SerializedName("sale_type")
    val saleType: String = "fixed",

    @SerializedName("auction_id")
    val auctionId: Int? = null,

    @SerializedName("rejection_reason")
    val rejectionReason: String? = null,

    @SerializedName("created_at")
    val createdAt: String? = null,

    @SerializedName("updated_at")
    val updatedAt: String? = null,

    // Relasi (optional, akan diisi jika include category)
    val category: Category? = null,

    // Relasi penjual (optional)
    val seller: SellerInfo? = null,

    @SerializedName("sold_count")
    val soldCount: Int = 0,

    @SerializedName("sale_status")
    val saleStatus: String = "not_sold",

    @SerializedName("sale_message")
    val saleMessage: String = "Belum ada pembelian",

    @SerializedName("order_status")
    val orderStatus: String? = null,

    @SerializedName("sold_at")
    val soldAt: String? = null,

    @SerializedName("is_credited")
    val isCredited: Boolean = false,

    @SerializedName("credited_amount")
    val creditedAmount: Double = 0.0
) {
    /**
     * Helper function untuk mendapatkan URL gambar lengkap
     */
    fun getFullImageUrl(baseUrl: String): String {
        val raw = imageUrl.orEmpty()
        return if (raw.startsWith("http")) {
            raw
        } else {
            "${baseUrl.removeSuffix("/")}/${raw.removePrefix("/")}"
        }
    }

    /**
     * Get all image URLs (main + additional) as full URLs
     */
    fun getAllImageUrls(baseUrl: String): List<String> {
        val urls = mutableListOf<String>()
        urls.add(getFullImageUrl(baseUrl))
        
        // Use absolute_additional_images if available, otherwise build from additional_images
        val additional = if (absoluteAdditionalImages.orEmpty().isNotEmpty()) {
            absoluteAdditionalImages.orEmpty()
        } else {
            additionalImages.orEmpty().filterNotNull().map {
                if (it.startsWith("http")) it else "${baseUrl.removeSuffix("/")}/${it.removePrefix("/")}"
            }
        }
        urls.addAll(additional)
        return urls
    }

    /**
     * Helper function untuk format harga ke Rupiah
     */
    fun getFormattedPrice(): String {
        val formatter = NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return "Rp ${formatter.format(price.toLong())}"
    }

    /**
     * Check if product is available
     */
    fun isAvailable(): Boolean {
        return status == "available" && reviewStatus == "approved" && stock > 0
    }

    fun isPendingReview(): Boolean = reviewStatus == "pending_review"

    fun isRejected(): Boolean = reviewStatus == "rejected"
}

data class SellerInfo(
    val id: Int = 0,
    val name: String = "",
    val badge: String? = null,

    @SerializedName("completed_sales")
    val completedSales: Int = 0,

    @SerializedName("rating_avg")
    val ratingAvg: Double = 0.0
)
