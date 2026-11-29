package com.example.trifhop.data.repository

import com.example.trifhop.data.model.User
import com.example.trifhop.data.network.ApiService

class ProfileRepository(private val apiService: ApiService) {

    suspend fun getProfile(token: String): Result<User> {
        return try {
            val response = apiService.getProfile("Bearer $token")
            if (response.isSuccessful && response.body()?.success == true) {
                val user = response.body()?.data
                if (user != null) {
                    Result.success(user)
                } else {
                    Result.failure(Exception("Data profil kosong"))
                }
            } else {
                Result.failure(Exception("Gagal memuat profil (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
