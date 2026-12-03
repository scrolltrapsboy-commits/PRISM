package com.prism.companion.bluetooth

import java.util.Locale
import java.util.UUID

/** Conservative wearable discovery. A BLE peripheral is not assumed to be a watch. */
object WatchDiscovery {
    private val wearableWords = listOf(
        "watch", "smartwatch", "band", "fitness", "wear", "wearable",
        "galaxy watch", "gear", "pixel watch", "apple watch", "iwatch", "garmin",
        "fitbit", "amazfit", "zepp", "huawei watch", "honor watch", "mi band",
        "redmi watch", "boat", "noise", "fire-boltt", "fireboltt", "fastrack",
        "realme watch", "oneplus watch", "dizo", "kaha", "prism"
    )

    fun isWatchCandidate(name: String?, services: Set<UUID>): Boolean {
        // Heart Rate and the known WA37V1 UART service are strong wearable signals.
        if (Uuids.HEART_RATE_SERVICE in services || Uuids.NORDIC_UART_SERVICE in services) return true
        val normalized = name?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isBlank()) return false
        // Battery and Device Information alone are common on earbuds and other peripherals.
        return wearableWords.any { normalized.contains(it) } &&
            (Uuids.BATTERY_SERVICE in services || Uuids.DEVICE_INFO_SERVICE in services || wearableWords.any { normalized.contains(it) })
    }

    fun brandHint(name: String?, manufacturer: String? = null): String {
        val value = listOfNotNull(manufacturer, name).joinToString(" ").lowercase(Locale.ROOT)
        return when {
            "samsung" in value || "galaxy" in value -> "Samsung"
            "apple" in value || "watch" in value && "apple" in value -> "Apple"
            "google" in value || "pixel" in value -> "Google"
            "garmin" in value -> "Garmin"
            "fitbit" in value -> "Fitbit"
            "amazfit" in value || "zepp" in value -> "Amazfit"
            "huawei" in value || "honor" in value -> "Huawei"
            "xiaomi" in value || "redmi" in value || "mi band" in value -> "Xiaomi"
            "boat" in value || "kaha" in value -> "boAt / KaHa"
            "noise" in value -> "Noise"
            "oneplus" in value -> "OnePlus"
            "realme" in value -> "realme"
            "fire-boltt" in value || "fireboltt" in value -> "Fire-Boltt"
            "fastrack" in value -> "Fastrack"
            else -> "Unknown wearable"
        }
    }
}
