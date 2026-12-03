package com.prism.companion.bluetooth

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.TimeZone

/** Safe, documented KaHa WA37V1 command framing for the Nordic UART service. */
object NordicUartProtocol {
    data class Frame(val group: Int, val command: Int, val payload: ByteArray)

    fun frame(group: Int, command: Int, payload: ByteArray = byteArrayOf()): ByteArray {
        require(payload.size <= 146) { "Single-packet Nordic UART payload exceeds 146 bytes" }
        val length = payload.size + 4
        return byteArrayOf(group.toByte(), command.toByte(), (length and 0xff).toByte(), (length shr 8).toByte()) + payload
    }

    fun parse(bytes: ByteArray): Frame? {
        if (bytes.size < 4) return null
        val length = (bytes[2].toInt() and 0xff) or ((bytes[3].toInt() and 0xff) shl 8)
        if (length < 4 || length > bytes.size) return null
        return Frame(bytes[0].toInt() and 0xff, bytes[1].toInt() and 0xff, bytes.copyOfRange(4, length))
    }

    fun setTime(now: Calendar = Calendar.getInstance()): ByteArray {
        val year = now.get(Calendar.YEAR)
        val offsetMinutes = now.timeZone.getOffset(now.timeInMillis) / 60_000
        val sign = if (offsetMinutes >= 0) 0x2B else 0x2D
        val absolute = kotlin.math.abs(offsetMinutes)
        val payload = byteArrayOf(
            (year / 100).toByte(), (year % 100).toByte(),
            (now.get(Calendar.MONTH) + 1).toByte(), now.get(Calendar.DAY_OF_MONTH).toByte(),
            now.get(Calendar.HOUR_OF_DAY).toByte(), now.get(Calendar.MINUTE).toByte(), now.get(Calendar.SECOND).toByte(),
            sign.toByte(), (absolute / 60).toByte(), (absolute % 60).toByte(),
        )
        return frame(0x00, 0x87, payload)
    }

    fun clock24Hour(enabled: Boolean) = frame(0x00, 0x82, byteArrayOf(if (enabled) 0 else 1))
    fun setPhoneType() = frame(0x00, 0x86, byteArrayOf(0))
    fun battery() = frame(0x00, 0x08)
    fun vibrate() = frame(0x04, 0x81, byteArrayOf(1, 1, 0x50, 0x28))
    fun liveHeartRate(enabled: Boolean) = frame(0x01, 0x85, byteArrayOf(if (enabled) 1 else 2))
    /** Selects an uploaded CA3 face as the active watch face. */
    fun selectWatchFace(faceId: Int = 996): ByteArray {
        require(faceId in 0..0xFFFF) { "Watch face ID must fit in an unsigned 16-bit value" }
        return frame(0x02, 0x8F, byteArrayOf((faceId and 0xFF).toByte(), ((faceId shr 8) and 0xFF).toByte()))
    }
    fun liveSteps(enabled: Boolean) = frame(0x01, 0x93, byteArrayOf(if (enabled) 1 else 2))

    fun notification(appType: Int, title: String, message: String): ByteArray {
        require(appType in 1..23) { "Unsupported notification app type" }
        val cleanTitle = utf8Limit(title.replace('\u0000', ' '), 40)
        val cleanMessage = utf8Limit(message.replace('\u0000', ' '), 104)
        val payload = byteArrayOf(appType.toByte()) + cleanTitle +
            byteArrayOf(0xFF.toByte()) + cleanMessage
        return frame(0x02, 0x83, payload)
    }

