package com.prism.companion.bluetooth

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class NordicUartProtocolTests {
    @Test fun commandFrameUsesLittleEndianLength() {
        val packet = NordicUartProtocol.frame(0x04, 0x81, byteArrayOf(1, 1, 0x50, 0x28))
        assertArrayEquals(byteArrayOf(0x04, 0x81.toByte(), 0x08, 0x00, 1, 1, 0x50, 0x28), packet)
    }

    @Test fun parserReturnsCommandAndPayload() {
        val packet = NordicUartProtocol.frame(0x80, 0x86, byteArrayOf(1))
        val parsed = NordicUartProtocol.parse(packet)!!
        assertEquals(0x80, parsed.group)
        assertEquals(0x86, parsed.command)
        assertArrayEquals(byteArrayOf(1), parsed.payload)
    }

    @Test fun liveHeartRateReadsFirstMeasurementByte() {
        val packet = NordicUartProtocol.frame(0x06, 0x80, byteArrayOf(72, 120, 110, 18, 4))
        assertEquals(72, NordicUartProtocol.liveHeartRate(NordicUartProtocol.parse(packet)!!))
    }

    @Test fun liveStepsReadsLittleEndianCounters() {
        val payload = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(5432).putFloat(1250f).putFloat(212f).array()
        val packet = NordicUartProtocol.frame(0x06, 0x81, payload)
        val parsed = NordicUartProtocol.liveSteps(NordicUartProtocol.parse(packet)!!)!!
        assertEquals(5432, parsed.steps)
        assertEquals(1250, parsed.distanceMeters)
        assertEquals(212, parsed.calories)
    }

    @Test fun malformedFrameIsRejected() {
        assertNull(NordicUartProtocol.parse(byteArrayOf(0x06, 0x80, 0x20, 0x00, 72)))
    }
}
