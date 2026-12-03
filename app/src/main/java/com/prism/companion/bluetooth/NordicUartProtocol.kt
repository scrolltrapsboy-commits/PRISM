package com.prism.companion.bluetooth

import java.nio.ByteBuffer
import java.nio.ByteOrder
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
    fun liveSteps(enabled: Boolean) = frame(0x01, 0x93, byteArrayOf(if (enabled) 1 else 2))

    fun notification(appType: Int, title: String, message: String): ByteArray {
        require(appType in 1..23) { "Unsupported notification app type" }
        val cleanTitle = title.replace('\u0000', ' ').take(48)
        val cleanMessage = message.replace('\u0000', ' ').take(88)
        val payload = byteArrayOf(appType.toByte()) + cleanTitle.toByteArray(Charsets.UTF_8) +
            byteArrayOf(0xFF.toByte()) + cleanMessage.toByteArray(Charsets.UTF_8)
        return frame(0x02, 0x83, payload)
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
