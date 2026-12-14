/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import coil3.imageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.future
import kotlin.time.Duration.Companion.milliseconds

class CoilBitmapLoader(
    private val context: Context,
    private val scope: CoroutineScope,
) : BitmapLoader {
    override fun supportsMimeType(mimeType: String): Boolean = mimeType.startsWith("image/")

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        scope.future(Dispatchers.IO) {
            if (data.isEmpty()) {
                throw IllegalArgumentException("Empty image data")
            }

            BitmapFactory.decodeByteArray(data, 0, data.size)
                ?: throw IllegalStateException("Could not decode image data")
        }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        scope.future(Dispatchers.IO) {
            val targetSize = 256
            val attempts = 3
            var lastException: Throwable? = null
            for (attempt in 1..attempts) {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(uri.toString())
                        .allowHardware(false)
                        .size(targetSize, targetSize)
                        .build()

                    when (val result = context.imageLoader.execute(request)) {
                        is SuccessResult -> {
                            val bitmap = result.image.toBitmap()
                            val formattedBitmap =
                                if (bitmap.config != Bitmap.Config.ARGB_8888) {
                                    bitmap.copy(Bitmap.Config.ARGB_8888, false)
                                } else {
                                    bitmap
                                }
                            return@future formattedBitmap
                        }

                        is ErrorResult -> {
                            lastException = result.throwable
                            reportException(result.throwable)
                        }
                    }
                } catch (e: Exception) {
                    lastException = e
                    reportException(e)
                }

                if (attempt < attempts) {
                    delay((250L * attempt).milliseconds)
                }
            }
            throw lastException ?: IllegalStateException("Could not load bitmap for uri=$uri")
        }
}
