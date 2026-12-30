@file:Suppress("ExifInterface")

package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Crash-safe avatar storage & downsampling helper for Android 11+.
 * Never manually recycles bitmaps that Compose might still be drawing,
 * and saves to a unique timestamped filename so UI refreshes deterministically.
 */
object ProfileImageHelper {
    private const val FILE_PREFIX = "profile_avatar_"
    private const val MAX_DIM_PX = 256

    private class CachedAvatar(val path: String, val bitmap: Bitmap)

    @Volatile
    private var cachedAvatar: CachedAvatar? = null

    suspend fun saveAvatarFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_DIM_PX &&
                bounds.outHeight / (sample * 2) >= MAX_DIM_PX
            ) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext null

            val rotated = applyExifRotation(context, uri, rawBitmap)
            if (rotated !== rawBitmap) rawBitmap.recycle()
            val finalBitmap = centerSquareCrop(rotated, MAX_DIM_PX)
            if (finalBitmap !== rotated) rotated.recycle()

            val fileName = "${FILE_PREFIX}${System.currentTimeMillis()}.jpg"
            val targetFile = File(context.filesDir, fileName)
            FileOutputStream(targetFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }

            // Clean up older avatar files safely
            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(FILE_PREFIX) && file.name != fileName) {
                    runCatching { file.delete() }
                }
            }

            cachedAvatar = CachedAvatar(targetFile.absolutePath, finalBitmap)
            targetFile.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    fun getCachedBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val cached = cachedAvatar
        return if (cached != null && cached.path == path && !cached.bitmap.isRecycled) cached.bitmap else null
    }

    fun loadAvatarBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val cached = getCachedBitmap(path)
        if (cached != null) return cached
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val bmp = BitmapFactory.decodeFile(file.absolutePath)
            if (bmp != null) {
                cachedAvatar = CachedAvatar(path, bmp)
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun clearAvatar(context: Context) {
        context.filesDir.listFiles()?.forEach { file ->
            if (file.name.startsWith(FILE_PREFIX)) {
                runCatching { file.delete() }
            }
        }
        cachedAvatar = null
    }

    private fun applyExifRotation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        return try {
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Throwable) {
            bitmap
        }
    }

    private fun centerSquareCrop(source: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(source.width, source.height).coerceAtLeast(1)
        val x = ((source.width - side) / 2).coerceAtLeast(0)
        val y = ((source.height - side) / 2).coerceAtLeast(0)
        val square = if (x == 0 && y == 0 && side == source.width && side == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, x, y, side, side)
        }
        return if (side > targetSize) {
            val scaled = square.scale(targetSize, targetSize)
            if (square !== source && scaled !== square) square.recycle()
            scaled
        } else {
            square
        }
    }
}
