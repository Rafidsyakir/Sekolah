package com.example.trifhop.data.repository

import com.example.trifhop.data.network.ApiService
import com.example.trifhop.data.network.ProductReview
import com.example.trifhop.data.network.ReviewRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

class ReviewRepository(private val apiService: ApiService) {
    suspend fun getProductReviews(productId: Int): Result<List<ProductReview>> = runCatching {
        val response = apiService.getProductReviews(productId)
        if (response.isSuccessful && response.body()?.success == true) {
            response.body()?.data?.reviews ?: emptyList()
        } else {
            error(response.body()?.message ?: "Gagal memuat review")
        }
    }

    suspend fun submitReview(
        token: String,
        productId: Int,
        rating: Int,
        comment: String?
    ): Result<ProductReview> = runCatching {
        val response = apiService.createProductReview(
            token = "Bearer $token",
            productId = productId,
            request = ReviewRequest(rating, comment)
        )
        if (response.isSuccessful && response.body()?.success == true) {
            response.body()?.data ?: error("Review tidak tersedia")
        } else {
            error(response.body()?.message ?: "Gagal menyimpan review")
        }
    }

    suspend fun submitReviewWithImages(
        token: String,
        productId: Int,
        rating: Int,
        comment: String?,
        images: List<MultipartBody.Part>
    ): Result<ProductReview> = runCatching {
        val response = apiService.createProductReviewWithImages(
            token = "Bearer $token",
            productId = productId,
            rating = rating.toString().toRequestBody("text/plain".toMediaTypeOrNull()),
            comment = comment?.toRequestBody("text/plain".toMediaTypeOrNull()),
            images = images
        )
        if (response.isSuccessful && response.body()?.success == true) {
            response.body()?.data ?: error("Review tidak tersedia")
        } else {
            error(response.body()?.message ?: "Gagal menyimpan review")
        }
    }
}