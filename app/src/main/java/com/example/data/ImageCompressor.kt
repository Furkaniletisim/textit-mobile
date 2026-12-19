package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageCompressor {
    private const val MAX_DIM = 720
    private const val MAX_DATA_URI_CHARS = 220_000

    suspend fun compressUriToDataUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val longest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (longest / sampleSize > MAX_DIM * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val scaled = scaleBitmap(raw, MAX_DIM)
            val result = encodeUnderLimit(scaled)
            if (scaled !== raw) raw.recycle()
            scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

    suspend fun compressBitmapToDataUri(bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        try {
            val scaled = scaleBitmap(bitmap, MAX_DIM)
            val result = encodeUnderLimit(scaled)
            if (scaled !== bitmap) scaled.recycle()
            result
        } catch (_: Exception) {
            null
        }
    }

    fun decodeDataUri(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        return try {
            val comma = dataUri.indexOf(',')
            val b64 = if (comma >= 0) dataUri.substring(comma + 1) else dataUri
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun encodeUnderLimit(bitmap: Bitmap): String? {
        val out = ByteArrayOutputStream()
        var quality = 72
        while (quality >= 25) {
            out.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val encoded = "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= MAX_DATA_URI_CHARS) return encoded
            quality -= 12
        }
        return null
    }
}
