package com.prism.companion.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.prism.companion.capabilities.CapabilityEngine
import com.prism.companion.capabilities.DeviceProfile
import com.prism.companion.capabilities.Observed
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class ScanDevice(val address: String, val name: String?, val rssi: Int, val advertisedServices: Set<UUID>) {
    val looksLikePrism: Boolean get() = name?.startsWith("PRISM_") == true || Uuids.NORDIC_UART_SERVICE in advertisedServices
}

enum class LinkState { IDLE, SCANNING, CONNECTING, DISCOVERING, CONNECTED, RECONNECTING, DISCONNECTED, FAILED }

data class DeviceInfo(
    val manufacturer: String? = null, val model: String? = null, val hardware: String? = null,
    val firmware: String? = null, val software: String? = null,
)

data class BleState(
    val adapterPresent: Boolean = true,
    val adapterEnabled: Boolean = true,
    val link: LinkState = LinkState.IDLE,
    val scanResults: List<ScanDevice> = emptyList(),
    val address: String? = null,
    val name: String? = null,
    val services: Set<UUID> = emptySet(),
    val servicesDiscovered: Boolean = false,
    val battery: Int? = null,
    val heartRate: Int? = null,
    val info: DeviceInfo = DeviceInfo(),
    val batteryReadAt: Long? = null,
    val heartRateAt: Long? = null,
    val infoReadAt: Long? = null,
    val reconnectAttempt: Int = 0,
    val error: String? = null,
) {
    val observed: Observed
        get() = Observed(
            connected = link == LinkState.CONNECTED, servicesDiscovered = servicesDiscovered, services = services,
            batteryRead = battery != null, heartRateSeen = heartRate != null,
            deviceInfoRead = info != DeviceInfo(),
        )
    val profile: DeviceProfile get() = CapabilityEngine.identify(name, services, info.manufacturer)
    val isConnected: Boolean get() = link == LinkState.CONNECTED
}

object BlePermissions {
    fun required(): Array<String> =
        if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    fun granted(ctx: Context): Boolean = required().all {
        ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
    }
}

/**
 * Real Android BLE client. All state mutation happens on [scope]'s dispatcher (Main) because
 * framework callbacks are re-posted onto it. Only standard read / notify operations are issued;
 * nothing is ever written to the Nordic UART characteristic.
 */
