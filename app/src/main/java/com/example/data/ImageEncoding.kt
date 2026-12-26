package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

object ImageEncoding {
    private const val TAG = "ImageEncoding"

    /**
     * Reads a picked Photo Picker / SAF URI and compresses it into a Base64 JPEG string
     * staying well below the Firestore rule size limit (default <= 220,000 chars).
     * Uses ImageDecoder (API 28+) for HEIC/EXIF support with BitmapFactory fallback.
     */
    suspend fun compressUriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        maxBase64Chars: Int = 220_000
    ): Result<String> = withContext(Dispatchers.IO) {
        val tempFile = try {
            File.createTempFile("brindis_pick_", ".img", context.cacheDir)
        } catch (_: Exception) {
            null
        }
        try {
            val resolver = context.contentResolver
            val bitmap: Bitmap = if (tempFile != null) {
                resolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(
                    IllegalStateException("No se pudo abrir la foto seleccionada.")
                )
                if (tempFile.length() == 0L) {
                    return@withContext Result.failure(
                        IllegalStateException("El archivo de imagen está vacío.")
                    )
                }
                decodeFromFile(tempFile, maxDimension)
                    ?: decodeFromUriFallback(context, uri, maxDimension)
            } else {
                decodeFromUriFallback(context, uri, maxDimension)
            } ?: return@withContext Result.failure(
                IllegalStateException("Formato de foto no compatible.")
            )

            // Ensure software-backed mutable/readable bitmap before JPEG compression
            val safeBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                bitmap.config == Bitmap.Config.HARDWARE
            ) {
                val copy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
                bitmap.recycle()
                copy ?: return@withContext Result.failure(
                    IllegalStateException("No se pudo convertir la foto.")
                )
            } else {
                bitmap
            }

            val encoded = encodeBitmapBounded(safeBitmap, maxDimension, maxBase64Chars)
            safeBitmap.recycle()

            if (encoded.isEmpty() || encoded.length > maxBase64Chars) {
                Result.failure(IllegalStateException("La imagen es demasiado pesada."))
            } else {
                Result.success(encoded)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to compress picked photo uri=$uri", e)
            Result.failure(e)
        } finally {
            try {
                tempFile?.delete()
            } catch (_: Exception) {
                // Ignore temp cleanup failures
            }
        }
    }

    private fun decodeFromFile(file: File, maxDimension: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(file)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val largest = max(w, h)
                    if (largest > maxDimension && largest > 0) {
                        val scale = maxDimension.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "ImageDecoder failed on temp file, falling back to BitmapFactory", e)
            }
        }
        return decodeFileWithBitmapFactory(file, maxDimension)
    }

    private fun decodeFromUriFallback(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val largest = max(info.size.width, info.size.height)
                    if (largest > maxDimension && largest > 0) {
                        val scale = maxDimension.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "ImageDecoder failed on URI, trying BitmapFactory stream", e)
            }
        }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            if (largest > 0) {
                while (largest / (sampleSize * 2) >= maxDimension) {
                    sampleSize *= 2
                }
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (e: Exception) {
            Log.w(TAG, "BitmapFactory stream fallback failed", e)
            null
        }
    }

    private fun decodeFileWithBitmapFactory(file: File, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            if (largest > 0) {
                while (largest / (sampleSize * 2) >= maxDimension) {
                    sampleSize *= 2
                }
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (e: Exception) {
            Log.w(TAG, "BitmapFactory.decodeFile failed", e)
            null
        }
    }

    /**
     * Creates a smaller thumbnail Base64 string from a full Base64 photo
     * so the outings feed scrolls smoothly and respects the 140,000 char cover limit.
     */
    fun createCoverThumbnail(
        fullBase64: String,
        maxDimension: Int = 420,
        maxBase64Chars: Int = 100_000
    ): String? {
        return try {
            val bytes = Base64.decode(fullBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val encoded = encodeBitmapBounded(bitmap, maxDimension, maxBase64Chars)
            bitmap.recycle()
            encoded.takeIf { it.isNotEmpty() && it.length <= maxBase64Chars }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64ToBytes(base64: String?): ByteArray? {
        if (base64.isNullOrBlank()) return null
        return try {
            Base64.decode(base64, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeBitmapBounded(
        source: Bitmap,
        initialMaxDimension: Int,
        maxBase64Chars: Int
    ): String {
        val baos = ByteArrayOutputStream()
        val dimensions = listOf(initialMaxDimension, 560, 440, 340, 260)
            .filter { it <= initialMaxDimension }
            .distinct()
            .ifEmpty { listOf(initialMaxDimension) }
        val qualities = listOf(80, 68, 56, 44, 34)

        var lastEncoded = ""
        for (targetDim in dimensions) {
            val currentMax = max(source.width, source.height)
            val scaled = if (currentMax > targetDim && currentMax > 0) {
                val scale = targetDim.toFloat() / currentMax.toFloat()
                val w = (source.width * scale).roundToInt().coerceAtLeast(1)
                val h = (source.height * scale).roundToInt().coerceAtLeast(1)
                source.scale(w, h)
            } else {
                source
            }

            try {
                for (q in qualities) {
                    baos.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    lastEncoded = b64
                    if (b64.isNotEmpty() && b64.length <= maxBase64Chars) {
                        return b64
                    }
                }
            } finally {
                if (scaled !== source) {
                    scaled.recycle()
                }
            }
        }
        return lastEncoded
    }
}
