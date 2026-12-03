package com.prism.companion.capabilities

import com.prism.companion.bluetooth.Uuids
import java.util.UUID

enum class CapabilityId {
    BATTERY, HEART_RATE, DEVICE_INFO, NORDIC_UART, STEPS, SLEEP, SPO2,
    BODY_TEMPERATURE, BLOOD_PRESSURE, FITNESS_ACTIVITY, RUNNING_CADENCE,
    CYCLING_ACTIVITY, LOCATION_NAVIGATION, WEIGHT,
    NOTIFICATION_MIRROR, WATCH_FACE_TRANSFER, BOOT_ANIMATION_TRANSFER, FIRMWARE_UPDATE, PRISM_OS_HANDSHAKE
}

enum class SupportLevel(val label: String) {
    VERIFIED("Verified"),          // real data has been received
    AVAILABLE("Available"),        // standard service present, no data yet
    UNKNOWN("Unknown"),            // no documented characteristic
    UNSUPPORTED("Not supported by this device")
}

data class Capability(val id: CapabilityId, val title: String, val level: SupportLevel, val note: String) {
    val usable: Boolean get() = level == SupportLevel.VERIFIED || level == SupportLevel.AVAILABLE
    /** Only genuinely available features belong on the connected-watch dashboard. */
    val showOnDashboard: Boolean get() = usable && id !in setOf(
        CapabilityId.DEVICE_INFO, CapabilityId.NORDIC_UART,
        CapabilityId.PRISM_OS_HANDSHAKE, CapabilityId.BOOT_ANIMATION_TRANSFER,
        CapabilityId.FIRMWARE_UPDATE
    )
}

/** What has actually been observed from the connected device. */
data class Observed(
    val connected: Boolean = false,
    val servicesDiscovered: Boolean = false,
    val services: Set<UUID> = emptySet(),
    val batteryRead: Boolean = false,
    val heartRateSeen: Boolean = false,
    val stepsSeen: Boolean = false,
    val deviceInfoRead: Boolean = false,
    val protocolHandshake: Boolean = false,
)

enum class DeviceProfile(val label: String) {
    NONE("No device"),
    KAHA_WA37V1_CANDIDATE("KaHa WA37V1 candidate"),
    GENERIC_BLE("Generic BLE device")
}

object CapabilityEngine {
    private const val NO_PROTOCOL = "No verified protocol; nothing is sent to the watch."

    /** Identification uses discovered services and manufacturer info, never the name alone. */
    fun identify(name: String?, services: Set<UUID>, manufacturer: String?): DeviceProfile {
        if (services.isEmpty()) return DeviceProfile.NONE
        val nus = Uuids.NORDIC_UART_SERVICE in services
        val kaha = manufacturer?.contains("kaha", ignoreCase = true) == true
        return if (nus && (kaha || name?.startsWith("PRISM_") == true)) DeviceProfile.KAHA_WA37V1_CANDIDATE
        else DeviceProfile.GENERIC_BLE
    }

