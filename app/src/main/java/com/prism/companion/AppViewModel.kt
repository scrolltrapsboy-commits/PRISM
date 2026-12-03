package com.prism.companion

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.prism.companion.bluetooth.BleManager
import com.prism.companion.bluetooth.BleCommandBridge
import com.prism.companion.bluetooth.BleState
import com.prism.companion.bluetooth.LinkState
import com.prism.companion.bluetooth.ScanDevice
import com.prism.companion.capabilities.Capability
import com.prism.companion.capabilities.CapabilityEngine
import com.prism.companion.core.DemoData
import com.prism.companion.core.Reading
import com.prism.companion.core.Source
import com.prism.companion.prismos.Ca3FaceBuilder
import com.prism.companion.prismos.BoatCrestResourcePack
import com.prism.companion.live.CloudFace
import com.prism.companion.storage.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.UUID
import java.io.File
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipFile
import java.util.zip.GZIPInputStream

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val application = app
    private val store = PrismStore(app)

    fun log(level: String, message: String) {
        viewModelScope.launch { store.appendLog(LogEntry(System.currentTimeMillis(), level, message)) }
    }

    val ble = BleManager(app, viewModelScope, ::log)

    val data: StateFlow<StoreData> = store.data.stateIn(viewModelScope, SharingStarted.Eagerly, StoreData())
    val bleState: StateFlow<BleState> = ble.state
    val capabilities: StateFlow<List<Capability>> =
        ble.state.map { CapabilityEngine.evaluate(it.observed) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, CapabilityEngine.evaluate(BleState().observed))
    /** Connected-device dashboard: only capabilities verified or exposed by this watch. */
    val dashboardCapabilities: StateFlow<List<Capability>> =
        ble.state.map { CapabilityEngine.dashboard(it.observed) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Shared editing drafts
    var faceDraft by mutableStateOf(WatchFaceDesign(newId(), "Pure Glass Digital", "Digital", 0, true))
    var bootDraft by mutableStateOf(defaultBoot())
    var bootPlayKey by mutableStateOf(0)
    private val ca3TemplateFile = File(app.filesDir, "ca3_diy_01.bin")
    var ca3TemplateImported by mutableStateOf(false)

    init {
        BleCommandBridge.manager = ble
        ble.refreshAdapter()
        ensureBundledCa3Template()
        // Save only real connected-watch samples, throttled by the store to one per minute.
        viewModelScope.launch {
            ble.state.mapNotNull { state ->
                val bpm = state.heartRate
                val at = state.heartRateAt
                if (state.isConnected && bpm != null && at != null) HeartRateSample(at, bpm) else null
            }.distinctUntilChangedBy { it.time }.collect { sample ->
                store.appendHeartRate(sample)
            }
        }
        viewModelScope.launch {
            ble.state.map { it.link to it.address }.distinctUntilChanged().collect { (link, addr) ->
                if (link == LinkState.CONNECTED && addr != null) {
                    store.upsertDevice(SavedDevice(addr, ble.state.value.name ?: "BLE device", System.currentTimeMillis()))
                    log("INFO", "Connected to ${ble.state.value.name ?: addr}")
                }
            }
        }
    }

    /**
     * PRISM ships the official WA37V1 CA3 template in assets. It is unpacked and
     * validated automatically on first launch; users never need to find boAt Crest
     * or import a template manually. A valid user-imported template is preserved.
     */
    private fun ensureBundledCa3Template() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Import the supplied boAt Crest CA3 templates and model-matched sports artwork.
                runCatching { BoatCrestResourcePack.extract(application, File(application.filesDir, "boat_crest_resources")) }
                val existingIsValid = ca3TemplateFile.isFile && runCatching {
                    Ca3FaceBuilder.validateTemplate(ca3TemplateFile.readBytes())
                }.isSuccess
                if (!existingIsValid) {
                    val bundledBytes = runCatching {
                        application.assets.open("ca3_diy_01.bin.gz").use { compressed ->
                            GZIPInputStream(compressed).use { it.readBytes() }
                        }
                    }.getOrNull()
                    val templateBytes = bundledBytes ?: extractTemplateFromInstalledCrest()
                    Ca3FaceBuilder.validateTemplate(templateBytes)
                    val tempFile = File(application.filesDir, "ca3_diy_01.bin.tmp")
                    tempFile.writeBytes(templateBytes)
                    if (ca3TemplateFile.exists()) ca3TemplateFile.delete()
                    check(tempFile.renameTo(ca3TemplateFile)) {
                        "Could not save the CA3 template in app storage"
                    }
                }
                Ca3FaceBuilder.validateTemplate(ca3TemplateFile.readBytes())
                // Cache the additional WA37V1 resources identified in boAt Crest.
                runCatching { BoatCrestResourcePack.extract(application, application.filesDir) }
                    .onSuccess { result -> withContext(Dispatchers.Main) {
                        log("INFO", "boAt Crest resources cached: " + result.installedTemplates + " CA3 templates, " + result.sportBackgrounds + " sport backgrounds")
                    } }
                    .onFailure { error -> withContext(Dispatchers.Main) { log("WARN", "Additional boAt Crest resources unavailable: " + error.message) } }
                withContext(Dispatchers.Main) {
                    ca3TemplateImported = true
                    log("INFO", "Official WA37V1 CA3 template detected and installed automatically")
                }
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    ca3TemplateImported = false
                    log("ERROR", "Automatic CA3 setup needs boAt Crest installed: ${error.message}")
                }
            }
        }
    }

    /**
     * Reads the official CA3 resource directly from the installed boAt Crest APK.
     * The user does not browse for, export, or import any template file.
     */
    private fun extractTemplateFromInstalledCrest(): ByteArray {
        val packageName = "com.coveiot.android.boat"
        val appInfo = application.packageManager.getApplicationInfo(packageName, 0)
        val crestApk = File(appInfo.sourceDir)
        require(crestApk.isFile) { "boAt Crest APK is not accessible" }
        ZipFile(crestApk).use { archive ->
            val entry = archive.getEntry("res/raw/ca3_diy_01.bin")
                ?: throw IllegalStateException("Installed boAt Crest does not contain the WA37V1 CA3 template")
            require(entry.size in 1..(2L * 1024L * 1024L)) { "CA3 template has an unexpected size" }
            val bytes = archive.getInputStream(entry).use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 2 * 1024 * 1024) { "CA3 template exceeds the safe size limit" }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            Ca3FaceBuilder.validateTemplate(bytes)
            return bytes
        }
    }

    // ----- telemetry (device data only, demo clearly separated)
    fun battery(s: BleState, d: StoreData): Reading = when {
        s.battery != null && s.isConnected -> Reading(s.battery, Source.DEVICE)
        d.demoMode && !s.isConnected -> Reading(DemoData.BATTERY, Source.DEMO)
        else -> Reading(null, Source.NONE)
    }
    fun heartRate(s: BleState, d: StoreData): Reading = when {
        s.heartRate != null && s.isConnected -> Reading(s.heartRate, Source.DEVICE)
        d.demoMode && !s.isConnected -> Reading(DemoData.HEART_RATE, Source.DEMO)
        else -> Reading(null, Source.NONE)
    }
    /** No documented characteristic exists for steps/calories; only demo mode shows values. */
    fun steps(s: BleState, d: StoreData) = when {
        s.isConnected && s.liveSteps != null -> Reading(s.liveSteps, Source.DEVICE)
        d.demoMode && !s.isConnected -> Reading(DemoData.STEPS, Source.DEMO)
        else -> Reading(null, Source.NONE)
    }
    fun calories(s: BleState, d: StoreData) = when {
        s.isConnected && s.liveCalories != null -> Reading(s.liveCalories, Source.DEVICE)
        d.demoMode && !s.isConnected -> Reading(DemoData.CALORIES, Source.DEMO)
        else -> Reading(null, Source.NONE)
    }

    // ----- BLE actions
    fun startScan() = ble.startScan()
    fun stopScan() = ble.stopScan()
    fun refreshAdapter() = ble.refreshAdapter()
    fun connect(d: ScanDevice) { ble.connect(d.address, d.name) }
    fun disconnect() = ble.disconnect()
    fun syncNow() { log("INFO", "Manual synchronise requested"); ble.refresh() }
    fun setWatchTime() = ble.setWatchTime()
    fun setWatchClockFormat(use24Hour: Boolean) = ble.setClock24Hour(use24Hour)
    fun vibrateWatch() = ble.vibrateWatch()
    fun startLiveHeartRate() = ble.startLiveHeartRate()
    fun stopLiveHeartRate() = ble.stopLiveHeartRate()
    fun startLiveSteps() = ble.startLiveSteps()
    fun stopLiveSteps() = ble.stopLiveSteps()
    fun sendTestNotification() = ble.sendTestNotification()
    /** Sends a concise live-data card through the watch's existing notification channel. */
    fun sendWatchNotification(title: String, message: String) = ble.sendNotification(17, title, message)
    fun uploadWatchFaceFile(bytes: ByteArray) = ble.uploadWatchFaceFile(bytes)
    fun importCa3Template(bytes: ByteArray): Boolean = runCatching {
        Ca3FaceBuilder.validateTemplate(bytes)
        ca3TemplateFile.writeBytes(bytes)
        ca3TemplateImported = true
        log("INFO", "Compatible CA3 face template imported")
        true
    }.getOrElse {
        log("ERROR", "CA3 template rejected: ${it.message}")
        false
    }

    /**
     * Imports either the extracted CA3 template or the official boAt Crest base.apk.
     * APKs are copied to cache with a strict size limit, then read by ZipFile so we
     * can seek directly to res/raw/ca3_diy_01.bin without unpacking the whole APK.
     */
    fun importCa3TemplateFromUri(uri: Uri): Boolean = runCatching {
        val sourceFile = File(application.cacheDir, "ca3-template-source.tmp")
        try {
            application.contentResolver.openInputStream(uri)?.use { input ->
                sourceFile.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 250L * 1024L * 1024L) { "Selected file is larger than 250 MB" }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: throw IllegalArgumentException("Could not open the selected file")

            val header = ByteArray(4)
            val headerCount = sourceFile.inputStream().use { it.read(header) }
            val templateBytes = if (headerCount >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()) {
                ZipFile(sourceFile).use { archive ->
                    val entry = archive.getEntry("res/raw/ca3_diy_01.bin")
                        ?: throw IllegalArgumentException("The selected APK does not contain res/raw/ca3_diy_01.bin. Select boAt Crest base.apk.")
                    archive.getInputStream(entry).use { readCa3TemplateBytes(it) }
                }
            } else {
                sourceFile.inputStream().use { readCa3TemplateBytes(it) }
            }

            Ca3FaceBuilder.validateTemplate(templateBytes)
            ca3TemplateFile.writeBytes(templateBytes)
            ca3TemplateImported = true
            log("INFO", "Official CA3 template imported and saved privately on this phone")
            true
        } finally {
            sourceFile.delete()
        }
    }.getOrElse {
        log("ERROR", "CA3 template import failed: ${it.message}")
        false
    }

    private fun readCa3TemplateBytes(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(32 * 1024)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 2 * 1024 * 1024) { "CA3 template is unexpectedly large" }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
    fun createAndUploadFace(imageBytes: ByteArray, brightness: Float = 1f, contrast: Float = 1f, saturation: Float = 1f) {
        if (!ca3TemplateFile.isFile) return log("ERROR", "Import the official CA3 template before creating a photo face")
        if (imageBytes.isEmpty() || imageBytes.size > 15 * 1024 * 1024) return log("ERROR", "Choose an image smaller than 15 MB")
        val draft = faceDraft
        val accent = draft.accent
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { Ca3FaceBuilder.build(ca3TemplateFile.readBytes(), imageBytes, accent, brightness, contrast, saturation, draft.imageZoom, draft.imageOffsetX, draft.imageOffsetY, draft.glassOpacity) }
                .onSuccess { bytes -> withContext(Dispatchers.Main) { uploadWatchFaceFile(bytes) } }
                .onFailure { log("ERROR", "Could not build custom face: ${it.message}") }
        }
    }
    /** Builds a cloud-catalogue recipe locally into a real WA37V1 CA3 face. */
    fun createAndUploadCloudFace(face: CloudFace) {
        if (!ca3TemplateFile.isFile) return log("ERROR", "The official WA37V1 CA3 template is not ready")
        val draft = faceDraft
        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                Ca3FaceBuilder.buildPreset(
                    ca3TemplateFile.readBytes(), face.name, draft.accent,
                    face.palette, face.opacity
                )
            }.onSuccess { bytes ->
                withContext(Dispatchers.Main) { uploadWatchFaceFile(bytes) }
            }.onFailure { log("ERROR", "Could not build cloud face: ${it.message}") }
        }
    }

    /** Save a downloaded cloud recipe as a separate local favourite in My Faces. */
    fun saveCloudFace(face: CloudFace) {
        val draft = faceDraft
        val saved = draft.copy(
            id = UUID.randomUUID().toString(),
            name = face.name.take(32),
            style = "Digital",
            background = face.palette.coerceIn(0, 15),
            glassOpacity = face.opacity.coerceIn(0f, 0.85f),
            favourite = true
        )
        viewModelScope.launch {
            store.upsertFace(saved)
            log("INFO", "Saved cloud watch face '${face.name}' to My Faces")
        }
    }

    fun createAndUploadPresetFace() {
        if (!ca3TemplateFile.isFile) return log("ERROR", "Import the official CA3 template before installing a generated face")
        val draft = faceDraft
        val name = draft.name.ifBlank { "Liquid Glass" }
        val accent = draft.accent
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { Ca3FaceBuilder.buildPreset(ca3TemplateFile.readBytes(), name, accent, draft.background.coerceIn(0, 15), draft.glassOpacity) }
                .onSuccess { bytes -> withContext(Dispatchers.Main) { uploadWatchFaceFile(bytes) } }
                .onFailure { log("ERROR", "Could not generate CA3 face: ${it.message}") }
        }
    }

    /** Builds a real WA37V1 CA3 sports face from a matching boAt Crest resource. */
    fun createAndUploadCrestFace(fileName: String) {
        if (fileName !in setOf("cricket_bg_ca3.bmp", "football_ca3.bmp")) {
            return log("ERROR", "Unsupported boAt Crest face asset")
        }
        if (!ca3TemplateFile.isFile) return log("ERROR", "The official WA37V1 CA3 template is not ready")
        val draft = faceDraft
        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                val image = File(application.filesDir, "boat_crest_resources/$fileName")
                require(image.isFile) { "Install boAt Crest and reopen PRISM to import its original sports artwork" }
                Ca3FaceBuilder.build(ca3TemplateFile.readBytes(), image.readBytes(), draft.accent,
                    draft.imageBrightness, draft.imageContrast, draft.imageSaturation,
                    draft.imageZoom, draft.imageOffsetX, draft.imageOffsetY)
            }.onSuccess { bytes ->
                withContext(Dispatchers.Main) { uploadWatchFaceFile(bytes) }
            }.onFailure { log("ERROR", "Could not build boAt Crest sports face: ${it.message}") }
        }
    }
    fun forgetWatch() {
        ble.disconnect()
        viewModelScope.launch { store.clearDevices() }
        log("INFO", "Watch forgotten on this phone")
    }

    // ----- preferences
    fun completeOnboarding(demo: Boolean) = viewModelScope.launch { store.setDemo(demo); store.setOnboarded(true) }
    fun setDemo(v: Boolean) = viewModelScope.launch { store.setDemo(v) }
    fun setDark(v: Boolean) = viewModelScope.launch { store.setDark(v) }
    fun setDisplayName(v: String) = viewModelScope.launch { store.setDisplayName(v) }
    fun setGlass(t: Int, b: Int, br: Int) = viewModelScope.launch { store.setGlass(t, b, br) }
    fun putSetting(k: String, v: String): Job = viewModelScope.launch { store.putSetting(k, v) }
    fun putSetting(k: String, v: Boolean): Job = putSetting(k, v.toString())
    fun putSetting(k: String, v: Int): Job = putSetting(k, v.toString())

    // ----- saved designs
    fun saveFace(favourite: Boolean = true) = viewModelScope.launch { store.upsertFace(faceDraft.copy(favourite = favourite)); log("INFO", "Saved watch face '${faceDraft.name}' locally") }
    fun saveBoot() = viewModelScope.launch { store.upsertBoot(bootDraft); log("INFO", "Saved boot animation '${bootDraft.name}' locally") }
    fun savePreset(p: AppearancePreset) = viewModelScope.launch { store.upsertPreset(p) }
    fun toggleFaceFav(f: WatchFaceDesign) = viewModelScope.launch { store.upsertFace(f.copy(favourite = !f.favourite)) }
    fun toggleBootFav(b: BootDesign) = viewModelScope.launch { store.upsertBoot(b.copy(favourite = !b.favourite)) }
    fun duplicateFace(f: WatchFaceDesign) = viewModelScope.launch { store.upsertFace(f.copy(id = newId(), name = f.name + " copy", favourite = false)) }
    fun duplicateBoot(b: BootDesign) = viewModelScope.launch { store.upsertBoot(b.copy(id = newId(), name = b.name + " copy", favourite = false)) }
    fun deleteFace(id: String) = viewModelScope.launch { store.deleteFace(id) }
    fun deleteBoot(id: String) = viewModelScope.launch { store.deleteBoot(id) }
    fun deletePreset(id: String) = viewModelScope.launch { store.deletePreset(id) }
    fun clearLogs() = viewModelScope.launch { store.clearLogs() }

    override fun onCleared() { if (BleCommandBridge.manager === ble) BleCommandBridge.manager = null; ble.release(); super.onCleared() }

    companion object {
        fun newId(): String = UUID.randomUUID().toString().take(8)
        fun defaultBoot() = BootDesign(newId(), "PRISM Sequential Reveal", "PRISM", "Wix Madefor Display", "Sequential Appearance", 22, 3, "C", 1.0f, "White Glass")
    }
}
