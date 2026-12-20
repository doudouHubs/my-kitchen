package com.jiating.caidan.data.vision

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object JpegCompressor {
    fun compress(
        jpegBytes: ByteArray,
        maxSide: Int = 1280,
        quality: Int = 70,
        rotationDegrees: Int = 0,
    ): ByteArray {
        val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
            ?: return jpegBytes
        val oriented = if (rotationDegrees % 360 == 0) {
            decoded
        } else {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                .also { if (it !== decoded) decoded.recycle() }
        }
        val longest = max(oriented.width, oriented.height)
        val scaled = if (longest <= maxSide) {
            oriented
        } else {
            val ratio = maxSide.toFloat() / longest
            val w = (oriented.width * ratio).roundToInt().coerceAtLeast(1)
            val h = (oriented.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, w, h, true)
                .also { if (it !== oriented) oriented.recycle() }
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), out)
        if (scaled !== oriented && !scaled.isRecycled) scaled.recycle()
        if (!oriented.isRecycled && oriented !== decoded) oriented.recycle()
        return out.toByteArray()
    }

    fun fromBitmap(
        bitmap: Bitmap,
        maxSide: Int = 1280,
        quality: Int = 70,
    ): ByteArray {
        val longest = max(bitmap.width, bitmap.height)
        val scaled = if (longest <= maxSide) {
            bitmap
        } else {
            val ratio = maxSide.toFloat() / longest
            val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
            val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, w, h, true)
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), out)
        if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
        return out.toByteArray()
    }
}
