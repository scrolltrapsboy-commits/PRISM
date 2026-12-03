package com.prism.companion.bluetooth

import com.prism.companion.capabilities.WatchGeometry
import com.prism.companion.capabilities.WatchShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalWatchDetectionTests {
    @Test fun watchNamesAreCandidatesButPhonesAndAudioAreNot() {
        assertTrue(WatchDiscovery.isWatchCandidate("Galaxy Watch6", emptySet()))
        assertTrue(WatchDiscovery.isWatchCandidate("Unknown peripheral", setOf(Uuids.HEART_RATE_SERVICE)))
        assertFalse(WatchDiscovery.isWatchCandidate("iPhone Vinayak", emptySet()))
        assertFalse(WatchDiscovery.isWatchCandidate("AirPods Pro", setOf(Uuids.BATTERY_SERVICE)))
    }

    @Test fun geometryUsesModelHintsAndKeepsUnknownExplicit() {
        assertEquals(WatchShape.ROUND, WatchGeometry.infer("SM-R960", "Galaxy Watch6").shape)
        assertEquals(WatchShape.SQUARE, WatchGeometry.infer("Series 9", "Apple Watch").shape)
        assertEquals(WatchShape.RECTANGULAR, WatchGeometry.infer("Ultima Prism", "boAt").shape)
        assertEquals(WatchShape.UNKNOWN, WatchGeometry.infer("Model 123", "BLE device").shape)
    }
}
