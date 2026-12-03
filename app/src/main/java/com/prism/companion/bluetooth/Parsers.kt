package com.prism.companion.bluetooth

/** Pure parsers for standard GATT characteristic payloads. */
object Parsers {
    /** Battery Level (0x2A19): one unsigned byte, 0..100. Returns null for malformed values. */
    fun batteryLevel(value: ByteArray?): Int? {
        if (value == null || value.isEmpty()) return null
        val v = value[0].toInt() and 0xFF
        return if (v in 0..100) v else null
    }

    /** Heart Rate Measurement (0x2A37): flags bit0 selects 8 or 16-bit value. */
    fun heartRate(value: ByteArray?): Int? {
        if (value == null || value.size < 2) return null
        val flags = value[0].toInt() and 0xFF
        val bpm = if (flags and 0x01 == 0) {
            value[1].toInt() and 0xFF
        } else {
            if (value.size < 3) return null
            (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
        }
        return if (bpm in 1..300) bpm else null
    }

    /** Device Information strings are UTF-8, possibly NUL-padded. */
    fun text(value: ByteArray?): String? {
        if (value == null || value.isEmpty()) return null
        val s = String(value, Charsets.UTF_8).trimEnd('\u0000').trim()
        return s.ifEmpty { null }
    }
}
