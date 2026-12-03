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

    @Test fun ca3FaceUploadFramesCarryFaceIdAndExactFileSize() {
        val size = 565_252
        val face = ByteArray(size)
        face[0] = 0x03
        face[1] = 0x00
        face[2] = (size and 0xff).toByte()
        face[3] = ((size shr 8) and 0xff).toByte()
        face[4] = ((size shr 16) and 0xff).toByte()
        face[5] = ((size shr 24) and 0xff).toByte()
        face[6] = 0xE1.toByte()
        face[7] = 0x60
        face[0x1C] = 0x70
        face[0x1D] = 0x01
        face[0x1E] = 0xC0.toByte()
        face[0x1F] = 0x01

        val packets = NordicUartProtocol.faceUploadFrames(face)
        assertEquals((size + 2 + 12 + 145) / 146, packets.size)
        assertEquals(150, packets.first().size)
        assertEquals(0x7F, packets.first()[0].toInt() and 0xff)
        assertEquals(0x02, packets.first()[8].toInt() and 0xff)
        assertEquals(0x8E, packets.first()[9].toInt() and 0xff)
        assertEquals(0xE4, packets.first()[12].toInt() and 0xff)
        assertEquals(0x03, packets.first()[13].toInt() and 0xff)
        assertEquals(0x04, packets.first()[14].toInt() and 0xff)
        assertEquals(0xA0, packets.first()[15].toInt() and 0xff)
    }

    @Test fun ca3FaceUploadRejectsWrongTemplateFamily() {
        val invalid = ByteArray(64)
        assertThrows(IllegalArgumentException::class.java) { NordicUartProtocol.faceUploadFrames(invalid) }
    }

    @Test fun selectingUploadedFaceUsesDocumentedFaceIdPayload() {
        assertArrayEquals(
            byteArrayOf(0x02, 0x8F.toByte(), 0x06, 0x00, 0xE4.toByte(), 0x03),
            NordicUartProtocol.selectWatchFace(996),
        )
    }

    @Test fun faceSelectionRejectsOutOfRangeIds() {
        assertThrows(IllegalArgumentException::class.java) { NordicUartProtocol.selectWatchFace(65536) }
    }

    @Test fun malformedFrameIsRejected() {
        assertNull(NordicUartProtocol.parse(byteArrayOf(0x06, 0x80, 0x20, 0x00, 72)))
    }
}
