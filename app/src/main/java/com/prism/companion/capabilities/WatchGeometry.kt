package com.prism.companion.capabilities

import java.util.Locale

enum class WatchShape { ROUND, SQUARE, RECTANGULAR, UNKNOWN }

data class WatchGeometry(
    val shape: WatchShape,
    val screenAspectRatio: Float,
    val source: String
) {
    companion object {
        fun infer(model: String?, name: String?): WatchGeometry {
            val value = listOfNotNull(model, name).joinToString(" ").lowercase(Locale.ROOT)
            val roundHints = listOf("round", "circular", "samsung", "galaxy watch", "pixel watch", "amazfit gtr", "garmin")
            val squareHints = listOf("square", "apple watch", "fitbit versa", "fitbit sense")
            val rectangularHints = listOf("rectangular", "boAt", "noise", "fire-boltt", "fastrack", "mi band")
            return when {
                roundHints.any { value.contains(it) } -> WatchGeometry(WatchShape.ROUND, 1f, "Model/name hint")
                squareHints.any { value.contains(it) } -> WatchGeometry(WatchShape.SQUARE, 1f, "Model/name hint")
                rectangularHints.any { value.contains(it) } -> WatchGeometry(WatchShape.RECTANGULAR, 0.78f, "Model/name hint")
                else -> WatchGeometry(WatchShape.UNKNOWN, 1f, "Unknown; choose the shape manually")
            }
        }
    }
}
