package com.example.trifhop.data.repository

import com.example.trifhop.data.network.ApiService
import com.example.trifhop.data.network.CouponValidationRequest

class CouponRepository(private val apiService: ApiService) {
    suspend fun validate(token: String, code: String, subtotal: Int): Result<Int> = runCatching {
        val response = apiService.validateCoupon(
            "Bearer $token",
            CouponValidationRequest(code.trim(), subtotal)
        )
        if (response.isSuccessful && response.body()?.success == true) {
            response.body()?.data?.discountAmount ?: error("Diskon tidak tersedia")
        } else {
            error(response.body()?.message ?: "Kupon tidak valid")
        }
    }
}