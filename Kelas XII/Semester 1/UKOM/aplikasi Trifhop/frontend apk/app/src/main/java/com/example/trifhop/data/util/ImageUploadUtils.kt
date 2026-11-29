package com.example.trifhop.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

/**
 * Utilitas unggah gambar: mengecilkan & mengompres foto sebelum dikirim
 * agar tidak ditolak server karena ukuran (maks 5 MB) atau format.
 */
object ImageUploadUtils {

    fun createImagePart(
        context: Context,
        uri: Uri,
        fieldName: String = "image"
    ): MultipartBody.Part? {
        return try {
            val unique = "${System.currentTimeMillis()}_${fieldName.hashCode()}"
            val file = File(context.cacheDir, "trifhop_upload_$unique.jpg")
            val bitmap = decodeSampledBitmap(context, uri)
            FileOutputStream(file).use { output ->
                if (bitmap != null) {
                    val scaled = scaleDownBitmap(bitmap, 1200)
                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, output)
                    if (scaled !== bitmap) scaled.recycle()
                    bitmap.recycle()
                } else {
                    val inputStream = context.contentResolver.openInputStream(uri) ?: return null
                    inputStream.use { it.copyTo(output) }
                }
            }
            val requestBody = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData(fieldName, file.name, requestBody)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= 1200 || bounds.outHeight / (sampleSize * 2) >= 1200) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxSize: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxSize) return bitmap
        val ratio = maxSize.toFloat() / longest
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
