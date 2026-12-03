package com.prism.companion.bluetooth

import java.util.UUID

/** Bluetooth SIG 16-bit UUID helper and the UUIDs this app knows about. */
object Uuids {
    fun short(v: Int): UUID = UUID.fromString(String.format("%08x-0000-1000-8000-00805f9b34fb", v))

    val BATTERY_SERVICE = short(0x180F)
    val BATTERY_LEVEL = short(0x2A19)
    val HEART_RATE_SERVICE = short(0x180D)
    val HEART_RATE_MEASUREMENT = short(0x2A37)
    val DEVICE_INFO_SERVICE = short(0x180A)
    val HEALTH_THERMOMETER_SERVICE = short(0x1809)
    val BLOOD_PRESSURE_SERVICE = short(0x1810)
    val RUNNING_SPEED_CADENCE_SERVICE = short(0x1814)
    val CYCLING_SPEED_CADENCE_SERVICE = short(0x1816)
    val LOCATION_NAVIGATION_SERVICE = short(0x1819)
    val PULSE_OXIMETER_SERVICE = short(0x1822)
    val FITNESS_MACHINE_SERVICE = short(0x1826)
    val WEIGHT_SCALE_SERVICE = short(0x181D)
    val MANUFACTURER_NAME = short(0x2A29)
    val MODEL_NUMBER = short(0x2A24)
    val HARDWARE_REVISION = short(0x2A27)
    val FIRMWARE_REVISION = short(0x2A26)
    val SOFTWARE_REVISION = short(0x2A28)
    val CCCD = short(0x2902)

    /** Nordic UART service observed on the WA37V1. Presence only; no commands are sent. */
    val NORDIC_UART_SERVICE: UUID = UUID.fromString("6e400001-b5a3-f393-e0a9-e50e24dcca9e")
    val NORDIC_UART_TX: UUID = UUID.fromString("6e400002-b5a3-f393-e0a9-e50e24dcca9e")
    val NORDIC_UART_RX: UUID = UUID.fromString("6e400003-b5a3-f393-e0a9-e50e24dcca9e")

    fun describe(u: UUID): String = when (u) {
        BATTERY_SERVICE -> "0x180F · Battery Service"
        HEART_RATE_SERVICE -> "0x180D · Heart Rate"
        DEVICE_INFO_SERVICE -> "0x180A · Device Information"
        NORDIC_UART_SERVICE -> "Nordic UART (protocol unverified)"
        else -> u.toString()
    }
}
