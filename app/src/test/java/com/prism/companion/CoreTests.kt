package com.prism.companion

import com.prism.companion.bluetooth.*
import com.prism.companion.capabilities.*
import org.junit.Assert.*
import org.junit.Test

class ParsersTest {
    @Test fun battery_valid() = assertEquals(84, Parsers.batteryLevel(byteArrayOf(84)))
    @Test fun battery_over100_isNull() = assertNull(Parsers.batteryLevel(byteArrayOf(0xFF.toByte())))
    @Test fun battery_empty_isNull() = assertNull(Parsers.batteryLevel(byteArrayOf()))
    @Test fun hr_8bit() = assertEquals(68, Parsers.heartRate(byteArrayOf(0x00, 68)))
    @Test fun hr_16bit() = assertEquals(300, Parsers.heartRate(byteArrayOf(0x01, 0x2C, 0x01)))
    @Test fun hr_zero_isNull() = assertNull(Parsers.heartRate(byteArrayOf(0x00, 0)))
    @Test fun hr_short_isNull() = assertNull(Parsers.heartRate(byteArrayOf(0x01, 5)))
    @Test fun text_trimsNul() = assertEquals("KaHa Pte Ltd", Parsers.text("KaHa Pte Ltd\u0000\u0000".toByteArray()))
}

class BackoffTest {
    @Test fun grows_then_caps() {
        assertEquals(1_000L, Backoff.delayMs(0))
        assertEquals(2_000L, Backoff.delayMs(1))
        assertEquals(30_000L, Backoff.delayMs(10))
    }
    @Test fun bounded() {
        assertTrue(Backoff.shouldRetry(0))
        assertFalse(Backoff.shouldRetry(Backoff.MAX_ATTEMPTS))
    }
}

class GattQueueTest {
    @Test fun runs_one_at_a_time_in_order() {
        val q = GattQueue(); val log = mutableListOf<Int>()
        q.enqueue { log += 1; true }
        q.enqueue { log += 2; true }
        assertEquals(listOf(1), log)
        q.complete(); assertEquals(listOf(1, 2), log)
        q.complete(); assertEquals(0, q.pending)
    }
    @Test fun failed_start_does_not_block() {
        val q = GattQueue(); val log = mutableListOf<Int>()
        q.enqueue { log += 1; false }
        q.enqueue { log += 2; true }
        assertEquals(listOf(1, 2), log)
    }
}

class CapabilityEngineTest {
    private fun cap(list: List<Capability>, id: CapabilityId) = list.first { it.id == id }

    @Test fun nothing_connected_is_unknown_not_supported_claims() {
        val l = CapabilityEngine.evaluate(Observed())
        assertEquals(SupportLevel.UNKNOWN, cap(l, CapabilityId.BATTERY).level)
        assertEquals(SupportLevel.UNSUPPORTED, cap(l, CapabilityId.BOOT_ANIMATION_TRANSFER).level)
        assertEquals(SupportLevel.UNSUPPORTED, cap(l, CapabilityId.FIRMWARE_UPDATE).level)
    }
    @Test fun battery_verified_only_after_data() {
        val svc = setOf(Uuids.BATTERY_SERVICE)
        val l1 = CapabilityEngine.evaluate(Observed(servicesDiscovered = true, services = svc))
        assertEquals(SupportLevel.AVAILABLE, cap(l1, CapabilityId.BATTERY).level)
        val l2 = CapabilityEngine.evaluate(Observed(servicesDiscovered = true, services = svc, batteryRead = true))
        assertEquals(SupportLevel.VERIFIED, cap(l2, CapabilityId.BATTERY).level)
    }
    @Test fun missing_service_is_unsupported() {
        val l = CapabilityEngine.evaluate(Observed(servicesDiscovered = true, services = emptySet()))
        assertEquals(SupportLevel.UNSUPPORTED, cap(l, CapabilityId.HEART_RATE).level)
    }
    @Test fun name_alone_does_not_identify() {
        assertEquals(DeviceProfile.NONE, CapabilityEngine.identify("PRISM_8E23", emptySet(), null))
        assertEquals(DeviceProfile.GENERIC_BLE, CapabilityEngine.identify("PRISM_8E23", setOf(Uuids.BATTERY_SERVICE), null))
        assertEquals(DeviceProfile.KAHA_WA37V1_CANDIDATE, CapabilityEngine.identify("PRISM_8E23", setOf(Uuids.NORDIC_UART_SERVICE), null))
    }
    @Test fun spo2_never_claimed() {
        val l = CapabilityEngine.evaluate(Observed(servicesDiscovered = true, services = setOf(Uuids.NORDIC_UART_SERVICE)))
        assertFalse(cap(l, CapabilityId.SPO2).usable)
        assertFalse(cap(l, CapabilityId.NOTIFICATION_MIRROR).usable)
    }
}
