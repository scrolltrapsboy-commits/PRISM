package com.prism.companion.bluetooth

import java.util.Locale
import java.util.UUID

/** Conservative wearable discovery. A BLE peripheral is not assumed to be a watch. */
object WatchDiscovery {
    private val wearableWords = listOf(
        "watch", "smartwatch", "band", "fitness", "wear", "wearable",
        "galaxy", "gear", "pixel", "apple", "iwatch", "garmin", "fitbit",
        "amazfit", "zepp", "huawei", "honor", "xiaomi", "mi band", "redmi",
        "boat", "noise", "fire-boltt", "fireboltt", "fastrack", "realme",
        "oppo", "oneplus", "vivo", "dizo", "ka ha", "kaha", "prism"
    )

    private val watchRelevantServices = setOf(
        Uuids.BATTERY_SERVICE,
        Uuids.HEART_RATE_SERVICE,
        Uuids.DEVICE_INFO_SERVICE,
        Uuids.NORDIC_UART_SERVICE
    )

    fun isWatchCandidate(name: String?, services: Set<UUID>): Boolean {
        if (services.any { it in watchRelevantServices }) return true
        val normalized = name?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isBlank()) return false
        return wearableWords.any { normalized.contains(it) }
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
