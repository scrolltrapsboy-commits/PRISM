package com.prism.companion.storage

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "prism_store")

/** DataStore-backed persistence for devices, preferences, designs, presets and logs. */
class PrismStore(context: Context) {
    private val ds = context.applicationContext.dataStore

    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val demo = booleanPreferencesKey("demo")
        val dark = booleanPreferencesKey("dark")
        val trans = intPreferencesKey("glass_transparency")
        val blur = intPreferencesKey("glass_blur")
        val bright = intPreferencesKey("glass_brightness")
        val name = stringPreferencesKey("display_name")
        val devices = stringPreferencesKey("devices")
        val faces = stringPreferencesKey("faces")
        val boots = stringPreferencesKey("boots")
        val presets = stringPreferencesKey("presets")
        val logs = stringPreferencesKey("logs")\n        val heartRates = stringPreferencesKey("heart_rate_history")
        val settings = stringPreferencesKey("settings")
    }

    val data: Flow<StoreData> = ds.data.map { p ->
        StoreData(
            onboarded = p[K.onboarded] ?: false, demoMode = p[K.demo] ?: false, darkTheme = p[K.dark] ?: false,
            glassTransparency = p[K.trans] ?: 82, glassBlur = p[K.blur] ?: 24, glassBrightness = p[K.bright] ?: 90,
            displayName = p[K.name] ?: "PRISM User",
            devices = Codec.devices(p[K.devices]), faces = Codec.faces(p[K.faces]), boots = Codec.boots(p[K.boots]),
            presets = Codec.presets(p[K.presets]), logs = Codec.logs(p[K.logs]),\n            heartRateHistory = Codec.heartRates(p[K.heartRates]), settings = Codec.map(p[K.settings]),
        )
    }

    suspend fun setOnboarded(v: Boolean) { ds.edit { it[K.onboarded] = v } }
    suspend fun setDemo(v: Boolean) { ds.edit { it[K.demo] = v } }
    suspend fun setDark(v: Boolean) { ds.edit { it[K.dark] = v } }
    suspend fun setDisplayName(v: String) { ds.edit { it[K.name] = v.take(40) } }
    suspend fun setGlass(transparency: Int, blur: Int, brightness: Int) {
        ds.edit { it[K.trans] = transparency; it[K.blur] = blur; it[K.bright] = brightness }
    }
    suspend fun putSetting(key: String, value: String) {
        ds.edit { it[K.settings] = Codec.mapOut(Codec.map(it[K.settings]) + (key to value)) }
    }

    suspend fun upsertDevice(d: SavedDevice) = ds.edit {
        it[K.devices] = Codec.devicesOut(Codec.devices(it[K.devices]).filterNot { x -> x.address == d.address } + d)
    }.let { }
    suspend fun clearDevices() { ds.edit { it[K.devices] = "[]" } }

    suspend fun upsertFace(f: WatchFaceDesign) = ds.edit {
        val l = Codec.faces(it[K.faces]); it[K.faces] = Codec.facesOut(if (l.any { x -> x.id == f.id }) l.map { x -> if (x.id == f.id) f else x } else l + f)
    }.let { }
    suspend fun deleteFace(id: String) { ds.edit { it[K.faces] = Codec.facesOut(Codec.faces(it[K.faces]).filterNot { x -> x.id == id }) } }

    suspend fun upsertBoot(b: BootDesign) = ds.edit {
        val l = Codec.boots(it[K.boots]); it[K.boots] = Codec.bootsOut(if (l.any { x -> x.id == b.id }) l.map { x -> if (x.id == b.id) b else x } else l + b)
    }.let { }
    suspend fun deleteBoot(id: String) { ds.edit { it[K.boots] = Codec.bootsOut(Codec.boots(it[K.boots]).filterNot { x -> x.id == id }) } }

    suspend fun upsertPreset(a: AppearancePreset) = ds.edit {
        val l = Codec.presets(it[K.presets]); it[K.presets] = Codec.presetsOut(if (l.any { x -> x.id == a.id }) l.map { x -> if (x.id == a.id) a else x } else l + a)
    }.let { }
    suspend fun deletePreset(id: String) { ds.edit { it[K.presets] = Codec.presetsOut(Codec.presets(it[K.presets]).filterNot { x -> x.id == id }) } }

    suspend fun appendLog(e: LogEntry) {
        ds.edit { it[K.logs] = Codec.logsOut((Codec.logs(it[K.logs]) + e).takeLast(MAX_LOGS)) }
    }
    suspend fun clearLogs() { ds.edit { it[K.logs] = "[]" } }\n\n    /** Keep at most one real sample per minute and 24 hours of history. */\n    suspend fun appendHeartRate(sample: HeartRateSample) {\n        ds.edit { prefs ->\n            val old = Codec.heartRates(prefs[K.heartRates])\n            if (old.lastOrNull()?.let { sample.time - it.time < 60_000L } != true) {\n                prefs[K.heartRates] = Codec.heartRatesOut((old + sample).takeLast(1440))\n            }\n        }\n    }

    companion object { const val MAX_LOGS = 150 }
}