    fun evaluate(o: Observed): List<Capability> {
        fun std(id: CapabilityId, title: String, svc: UUID, got: Boolean): Capability = when {
            got -> Capability(id, title, SupportLevel.VERIFIED, "Data received from device.")
            o.servicesDiscovered && svc in o.services -> Capability(id, title, SupportLevel.AVAILABLE, "Service present; waiting for data.")
            o.servicesDiscovered -> Capability(id, title, SupportLevel.UNSUPPORTED, "Service not exposed by this device.")
            else -> Capability(id, title, SupportLevel.UNKNOWN, "Connect to a device to detect.")
        }
        val unknownData = if (o.servicesDiscovered) SupportLevel.UNKNOWN else SupportLevel.UNKNOWN
        return listOf(
            std(CapabilityId.BATTERY, "Battery level", Uuids.BATTERY_SERVICE, o.batteryRead),
            std(CapabilityId.HEART_RATE, "Heart rate", Uuids.HEART_RATE_SERVICE, o.heartRateSeen),
            std(CapabilityId.DEVICE_INFO, "Device information", Uuids.DEVICE_INFO_SERVICE, o.deviceInfoRead),
            Capability(
                CapabilityId.NORDIC_UART, "Nordic UART link",
                when {
                    o.protocolHandshake -> SupportLevel.VERIFIED
                    o.servicesDiscovered && Uuids.NORDIC_UART_SERVICE in o.services -> SupportLevel.AVAILABLE
                    o.servicesDiscovered -> SupportLevel.UNSUPPORTED
                    else -> SupportLevel.UNKNOWN
                },
                if (o.protocolHandshake) "WA37V1 command handshake acknowledged." else "Service detected; complete the documented command handshake to verify."
            ),
            Capability(CapabilityId.STEPS, "Steps", if (o.stepsSeen) SupportLevel.VERIFIED else unknownData, if (o.stepsSeen) "Live step data received from the connected watch." else "No verified step data received."),
            Capability(CapabilityId.SLEEP, "Sleep", unknownData, "No documented characteristic."),
            std(CapabilityId.SPO2, "SpO2", Uuids.PULSE_OXIMETER_SERVICE, false),
            std(CapabilityId.BODY_TEMPERATURE, "Body temperature", Uuids.HEALTH_THERMOMETER_SERVICE, false),
            std(CapabilityId.BLOOD_PRESSURE, "Blood pressure", Uuids.BLOOD_PRESSURE_SERVICE, false),
            std(CapabilityId.FITNESS_ACTIVITY, "Fitness machine data", Uuids.FITNESS_MACHINE_SERVICE, false),
            std(CapabilityId.RUNNING_CADENCE, "Running cadence", Uuids.RUNNING_SPEED_CADENCE_SERVICE, false),
            std(CapabilityId.CYCLING_ACTIVITY, "Cycling data", Uuids.CYCLING_SPEED_CADENCE_SERVICE, false),
            std(CapabilityId.LOCATION_NAVIGATION, "Location and navigation", Uuids.LOCATION_NAVIGATION_SERVICE, false),
            std(CapabilityId.WEIGHT, "Weight scale", Uuids.WEIGHT_SCALE_SERVICE, false),
            Capability(CapabilityId.NOTIFICATION_MIRROR, "Notification delivery to watch", if (o.protocolHandshake) SupportLevel.AVAILABLE else if (o.servicesDiscovered) SupportLevel.UNSUPPORTED else SupportLevel.UNKNOWN, if (o.protocolHandshake) "WA37V1 notification command is available; Android notification access must be granted by the user." else "Requires a verified WA37V1 command handshake."),
            Capability(CapabilityId.WATCH_FACE_TRANSFER, "Watch-face file transfer", if (o.protocolHandshake) SupportLevel.AVAILABLE else if (o.servicesDiscovered) SupportLevel.UNSUPPORTED else SupportLevel.UNKNOWN, if (o.protocolHandshake) "WA37V1 command channel acknowledged; accepts validated CA3 face files using 02 8E." else "Requires a verified WA37V1 Nordic UART handshake."),
            Capability(CapabilityId.BOOT_ANIMATION_TRANSFER, "Boot-animation transfer", SupportLevel.UNSUPPORTED, NO_PROTOCOL),
            Capability(CapabilityId.FIRMWARE_UPDATE, "Firmware update", SupportLevel.UNSUPPORTED, "No verified update mechanism."),
            Capability(CapabilityId.PRISM_OS_HANDSHAKE, "WA37V1 command handshake", if (o.protocolHandshake) SupportLevel.VERIFIED else if (o.servicesDiscovered && Uuids.NORDIC_UART_SERVICE in o.services) SupportLevel.AVAILABLE else if (o.servicesDiscovered) SupportLevel.UNSUPPORTED else SupportLevel.UNKNOWN, if (o.protocolHandshake) "Documented WA37V1 handshake acknowledged by the watch." else "Not verified yet; a device name alone is not proof."),
        )
    }

    fun dashboard(o: Observed): List<Capability> = evaluate(o).filter { it.showOnDashboard }

    fun has(list: List<Capability>, id: CapabilityId): Boolean = list.firstOrNull { it.id == id }?.usable == true
}
