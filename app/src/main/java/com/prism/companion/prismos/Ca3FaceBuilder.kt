package com.prism.companion.prismos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.roundToInt

/** Local CA3 template patcher based on the documented KaHa image-table layout. */
object Ca3FaceBuilder {
    private data class Entry(val offset: Int, val width: Int, val height: Int, val alpha: Boolean)

    fun validateTemplate(template: ByteArray) {
        require(template.size >= 0x233) { "CA3 template is truncated" }
        require(template[0] == 0x03.toByte() && template[1] == 0.toByte()) { "Not a KaHa face template" }
        require(u32(template, 2) == template.size) { "Template size header mismatch" }
        require(u16(template, 6) == 0x60E1) { "Template is not the CA3 device family" }
        val background = entry(template, 1)
        require(background.width == 368 && background.height == 448 && !background.alpha) {
            "Expected the WA37V1 CA3 368×448 background slot"
        }
        validateEntry(template, entry(template, 0))
        validateEntry(template, background)
        for (index in 2..33) {
            val digit = entry(template, index)
            validateEntry(template, digit)
            require(digit.alpha) { "CA3 digit and date glyphs must use alpha pixels" }
        }
    }

    fun build(template: ByteArray, imageBytes: ByteArray, accentIndex: Int = 0): ByteArray {
        validateTemplate(template)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 368 && bounds.outHeight / (sample * 2) >= 448) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val source = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
            ?: throw IllegalArgumentException("The selected image could not be decoded")
        val output = template.copyOf()
        try {
            paintEntry(output, 1, source)
            paintEntry(output, 0, source)
            tintDigits(output, accentIndex)
        } finally {
            source.recycle()
        }
        return output
    }

    private fun entry(bytes: ByteArray, index: Int): Entry {
        val p = 12 + 12 * index
        val offset = u32(bytes, p)
        val width = u16(bytes, p + 4)
        val height = u16(bytes, p + 6)
        val size = u32(bytes, p + 8)
        return Entry(offset, width, height, size and 0x80000000.toInt() != 0)
    }

    private fun validateEntry(bytes: ByteArray, e: Entry) {
        val bytesPerPixel = if (e.alpha) 3 else 2
        val end = e.offset.toLong() + e.width.toLong() * e.height * bytesPerPixel
        require(e.width > 0 && e.height > 0 && e.offset >= 0 && end <= bytes.size) {
            "Template image table contains an invalid image slot"
        }
    }

    private fun paintEntry(template: ByteArray, index: Int, source: Bitmap) {
        val e = entry(template, index)
        require(!e.alpha) { "CA3 background slot unexpectedly has alpha" }
        val fitted = centerCrop(source, e.width, e.height)
        val canvasBitmap = Bitmap.createBitmap(e.width, e.height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(canvasBitmap)
            canvas.drawColor(android.graphics.Color.BLACK)
            canvas.drawBitmap(fitted, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG))
            val pixels = IntArray(e.width * e.height)
            canvasBitmap.getPixels(pixels, 0, e.width, 0, 0, e.width, e.height)
            var p = e.offset
            pixels.forEach { color ->
                val r = (color shr 16) and 0xff
                val g = (color shr 8) and 0xff
                val b = color and 0xff
                val rgb565 = ((r and 0xF8) shl 8) or ((g and 0xFC) shl 3) or (b shr 3)
                template[p++] = (rgb565 shr 8).toByte()
                template[p++] = rgb565.toByte()
            }
        } finally {
            if (fitted !== source) fitted.recycle()
            canvasBitmap.recycle()
        }
    }

    private fun centerCrop(source: Bitmap, width: Int, height: Int): Bitmap {
        val scale = max(width.toFloat() / source.width, height.toFloat() / source.height)
        val scaledWidth = (source.width * scale).roundToInt().coerceAtLeast(width)
        val scaledHeight = (source.height * scale).roundToInt().coerceAtLeast(height)
        val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
        val left = (scaledWidth - width) / 2
        val top = (scaledHeight - height) / 2
        val cropped = Bitmap.createBitmap(scaled, left, top, width, height)
        if (scaled !== source && scaled !== cropped) scaled.recycle()
        return cropped
    }

    private fun tintDigits(template: ByteArray, accentIndex: Int) {
        val colors = listOf(
            0xFF171717.toInt(), 0xFF4B72C2.toInt(), 0xFF2E8067.toInt(),
            0xFF9A6AAB.toInt(), 0xFFB06A43.toInt(),
        )
        val color = colors.getOrElse(accentIndex) { colors.first() }
        val r = (color shr 16) and 0xff
        val g = (color shr 8) and 0xff
        val b = color and 0xff
        val rgb565 = ((r and 0xF8) shl 8) or ((g and 0xFC) shl 3) or (b shr 3)
        for (index in 2..33) {
            val e = entry(template, index)
            if (!e.alpha) continue
            var p = e.offset
            val end = p + e.width * e.height * 3
            while (p + 2 < end) {
                template[p + 1] = (rgb565 shr 8).toByte()
                template[p + 2] = rgb565.toByte()
                p += 3
            }
        }
    }

    private fun u16(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xff) or ((bytes[offset + 1].toInt() and 0xff) shl 8)

    private fun u32(bytes: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
}
