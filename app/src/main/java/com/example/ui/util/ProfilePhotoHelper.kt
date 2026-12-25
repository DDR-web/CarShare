package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File

object ProfilePhotoHelper {
    private const val MAX_BASE64_LENGTH = 42_000

    fun savePhotoFromUri(context: Context, sourceUri: Uri): String? {
        val destFile = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
        return try {
            val input = context.contentResolver.openInputStream(sourceUri) ?: return null
            input.use { stream ->
                destFile.outputStream().use { output ->
                    stream.copyTo(output)
                }
            }
            // Clean up old avatar files only after the new copy succeeds
            context.filesDir.listFiles { file ->
                file.name.startsWith("profile_avatar_") && file.name != destFile.name
            }?.forEach { it.delete() }
            destFile.absolutePath
        } catch (_: Throwable) {
            destFile.delete()
            null
        }
    }

    fun loadThumbnail(path: String?, maxDim: Int = 256): ImageBitmap? {
        return decodeBitmapScaled(path, maxDim)?.asImageBitmap()
    }

    /**
     * Produces a compact center-cropped JPEG thumbnail encoded as Base64 (~3-8 KB)
     * suitable for syncing across devices in Firestore (Spark free tier, no Storage required).
     */
    fun encodePhotoToBase64Thumbnail(path: String?, maxDim: Int = 96, quality: Int = 72): String? {
        val raw = decodeBitmapScaled(path, maxDim * 2) ?: return null
        return try {
            val side = minOf(raw.width, raw.height)
            val cropX = (raw.width - side) / 2
            val cropY = (raw.height - side) / 2
            val square = Bitmap.createBitmap(raw, cropX, cropY, side, side)
            val scaled = Bitmap.createScaledBitmap(square, maxDim, maxDim, true)
            if (square !== raw && square !== scaled) square.recycle()
            if (raw !== scaled) raw.recycle()

            var q = quality
            var encoded: String? = null
            while (q >= 35) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= MAX_BASE64_LENGTH) {
                    encoded = b64
                    break
                }
                q -= 12
            }
            scaled.recycle()
            encoded
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeBase64Thumbnail(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeBitmapScaled(path: String?, maxDim: Int): Bitmap? {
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
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        } catch (_: Throwable) {
            null
        }
    }
}
