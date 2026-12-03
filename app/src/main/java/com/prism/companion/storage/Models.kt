package com.prism.companion.storage

import org.json.JSONArray
import org.json.JSONObject

data class WatchFaceDesign(
    val id: String, val name: String, val style: String, val background: Int,
    val showTelemetry: Boolean, val favourite: Boolean = false,
    val showSeconds: Boolean = false, val use24Hour: Boolean = true, val accent: Int = 0,
    val imageBrightness: Float = 1f, val imageContrast: Float = 1f, val imageSaturation: Float = 1f,
    val imageZoom: Float = 1f, val imageOffsetX: Float = 0f, val imageOffsetY: Float = 0f, val glassOpacity: Float = 0.45f,
)

data class BootDesign(
    val id: String, val name: String, val text: String, val font: String, val animation: String,
    val sizePx: Int, val spacingPx: Int, val align: String, val speed: Float, val theme: String,
    val favourite: Boolean = false,
)

data class AppearancePreset(
    val id: String, val name: String, val dark: Boolean, val transparency: Int, val blur: Int, val brightness: Int,
)

data class SavedDevice(val address: String, val name: String, val lastConnected: Long)

data class LogEntry(val time: Long, val level: String, val message: String)
data class HeartRateSample(val time: Long, val bpm: Int)

/** Local-only persisted data. Nothing here is ever uploaded. */
data class StoreData(
    val onboarded: Boolean = false,
    val demoMode: Boolean = false,
    val darkTheme: Boolean = false,
    val glassTransparency: Int = 82,
    val glassBlur: Int = 24,
    val glassBrightness: Int = 90,
    val displayName: String = "PRISM User",
    val devices: List<SavedDevice> = emptyList(),
    val faces: List<WatchFaceDesign> = emptyList(),
    val boots: List<BootDesign> = emptyList(),
    val presets: List<AppearancePreset> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val heartRateHistory: List<HeartRateSample> = emptyList(),
    val settings: Map<String, String> = emptyMap(),
) {
    fun setting(key: String, default: String) = settings[key] ?: default
    fun flag(key: String, default: Boolean) = settings[key]?.toBooleanStrictOrNull() ?: default
    fun int(key: String, default: Int) = settings[key]?.toIntOrNull() ?: default
}

internal object Codec {
    private inline fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> =
        (0 until length()).mapNotNull { runCatching { f(getJSONObject(it)) }.getOrNull() }

    fun faces(s: String?) = parse(s) { WatchFaceDesign(it.getString("id"), it.getString("name"), it.getString("style"), it.getInt("bg"), it.getBoolean("tel"), it.optBoolean("fav"), it.optBoolean("sec", false), it.optBoolean("h24", true), it.optInt("accent", 0),
        it.optDouble("ib", 1.0).toFloat(), it.optDouble("ic", 1.0).toFloat(), it.optDouble("is", 1.0).toFloat(),
        it.optDouble("iz", 1.0).toFloat(), it.optDouble("ix", 0.0).toFloat(), it.optDouble("iy", 0.0).toFloat(), it.optDouble("go", 0.45).toFloat()) }
    fun facesOut(l: List<WatchFaceDesign>) = JSONArray(l.map { JSONObject().put("id", it.id).put("name", it.name).put("style", it.style).put("bg", it.background).put("tel", it.showTelemetry).put("fav", it.favourite).put("sec", it.showSeconds).put("h24", it.use24Hour).put("accent", it.accent).put("ib", it.imageBrightness.toDouble()).put("ic", it.imageContrast.toDouble()).put("is", it.imageSaturation.toDouble()).put("iz", it.imageZoom.toDouble()).put("ix", it.imageOffsetX.toDouble()) .put("iy", it.imageOffsetY.toDouble()).put("go", it.glassOpacity.toDouble()) }).toString()

    fun boots(s: String?) = parse(s) { BootDesign(it.getString("id"), it.getString("name"), it.getString("text"), it.getString("font"), it.getString("anim"), it.getInt("size"), it.getInt("sp"), it.getString("al"), it.getDouble("speed").toFloat(), it.getString("theme"), it.optBoolean("fav")) }
    fun bootsOut(l: List<BootDesign>) = JSONArray(l.map { JSONObject().put("id", it.id).put("name", it.name).put("text", it.text).put("font", it.font).put("anim", it.animation).put("size", it.sizePx).put("sp", it.spacingPx).put("al", it.align).put("speed", it.speed.toDouble()).put("theme", it.theme).put("fav", it.favourite) }).toString()

    fun presets(s: String?) = parse(s) { AppearancePreset(it.getString("id"), it.getString("name"), it.getBoolean("dark"), it.getInt("tr"), it.getInt("bl"), it.getInt("br")) }
    fun presetsOut(l: List<AppearancePreset>) = JSONArray(l.map { JSONObject().put("id", it.id).put("name", it.name).put("dark", it.dark).put("tr", it.transparency).put("bl", it.blur).put("br", it.brightness) }).toString()

    fun devices(s: String?) = parse(s) { SavedDevice(it.getString("a"), it.getString("n"), it.getLong("t")) }
    fun devicesOut(l: List<SavedDevice>) = JSONArray(l.map { JSONObject().put("a", it.address).put("n", it.name).put("t", it.lastConnected) }).toString()

    fun heartRates(s: String?) = parse(s) { HeartRateSample(it.getLong("t"), it.getInt("b")) }
    fun heartRatesOut(l: List<HeartRateSample>) = JSONArray(l.map { JSONObject().put("t", it.time).put("b", it.bpm) }).toString()

    fun logs(s: String?) = parse(s) { LogEntry(it.getLong("t"), it.getString("l"), it.getString("m")) }
    fun logsOut(l: List<LogEntry>) = JSONArray(l.map { JSONObject().put("t", it.time).put("l", it.level).put("m", it.message) }).toString()

    fun map(s: String?): Map<String, String> = runCatching {
        val o = JSONObject(s ?: "{}"); o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())
    fun mapOut(m: Map<String, String>) = JSONObject(m).toString()

    private fun <T> parse(s: String?, f: (JSONObject) -> T): List<T> =
        if (s.isNullOrEmpty()) emptyList() else runCatching { JSONArray(s).mapObjects(f) }.getOrDefault(emptyList())
}
