package com.prism.companion.core

enum class Source { DEVICE, DEMO, NONE }

/** A telemetry value with its provenance, so demo data can never pass as device data. */
data class Reading(val value: Int?, val source: Source) {
    fun text(unit: String = "", unavailable: String = "Not supported by this device"): String =
        if (value == null) unavailable else if (unit.isEmpty()) "$value" else "$value $unit"
    val isDemo: Boolean get() = source == Source.DEMO
}

object DemoData {
    const val BATTERY = 84
    const val HEART_RATE = 68
    const val STEPS = 6420
    const val CALORIES = 312
    val WEEK_STEPS = listOf(5200, 6100, 6420, 7300, 4800, 9100, 3900)
}
