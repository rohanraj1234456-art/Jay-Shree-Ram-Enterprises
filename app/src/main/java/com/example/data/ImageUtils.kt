package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.R
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {

    val presetImages = listOf(
        "res:pooja" to "Pooja Diya & Thali",
        "res:spices" to "Saffron & Spices",
        "res:brass" to "Brass Decor & Bell",
        "res:hero" to "Heritage Gift Set"
    )

    fun drawableForKey(key: String): Int? = when (key) {
        "res:pooja" -> R.drawable.img_cat_pooja_1797874755860
        "res:spices" -> R.drawable.img_cat_spices_1797874754909
        "res:brass" -> R.drawable.img_cat_brass_1797874755731
        "res:hero" -> R.drawable.img_hero_banner_1797874756152
        else -> null
    }

    fun decodeDataUri(dataUri: String): Bitmap? {
        if (!dataUri.startsWith("data:image/")) return null
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex < 0) return null
        return try {
            val base64 = dataUri.substring(commaIndex + 1)
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            Log.w("ImageUtils", "Failed to decode data URI image", e)
            null
        }
    }

    fun uriToCompressedDataUri(context: Context, uri: Uri, maxDimPx: Int = 480): Result<String> {
        return try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException("Unable to read selected image."))
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return Result.failure(IllegalArgumentException("Unsupported image format."))

            val largest = max(decoded.width, decoded.height)
            val scaled = if (largest > maxDimPx) {
                val ratio = maxDimPx.toFloat() / largest.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else decoded

            var quality = 78
            var outputBytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                outputBytes = out.toByteArray()
                quality -= 12
            } while (outputBytes.size > 110_000 && quality >= 30)

            val encoded = Base64.encodeToString(outputBytes, Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$encoded"
            if (dataUri.length > 195_000) {
                Result.failure(IllegalArgumentException("Image is still too large. Please pick a smaller image."))
            } else {
                Result.success(dataUri)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