    /** Build the documented legacy 02 8E CA3 file-upload frames (face id 996 by default). */
    fun faceUploadFrames(data: ByteArray, faceId: Int = 996): List<ByteArray> {
        require(data.size >= 0x24) { "CA3 face file is too small" }
        require(data[0] == 0x03.toByte() && data[1] == 0x00.toByte()) { "Not a KaHa CA3 face file" }
        val declaredSize = (data[2].toLong() and 0xff) or ((data[3].toLong() and 0xff) shl 8) or
            ((data[4].toLong() and 0xff) shl 16) or ((data[5].toLong() and 0xff) shl 24)
        require(declaredSize == data.size.toLong()) { "CA3 file size header does not match the selected file" }
        val templateCode = (data[6].toInt() and 0xff) or ((data[7].toInt() and 0xff) shl 8)
        require(templateCode == 0x60E1) { "This face file is not the WA37V1 CA3 template" }
        val width = (data[0x1C].toInt() and 0xff) or ((data[0x1D].toInt() and 0xff) shl 8)
        val height = (data[0x1E].toInt() and 0xff) or ((data[0x1F].toInt() and 0xff) shl 8)
        require(width == 368 && height == 448) { "Expected CA3 368×448 face layout; got ${width}×${height}" }

        val extra = byteArrayOf((faceId and 0xff).toByte(), ((faceId shr 8) and 0xff).toByte())
        val total = data.size + extra.size + 12
        val checksum = (0x02L + (-114L * total.toLong() * data.size.toLong())) and 0xffffL
        val count = (total + 145) / 146
        val header = byteArrayOf(
            0x7F, checksum.toByte(), 0, 0,
            (count and 0xff).toByte(), ((count shr 8) and 0xff).toByte(),
            checksum.toByte(), ((checksum shr 8) and 0xff).toByte(),
            0x02, 0x8E.toByte(), (total and 0xff).toByte(), ((total shr 8) and 0xff).toByte(),
        ) + extra + byteArrayOf(
            (data.size and 0xff).toByte(), ((data.size shr 8) and 0xff).toByte(),
            ((data.size shr 16) and 0xff).toByte(), ((data.size shr 24) and 0xff).toByte(),
        )
        val frames = ArrayList<ByteArray>(count)
        val firstLength = 150 - header.size
        require(firstLength > 0) { "Invalid CA3 transfer header" }
        frames += header + data.copyOfRange(0, minOf(firstLength, data.size))
        var offset = firstLength
        for (sequence in 1 until count) {
            val end = minOf(offset + 146, data.size)
            val chunk = data.copyOfRange(offset.coerceAtMost(data.size), end)
            frames += byteArrayOf(0x7F, checksum.toByte(), (sequence and 0xff).toByte(), ((sequence shr 8) and 0xff).toByte()) + chunk
            offset = end
        }
        require(offset == data.size) { "CA3 frame count did not cover the complete file" }
        return frames
    }

    private fun utf8Limit(value: String, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream(maxBytes)
        var index = 0
        while (index < value.length) {
            val codePoint = value.codePointAt(index)
            val encoded = String(Character.toChars(codePoint)).toByteArray(Charsets.UTF_8)
            if (output.size() + encoded.size > maxBytes) break
            output.write(encoded)
            index += Character.charCount(codePoint)
        }
        return output.toByteArray()
    }

    fun enableAppAlerts() = frame(0x02, 0x82, byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0x7F, 0x00))

    fun liveHeartRate(frame: Frame): Int? {
        if (frame.group != 0x06 || frame.command != 0x80 || frame.payload.isEmpty()) return null
        return frame.payload[0].toInt() and 0xff
    }

    data class LiveSteps(val steps: Int, val distanceMeters: Int?, val calories: Int?)
    fun liveSteps(frame: Frame): LiveSteps? {
        if (frame.group != 0x06 || frame.command != 0x81 || frame.payload.size < 4) return null
        val b = ByteBuffer.wrap(frame.payload).order(ByteOrder.LITTLE_ENDIAN)
        val steps = b.int.coerceAtLeast(0)
        val distance = if (frame.payload.size >= 8) b.float.takeIf { it.isFinite() && it >= 0f }?.toInt() else null
        val calories = if (frame.payload.size >= 12) b.float.takeIf { it.isFinite() && it >= 0f }?.toInt() else null
        return LiveSteps(steps, distance, calories)
    }
}
