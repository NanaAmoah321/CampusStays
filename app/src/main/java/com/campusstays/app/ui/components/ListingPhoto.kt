package com.campusstays.app.ui.components

import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** Keep a single JPEG safely below the Firestore document size limit. */
suspend fun encodeListingPhoto(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val ratio = minOf(1.0, 1000.0 / maxOf(info.size.width, info.size.height))
            decoder.setTargetSize(maxOf(1, (info.size.width * ratio).toInt()), maxOf(1, (info.size.height * ratio).toInt()))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1000) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Unable to decode photo")
    }
    try {
        val stream = ByteArrayOutputStream()
        var quality = 85
        do {
            stream.reset()
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream))
            quality -= 10
        } while (stream.size() > 280000 && quality >= 25)
        require(stream.size() <= 280000) { "Photo is too large" }
        Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    } finally {
        bitmap.recycle()
    }
}