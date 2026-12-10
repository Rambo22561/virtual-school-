package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ImageEncodingUtils {

    private const val MAX_DIMENSION_PX = 224
    private const val MAX_BASE64_LENGTH = 140_000

    suspend fun encodeLogoToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image"))

            val width = boundsOptions.outWidth
            val height = boundsOptions.outHeight
            if (width <= 0 || height <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Unsupported image format"))
            }

            var sampleSize = 1
            while (width / sampleSize > MAX_DIMENSION_PX * 2 || height / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val sampled = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext Result.failure(IllegalStateException("Failed to decode selected image"))

            val scale = minOf(
                MAX_DIMENSION_PX.toFloat() / sampled.width,
                MAX_DIMENSION_PX.toFloat() / sampled.height,
                1f
            )
            val targetW = (sampled.width * scale).toInt().coerceAtLeast(1)
            val targetH = (sampled.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (targetW != sampled.width || targetH != sampled.height) {
                Bitmap.createScaledBitmap(sampled, targetW, targetH, true).also {
                    if (it !== sampled) sampled.recycle()
                }
            } else {
                sampled
            }

            var quality = 85
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val bytes = out.toByteArray()
                encoded = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                quality -= 10
            } while (encoded.length > MAX_BASE64_LENGTH && quality >= 35)

            scaled.recycle()

            if (encoded.length > MAX_BASE64_LENGTH) {
                return@withContext Result.failure(IllegalArgumentException("Logo image is too large. Please pick a simpler image."))
            }

            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeBase64ToImageBitmap(raw: String?): ImageBitmap? {
        if (raw.isNullOrBlank()) return null
        return try {
            val pureBase64 = raw.substringAfter("base64,", raw)
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
