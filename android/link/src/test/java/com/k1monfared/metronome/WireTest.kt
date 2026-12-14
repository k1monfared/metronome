package com.k1monfared.metronome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WireTest {
    @Test fun messageKeepsIntsAndIntLists() {
        val m = mapOf<String, Any>("m" to 1, "bpm" to 120, "pattern" to listOf(2, 1, 0, 1))
        val back = Wire.decodeSend(Wire.encodeSend(7, setOf(3L, 9L), m))!!
        assertEquals(7, back.req)
        assertEquals(setOf(3L, 9L), back.to)
        assertEquals(m, back.message)
    }

    @Test fun bigDeviceIdsSurvive() {
        val id = 3_000_000_000L
        val back = Wire.decodeSend(Wire.encodeSend(1, setOf(id), mapOf("m" to 2)))!!
        assertEquals(setOf(id), back.to)
    }

    @Test fun snapshotRoundTrips() {
        val snap = Snapshot(
            LinkStatus.Ready,
            listOf(WatchDevice(1, "Fenix", true, true), WatchDevice(2, "Venu", false, null), WatchDevice(3, "Edge", true, false)),
            mapOf(1L to WatchState(true, 90, 3)),
        )
        assertEquals(snap, Wire.decodeSnapshot(Wire.encodeSnapshot(snap)))
    }

    @Test fun everyStatusRoundTrips() {
        for (s in listOf(LinkStatus.Ready, LinkStatus.Searching, LinkStatus.Unavailable("Garmin Connect is not installed."))) {
            assertEquals(s, Wire.decodeSnapshot(Wire.encodeSnapshot(Snapshot(s, emptyList(), emptyMap())))!!.status)
        }
    }

    @Test fun resultsRoundTrip() {
        val r = mapOf(1L to SendResult.Delivered, 2L to SendResult.Failed("The watch is not connected."))
        val back = Wire.decodeResult(Wire.encodeResult(5, r))!!
        assertEquals(5, back.first)
        assertEquals(r, back.second)
    }

    @Test fun garbageGivesNullNotACrash() {
        assertNull(Wire.decodeSend("not json"))
        assertNull(Wire.decodeSend("{}"))
        assertNull(Wire.decodeSnapshot(""))
        assertNull(Wire.decodeSnapshot("{\"status\":{\"kind\":\"other\"}}"))
        assertNull(Wire.decodeResult("[1]"))
        assertNull(Wire.decodeSend(null))
    }

    @Test fun unsupportedValuesAreDroppedNotSent() {
        val back = Wire.decodeSend(Wire.encodeSend(1, setOf(1L), mapOf("m" to 1, "bad" to "text")))!!
        assertTrue("bad" !in back.message)
    }
}