@SuppressLint("MissingPermission")
class BleManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val log: (level: String, message: String) -> Unit,
) {
    private val _state = MutableStateFlow(BleState())
    val state: StateFlow<BleState> = _state

    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = btManager?.adapter

    private val queue = GattQueue()
    private var gatt: BluetoothGatt? = null
    private var scanCallback: ScanCallback? = null
    private var scanJob: Job? = null
    private var timeoutJob: Job? = null
    private var reconnectJob: Job? = null
    private var manualDisconnect = false
    private var targetAddress: String? = null

    fun refreshAdapter() {
        val a = adapter
        _state.update { it.copy(adapterPresent = a != null, adapterEnabled = a?.isEnabled == true) }
    }

    // ---------------------------------------------------------------- scanning
    fun startScan() {
        refreshAdapter()
        if (!BlePermissions.granted(context)) return fail("Bluetooth permission not granted.")
        val a = adapter ?: return fail("This device has no Bluetooth adapter.")
        if (!a.isEnabled) return fail("Bluetooth is turned off.")
        val scanner = a.bluetoothLeScanner ?: return fail("BLE scanner unavailable.")
        stopScan()
        _state.update { it.copy(link = LinkState.SCANNING, scanResults = emptyList(), error = null) }
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = result.scanRecord?.deviceName ?: runCatching { result.device.name }.getOrNull()
                val uuids = result.scanRecord?.serviceUuids?.map { it.uuid }?.toSet().orEmpty()
                val dev = ScanDevice(result.device.address, name, result.rssi, uuids)
                scope.launch {
                    _state.update { s ->
                        val list = s.scanResults.filterNot { it.address == dev.address } + dev
                        s.copy(scanResults = list.sortedWith(compareByDescending<ScanDevice> { it.looksLikePrism }.thenByDescending { it.rssi }))
                    }
                }
            }
            override fun onScanFailed(errorCode: Int) {
                scope.launch { fail("Scan failed (code $errorCode).") }
            }
        }
        scanCallback = cb
        try { scanner.startScan(cb) } catch (t: Throwable) { return fail("Could not start scan: ${t.message}") }
        log("INFO", "BLE scan started")
        scanJob = scope.launch { delay(SCAN_TIMEOUT_MS); stopScan() }
    }

    fun stopScan() {
        scanJob?.cancel(); scanJob = null
        scanCallback?.let { cb -> runCatching { adapter?.bluetoothLeScanner?.stopScan(cb) } }
        if (scanCallback != null) log("INFO", "BLE scan stopped")
        scanCallback = null
        _state.update { if (it.link == LinkState.SCANNING) it.copy(link = LinkState.IDLE) else it }
    }

    // -------------------------------------------------------------- connection
    fun connect(address: String, name: String? = null) {
        manualDisconnect = false
        reconnectJob?.cancel()
        _state.update { it.copy(reconnectAttempt = 0) }
        open(address, name)
    }

    private fun open(address: String, name: String?) {
        if (!BlePermissions.granted(context)) return fail("Bluetooth permission not granted.")
        val a = adapter ?: return fail("This device has no Bluetooth adapter.")
        if (!a.isEnabled) return fail("Bluetooth is turned off.")
        stopScan()
        closeGatt()
        targetAddress = address
        val dev = try { a.getRemoteDevice(address) } catch (t: IllegalArgumentException) { return fail("Invalid device address.") }
        _state.update {
            it.copy(
                link = if (it.reconnectAttempt > 0) LinkState.RECONNECTING else LinkState.CONNECTING,
                address = address, name = name ?: it.name ?: runCatching { dev.name }.getOrNull(),
                error = null,
            )
        }
        log("INFO", "Connecting to $address")
        gatt = dev.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            val l = _state.value.link
            if (l == LinkState.CONNECTING || l == LinkState.RECONNECTING || l == LinkState.DISCOVERING) {
                log("WARN", "Connection timed out")
                closeGatt()
                onLinkLost("Connection timed out.")
            }
        }
    }

    fun disconnect() {
        manualDisconnect = true
        reconnectJob?.cancel(); timeoutJob?.cancel()
        queue.clear()
        val g = gatt
        if (g == null) { _state.update { it.copy(link = LinkState.DISCONNECTED) }; return }
        runCatching { g.disconnect() }
        scope.launch { delay(1500); if (gatt === g) closeGatt(); _state.update { it.copy(link = LinkState.DISCONNECTED) } }
        log("INFO", "Disconnect requested")
    }

    private fun closeGatt() {
        queue.clear()
        gatt?.let { runCatching { it.close() } }
        gatt = null
    }

    private fun onLinkLost(reason: String) {
        queue.clear()
        if (manualDisconnect) { _state.update { it.copy(link = LinkState.DISCONNECTED) }; return }
        val attempt = _state.value.reconnectAttempt
        val addr = targetAddress
        if (addr != null && Backoff.shouldRetry(attempt)) {
            val wait = Backoff.delayMs(attempt)
            _state.update { it.copy(link = LinkState.RECONNECTING, reconnectAttempt = attempt + 1, error = "$reason Retrying in ${wait / 1000}s…") }
            log("WARN", "$reason Reconnect ${attempt + 1}/${Backoff.MAX_ATTEMPTS} in ${wait}ms")
            reconnectJob?.cancel()
            reconnectJob = scope.launch { delay(wait); open(addr, _state.value.name) }
        } else {
            _state.update { it.copy(link = LinkState.FAILED, error = "$reason Reconnect attempts exhausted.") }
            log("ERROR", "Reconnect attempts exhausted")
        }
    }

    private fun fail(msg: String) {
        log("ERROR", msg)
        _state.update { it.copy(link = if (it.link == LinkState.SCANNING) LinkState.IDLE else LinkState.FAILED, error = msg) }
    }

    // -------------------------------------------------------------- reads
    /** Re-reads battery level and Device Information (the "Synchronize Now" action). */
    fun refresh() {
        val g = gatt ?: return
        if (!_state.value.isConnected) return
        enqueueReads(g)
    }

    private fun enqueueReads(g: BluetoothGatt) {
        g.getService(Uuids.BATTERY_SERVICE)?.getCharacteristic(Uuids.BATTERY_LEVEL)?.let { c -> queue.enqueue { g.readCharacteristic(c) } }
        g.getService(Uuids.DEVICE_INFO_SERVICE)?.let { svc ->
            listOf(Uuids.MANUFACTURER_NAME, Uuids.MODEL_NUMBER, Uuids.HARDWARE_REVISION, Uuids.FIRMWARE_REVISION, Uuids.SOFTWARE_REVISION)
                .forEach { u -> svc.getCharacteristic(u)?.let { c -> queue.enqueue { g.readCharacteristic(c) } } }
        }
    }

    @Suppress("DEPRECATION")
    private fun enableHeartRate(g: BluetoothGatt) {
        val c = g.getService(Uuids.HEART_RATE_SERVICE)?.getCharacteristic(Uuids.HEART_RATE_MEASUREMENT) ?: return
        val d = c.getDescriptor(Uuids.CCCD) ?: return
        queue.enqueue {
            g.setCharacteristicNotification(c, true)
            val value = if (c.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0)
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE else BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            d.value = value
            g.writeDescriptor(d)
        }
    }

    private fun handleValue(uuid: UUID, value: ByteArray?, status: Int) {
        val now = System.currentTimeMillis()
        if (status == BluetoothGatt.GATT_SUCCESS) {
            when (uuid) {
                Uuids.BATTERY_LEVEL -> Parsers.batteryLevel(value)?.let { v -> _state.update { it.copy(battery = v, batteryReadAt = now) } }
                Uuids.HEART_RATE_MEASUREMENT -> Parsers.heartRate(value)?.let { v -> _state.update { it.copy(heartRate = v, heartRateAt = now) } }
                Uuids.MANUFACTURER_NAME -> _state.update { it.copy(info = it.info.copy(manufacturer = Parsers.text(value)), infoReadAt = now) }
                Uuids.MODEL_NUMBER -> _state.update { it.copy(info = it.info.copy(model = Parsers.text(value)), infoReadAt = now) }
                Uuids.HARDWARE_REVISION -> _state.update { it.copy(info = it.info.copy(hardware = Parsers.text(value)), infoReadAt = now) }
                Uuids.FIRMWARE_REVISION -> _state.update { it.copy(info = it.info.copy(firmware = Parsers.text(value)), infoReadAt = now) }
                Uuids.SOFTWARE_REVISION -> _state.update { it.copy(info = it.info.copy(software = Parsers.text(value)), infoReadAt = now) }
            }
        } else log("WARN", "Read of $uuid failed (status $status)")
    }

    // -------------------------------------------------------------- callbacks
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            scope.launch {
                if (g !== gatt) { runCatching { g.close() }; return@launch }
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    timeoutJob?.cancel()
                    _state.update { it.copy(link = LinkState.DISCOVERING, reconnectAttempt = 0, error = null) }
                    log("INFO", "GATT connected; discovering services")
                    timeoutJob = launch { delay(CONNECT_TIMEOUT_MS); if (_state.value.link == LinkState.DISCOVERING) { closeGatt(); onLinkLost("Service discovery timed out.") } }
                    if (!g.discoverServices()) { closeGatt(); onLinkLost("Could not start service discovery.") }
                } else {
                    timeoutJob?.cancel()
                    log("INFO", "GATT disconnected (status $status)")
                    closeGatt()
                    _state.update { it.copy(heartRate = null, servicesDiscovered = false) }
                    onLinkLost(if (status == 0) "Watch disconnected." else "Connection lost (status $status).")
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            scope.launch {
                if (g !== gatt) return@launch
                timeoutJob?.cancel()
                if (status != BluetoothGatt.GATT_SUCCESS) { closeGatt(); onLinkLost("Service discovery failed."); return@launch }
                val services = g.services.map { it.uuid }.toSet()
                _state.update { it.copy(link = LinkState.CONNECTED, services = services, servicesDiscovered = true) }
                log("INFO", "Discovered ${services.size} services")
                services.forEach { log("INFO", "Service ${Uuids.describe(it)}") }
                enqueueReads(g)
                enableHeartRate(g)
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            @Suppress("DEPRECATION") val v = c.value
            scope.launch { handleValue(c.uuid, v, status); queue.complete() }
        }
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
            scope.launch { handleValue(c.uuid, value, status); queue.complete() }
        }
        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION") val v = c.value
            scope.launch { handleValue(c.uuid, v, BluetoothGatt.GATT_SUCCESS) }
        }
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
            scope.launch { handleValue(c.uuid, value, BluetoothGatt.GATT_SUCCESS) }
        }
        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
            scope.launch { if (status != BluetoothGatt.GATT_SUCCESS) log("WARN", "Notification subscribe failed (status $status)"); queue.complete() }
        }
    }

    /** Lifecycle: release everything. */
    fun release() {
        manualDisconnect = true
        stopScan(); reconnectJob?.cancel(); timeoutJob?.cancel()
        closeGatt()
    }

    companion object {
        const val SCAN_TIMEOUT_MS = 15_000L
        const val CONNECT_TIMEOUT_MS = 15_000L
    }
}
