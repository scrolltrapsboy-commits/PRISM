package com.prism.companion.prismos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import java.io.ByteArrayOutputStream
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

    fun build(template: ByteArray, imageBytes: ByteArray, accentIndex: Int = 0, brightness: Float = 1f, contrast: Float = 1f, saturation: Float = 1f, zoom: Float = 1f, offsetX: Float = 0f, offsetY: Float = 0f, glassOpacity: Float = 0f): ByteArray {
        validateTemplate(template)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) > 736 || bounds.outHeight / (sample * 2) > 896) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val source = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
            ?: throw IllegalArgumentException("The selected image could not be decoded")
        val output = template.copyOf()
        try {
            paintEntry(output, 1, source, brightness, contrast, saturation, zoom, offsetX, offsetY, glassOpacity)
            paintEntry(output, 0, source, brightness, contrast, saturation, zoom, offsetX, offsetY, glassOpacity)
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

    /** Creates a CA3-installable liquid-glass artwork from an in-app preset. */
    fun buildPreset(template: ByteArray, designName: String, accentIndex: Int = 0, paletteIndex: Int = 0, glassOpacity: Float = 0.45f): ByteArray {
        validateTemplate(template)
        val bitmap = Bitmap.createBitmap(368, 448, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val palettes = arrayOf(
                intArrayOf(0xFF050914.toInt(), 0xFF183A55.toInt(), 0xFF6B91A8.toInt()),
                intArrayOf(0xFF090A18.toInt(), 0xFF33265D.toInt(), 0xFF8D6FAE.toInt()),
                intArrayOf(0xFF061A18.toInt(), 0xFF145B56.toInt(), 0xFF8ABEB0.toInt()),
                intArrayOf(0xFF111318.toInt(), 0xFF414B5A.toInt(), 0xFFB8C5D4.toInt()),
                intArrayOf(0xFF180C22.toInt(), 0xFF633B73.toInt(), 0xFFD19BC8.toInt()),
                intArrayOf(0xFF07121F.toInt(), 0xFF174D72.toInt(), 0xFF68C5D5.toInt()),
                intArrayOf(0xFF1B1010.toInt(), 0xFF70412E.toInt(), 0xFFE1A878.toInt()),
                intArrayOf(0xFF080E19.toInt(), 0xFF283C6A.toInt(), 0xFF8AA5E8.toInt()),
                intArrayOf(0xFF061B20.toInt(), 0xFF167C83.toInt(), 0xFF9CE8D8.toInt()),
                intArrayOf(0xFF05070D.toInt(), 0xFF252B3A.toInt(), 0xFF8B93A7.toInt()),
                intArrayOf(0xFF1A1018.toInt(), 0xFF78465F.toInt(), 0xFFF0B6C8.toInt()),
                intArrayOf(0xFF071522.toInt(), 0xFF245B82.toInt(), 0xFFB7E6F5.toInt()),
                intArrayOf(0xFF190B18.toInt(), 0xFF6A2858.toInt(), 0xFFE5A7D4.toInt()),
                intArrayOf(0xFF171710.toInt(), 0xFF75633B.toInt(), 0xFFE7D6A0.toInt()),
                intArrayOf(0xFF0C1017.toInt(), 0xFF3C4C58.toInt(), 0xFFC1D0D7.toInt()),
                intArrayOf(0xFF1A0C18.toInt(), 0xFF804B48.toInt(), 0xFFF2B18B.toInt()),
            )
            val palette = palettes[paletteIndex.coerceIn(0, palettes.lastIndex)]
            val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 368f, 448f, palette, null, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, 368f, 448f, base)
            val seed = designName.hashCode().toLong().ushr(1)
            val orbX = 75f + (seed % 210L).toFloat()
            val orbY = 95f + ((seed / 11L) % 260L).toFloat()
            val orb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(orbX, orbY, 185f,
                    intArrayOf(0x99FFFFFF.toInt(), 0x44A9DFFF, 0x1175AFFF, 0x00000000),
                    floatArrayOf(0f, 0.32f, 0.68f, 1f), Shader.TileMode.CLAMP)
            }
            canvas.drawCircle(orbX, orbY, 185f, orb)
            val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (((glassOpacity.coerceIn(0.05f, 0.85f) * 255f).roundToInt() shl 24) or 0x00FFFFFF)
                style = Paint.Style.FILL
            }
            val left = 22f + (seed % 28L).toFloat()
            val top = 36f + ((seed / 7L) % 44L).toFloat()
            canvas.drawRoundRect(RectF(left, top, left + 270f, top + 150f), 42f, 42f, glass)
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x66FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
            }
            canvas.drawRoundRect(RectF(left + 1f, top + 1f, left + 269f, top + 149f), 42f, 42f, rim)
            val glassSheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(left, top, left + 210f, top + 145f,
                    intArrayOf(0x66FFFFFF, 0x18FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(left + 3f, top + 3f, left + 267f, top + 147f), 39f, 39f, glassSheen)
            val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x99FFFFFF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 2.4f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(left + 24f, top + 5f, left + 105f, top + 5f, highlight)
            canvas.drawLine(left + 244f, top + 24f, left + 255f, top + 43f, highlight)
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x55FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
            }
            val ringX = 285f - (seed % 24L).toFloat()
            canvas.drawCircle(ringX, 345f, 82f, ring)
            canvas.drawCircle(ringX, 345f, 104f, ring)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(95f, 375f, 115f,
                    intArrayOf(0x5588DFFF, 0x2288DFFF, 0x00000000), null, Shader.TileMode.CLAMP)
            }
            canvas.drawCircle(95f, 375f, 115f, glow)

            // Each preset gets a distinct, deterministic glass composition rather than
            // only changing the gradient. These remain lightweight, static CA3 artwork.
            val pattern = (seed % 10L).toInt()
            val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = (0x55 shl 24) or (palette[2] and 0x00FFFFFF)
                style = Paint.Style.STROKE
                strokeWidth = 2.1f
            }
            val softDetail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x35FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
            when (pattern) {
                0 -> {
                    for (i in 0..4) {
                        val inset = i * 17f
                        canvas.drawArc(RectF(-100f + inset, 170f + inset, 260f + inset, 530f + inset),
                            205f, 145f, false, detail)
                    }
                }
                1 -> {
                    for (i in 0..6) {
                        val radius = 22f + i * 19f
                        canvas.drawCircle(82f + i * 29f, 290f - (i % 2) * 38f, radius, softDetail)
                    }
                    canvas.drawCircle(280f, 100f, 36f, detail)
                }
                2 -> {
                    for (i in 0..3) {
                        val y = 205f + i * 47f
                        val panel = RectF(24f + i * 12f, y, 330f - i * 15f, y + 26f)
                        canvas.drawRoundRect(panel, 13f, 13f, softDetail)
                    }
                }
                3 -> {
                    for (i in 0..5) {
                        val x = -55f + i * 76f
                        canvas.drawLine(x, 180f, x + 180f, 430f, detail)
                    }
                    canvas.drawArc(RectF(38f, 250f, 330f, 542f), 195f, 150f, false, softDetail)
                }
                4 -> {
                    val droplets = arrayOf(
                        floatArrayOf(70f, 265f, 24f), floatArrayOf(278f, 230f, 39f),
                        floatArrayOf(180f, 365f, 54f), floatArrayOf(315f, 395f, 18f)
                    )
                    droplets.forEach { d ->
                        val bubble = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = RadialGradient(d[0] - d[2] * 0.3f, d[1] - d[2] * 0.35f, d[2] * 1.5f,
                                intArrayOf(0x66FFFFFF, 0x2288DFFF, 0x0877BBDD, 0x0077BBDD),
                                null, Shader.TileMode.CLAMP)
                        }
                        canvas.drawCircle(d[0], d[1], d[2], bubble)
                        canvas.drawCircle(d[0], d[1], d[2], softDetail)
                    }
                }
                5 -> {
                    for (i in 0..7) {
                        val x = 24f + i * 44f
                        canvas.drawArc(RectF(x - 38f, 210f, x + 62f, 390f), 205f, 120f, false, detail)
                    }
                    canvas.drawRoundRect(RectF(34f, 300f, 334f, 365f), 30f, 30f, softDetail)
                }
                6 -> {
                    for (i in 0..5) {
                        val x = -70f + i * 78f
                        canvas.drawRoundRect(RectF(x, 210f, x + 118f, 420f), 58f, 58f, softDetail)
                        canvas.drawRoundRect(RectF(x + 10f, 220f, x + 108f, 410f), 48f, 48f, detail)
                    }
                }
                7 -> {
                    for (i in 0..8) {
                        val radius = 42f + i * 18f
                        canvas.drawArc(RectF(184f - radius, 295f - radius, 184f + radius, 295f + radius),
                            205f + i * 5f, 118f, false, if (i % 2 == 0) detail else softDetail)
                    }
                }
                8 -> {
                    for (i in 0..5) {
                        val y = 210f + i * 34f
                        canvas.drawOval(RectF(-35f + i * 22f, y, 210f + i * 18f, y + 105f), softDetail)
                        canvas.drawOval(RectF(150f - i * 12f, y + 8f, 390f - i * 14f, y + 112f), detail)
                    }
                }
                else -> {
                    for (i in 0..10) {
                        val x = 18f + i * 34f
                        canvas.drawLine(x, 205f, x + 72f, 430f, if (i % 2 == 0) detail else softDetail)
                    }
                    canvas.drawArc(RectF(35f, 245f, 340f, 545f), 190f, 165f, false, detail)
                    canvas.drawCircle(286f, 250f, 48f, softDetail)
                }
            }
            // A second offset lens creates a visible refraction/rim highlight at a glance.
            val lens = RectF(190f, 48f, 350f, 190f)
            val lensFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(235f, 88f, 170f,
                    intArrayOf(0x48FFFFFF, 0x1AFFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            }
            canvas.drawOval(lens, lensFill)
            canvas.drawOval(lens, softDetail)

            val png = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)
            return build(template, png.toByteArray(), accentIndex)
        } finally {
            bitmap.recycle()
        }
    }

    private fun paintEntry(template: ByteArray, index: Int, source: Bitmap, brightness: Float, contrast: Float, saturation: Float, zoom: Float, offsetX: Float, offsetY: Float, glassOpacity: Float) {
        val e = entry(template, index)
        require(!e.alpha) { "CA3 background slot unexpectedly has alpha" }
        val fitted = centerCrop(source, e.width, e.height, zoom, offsetX, offsetY)
        val canvasBitmap = Bitmap.createBitmap(e.width, e.height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(canvasBitmap)
            canvas.drawColor(android.graphics.Color.BLACK)
            val b = brightness.coerceIn(0.5f, 1.5f)
            val c = contrast.coerceIn(0.5f, 1.5f)
            val offset = 128f * (1f - c) + (b - 1f) * 255f
            val matrix = ColorMatrix().apply {
                setSaturation(saturation.coerceIn(0f, 2f))
                postConcat(ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, offset, 0f, c, 0f, 0f, offset, 0f, 0f, c, 0f, offset, 0f, 0f, 0f, 1f, 0f)))
            }
            val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(matrix)
            }
            canvas.drawBitmap(fitted, 0f, 0f, imagePaint)
            val glass = glassOpacity.coerceIn(0f, 0.85f)
            if (glass > 0f) {
                val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, e.width.toFloat(), e.height * 0.72f,
                        intArrayOf(
                            ((glass * 0.34f * 255f).roundToInt() shl 24) or 0x00FFFFFF,
                            ((glass * 0.12f * 255f).roundToInt() shl 24) or 0x00FFFFFF,
                            0x00FFFFFF
                        ),
                        floatArrayOf(0f, 0.42f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, e.width.toFloat(), e.height.toFloat(), sheen)
                val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ((glass * 0.22f * 255f).roundToInt() shl 24) or 0x00FFFFFF
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, e.width / 180f)
                }
                canvas.drawRect(1f, 1f, e.width - 1f, e.height - 1f, rim)
            }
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

    private fun centerCrop(source: Bitmap, width: Int, height: Int, zoom: Float, offsetX: Float, offsetY: Float): Bitmap {
        val scale = max(width.toFloat() / source.width, height.toFloat() / source.height) * zoom.coerceIn(1f, 2.5f)
        val scaledWidth = (source.width * scale).roundToInt().coerceAtLeast(width)
        val scaledHeight = (source.height * scale).roundToInt().coerceAtLeast(height)
        val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
        val maxLeft = (scaledWidth - width).coerceAtLeast(0)
        val maxTop = (scaledHeight - height).coerceAtLeast(0)
        val left = ((maxLeft / 2f) * (1f + offsetX.coerceIn(-1f, 1f))).roundToInt().coerceIn(0, maxLeft)
        val top = ((maxTop / 2f) * (1f + offsetY.coerceIn(-1f, 1f))).roundToInt().coerceIn(0, maxTop)
        val cropped = Bitmap.createBitmap(scaled, left, top, width, height)
        if (scaled !== source && scaled !== cropped) scaled.recycle()
        return cropped
    }

    private fun tintDigits(template: ByteArray, accentIndex: Int) {
        val colors = listOf(
            0xFF171717.toInt(), 0xFF4B72C2.toInt(), 0xFF2E8067.toInt(),
            0xFF9A6AAB.toInt(), 0xFFB06A43.toInt(), 0xFF18A8B8.toInt(), 0xFFE05D8C.toInt(),
            0xFF8A6CE0.toInt(), 0xFF91A94C.toInt(), 0xFFE0A12D.toInt(),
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
