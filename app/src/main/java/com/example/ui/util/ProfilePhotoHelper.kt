package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

object ProfilePhotoHelper {
    fun savePhotoFromUri(context: Context, sourceUri: Uri): String? {
        return try {
            // Clean up old avatar files in internal storage
            context.filesDir.listFiles { file -> file.name.startsWith("profile_avatar_") }?.forEach { it.delete() }

            val destFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    fun loadThumbnail(path: String?, maxDim: Int = 256): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null

        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
            val w = boundsOptions.outWidth
            val h = boundsOptions.outHeight
            if (w <= 0 || h <= 0) return null

            var inSampleSize = 1
            while (w / inSampleSize > maxDim || h / inSampleSize > maxDim) {
                inSampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}
