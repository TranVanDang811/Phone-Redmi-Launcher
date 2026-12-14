package com.dang.launcher.core.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Copies and downsamples a user-selected header background image into app-private
 * storage so it remains available offline without requiring persistent URI permissions.
 */
object HeaderImageStorage {

    private const val HEADER_BG_FILENAME = "header_background.jpg"
    private const val MAX_DIMENSION_PX = 1280

    suspend fun saveFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while (
                bounds.outWidth / sampleSize > MAX_DIMENSION_PX ||
                bounds.outHeight / sampleSize > MAX_DIMENSION_PX
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val outFile = File(context.filesDir, HEADER_BG_FILENAME)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun deleteSavedImage(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, HEADER_BG_FILENAME)
            if (file.exists()) file.delete()
        }
    }
}
