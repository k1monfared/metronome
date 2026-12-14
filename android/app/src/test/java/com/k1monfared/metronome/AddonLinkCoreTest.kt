package com.k1monfared.metronome

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddonLinkCoreTest {
    private val sent = mutableListOf<Pair<Int, String>>()
    private var accepts = true
    private fun core() = AddonLinkCore(sendRaw = { what, json -> sent.add(what to json); accepts })

    @Test fun startsSearchingAndAsksForUpdates() {
        val c = core()
        c.connected()
        assertEquals(LinkStatus.Searching, c.status.value)
        assertEquals(AddonProtocol.SUBSCRIBE, sent.single().first)
    }

    @Test fun snapshotsFillTheFlows() {
        val c = core()
        c.connected()
        val snap = Snapshot(LinkStatus.Ready, listOf(WatchDevice(1, "Fenix", true, true)), mapOf(1L to WatchState(true, 100, 4)))
        c.received(AddonProtocol.SNAPSHOT, Wire.encodeSnapshot(snap))
        assertEquals(LinkStatus.Ready, c.status.value)
        assertEquals(snap.devices, c.devices.value)
        assertEquals(snap.states, c.watchStates.value)
    }

    @Test fun badSnapshotIsIgnored() {
        val c = core()
        c.connected()
        c.received(AddonProtocol.SNAPSHOT, "nonsense")
        assertEquals(LinkStatus.Searching, c.status.value)
    }

    @Test fun sendWaitsForTheMatchingAnswer() = runTest {
        val c = core()
        c.connected()
        val result = async { c.send(mapOf("m" to 2), setOf(1L)) }
        runCurrent()
        val req = Wire.decodeSend(sent.last { it.first == AddonProtocol.SEND }.second)!!
        assertEquals(mapOf<String, Any>("m" to 2), req.message)
        c.received(AddonProtocol.RESULT, Wire.encodeResult(req.req + 99, mapOf(1L to SendResult.Failed("other"))))
        c.received(AddonProtocol.RESULT, Wire.encodeResult(req.req, mapOf(1L to SendResult.Delivered)))
        assertEquals(mapOf(1L to SendResult.Delivered), result.await())
    }

    @Test fun sendFailsPlainlyWhenThereIsNoConnection() = runTest {
        val c = core()
        val r = c.send(mapOf("m" to 2), setOf(1L, 2L))
        assertEquals(setOf(1L, 2L), r.keys)
        assertTrue(r.values.all { it is SendResult.Failed })
    }

    @Test fun sendFailsWhenTheAddonDoesNotTakeIt() = runTest {
        accepts = false
        val c = core()
        c.connected()
        assertTrue(c.send(mapOf("m" to 2), setOf(1L)).values.single() is SendResult.Failed)
    }

    @Test fun sendGivesUpAfterTheTimeout() = runTest {
        val c = AddonLinkCore(sendRaw = { w, j -> sent.add(w to j); true }, answerTimeoutMs = 1000)
        c.connected()
        val result = async { c.send(mapOf("m" to 2), setOf(1L)) }
        advanceTimeBy(1500)
        val r = result.await()
        assertTrue((r[1L] as SendResult.Failed).reason.contains("add-on"))
    }

    @Test fun losingTheAddonMakesTheLinkUnavailableAndFailsWaitingSends() = runTest {
        val c = core()
        c.connected()
        val result = async { c.send(mapOf("m" to 2), setOf(1L)) }
        runCurrent()
        c.disconnected("The watch add-on stopped.")
        assertEquals(LinkStatus.Unavailable("The watch add-on stopped."), c.status.value)
        assertTrue(c.devices.value.isEmpty())
        assertTrue(result.await().values.single() is SendResult.Failed)
    }
}
