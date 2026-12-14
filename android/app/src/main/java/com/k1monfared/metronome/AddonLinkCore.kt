package com.k1monfared.metronome

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The protocol with the watch add-on, with no Android in it so it can be tested. [sendRaw] gives one message
 * to the add-on and says whether it was taken. The Android side calls [connected], [received] and [disconnected].
 */
class AddonLinkCore(
    private val sendRaw: (what: Int, json: String) -> Boolean,
    private val answerTimeoutMs: Long = ANSWER_TIMEOUT_MS,
) {
    private val _status = MutableStateFlow<LinkStatus>(LinkStatus.Searching)
    val status: StateFlow<LinkStatus> = _status
    private val _devices = MutableStateFlow<List<WatchDevice>>(emptyList())
    val devices: StateFlow<List<WatchDevice>> = _devices
    private val _states = MutableStateFlow<Map<Long, WatchState>>(emptyMap())
    val watchStates: StateFlow<Map<Long, WatchState>> = _states

    private val waiting = ConcurrentHashMap<Int, CompletableDeferred<Map<Long, SendResult>>>()
    private val counter = AtomicInteger()
    @Volatile private var live = false

    fun connected() {
        live = true
        _status.value = LinkStatus.Searching
        sendRaw(AddonProtocol.SUBSCRIBE, "")
    }

    fun received(what: Int, json: String?) {
        when (what) {
            AddonProtocol.SNAPSHOT -> Wire.decodeSnapshot(json)?.let {
                _status.value = it.status
                _devices.value = it.devices
                _states.value = it.states
            }
            AddonProtocol.RESULT -> Wire.decodeResult(json)?.let { (req, results) -> waiting.remove(req)?.complete(results) }
        }
    }

    fun disconnected(reason: String) {
        live = false
        _status.value = LinkStatus.Unavailable(reason)
        _devices.value = emptyList()
        _states.value = emptyMap()
        val gone = waiting.keys.toList()
        gone.forEach { req -> waiting.remove(req)?.complete(failAll(emptySet(), reason)) }
    }

    suspend fun send(message: Map<String, Any>, to: Set<Long>): Map<Long, SendResult> {
        if (!live) return failAll(to, NOT_CONNECTED)
        val req = counter.incrementAndGet()
        val answer = CompletableDeferred<Map<Long, SendResult>>()
        waiting[req] = answer
        if (!sendRaw(AddonProtocol.SEND, Wire.encodeSend(req, to, message))) {
            waiting.remove(req)
            return failAll(to, NOT_CONNECTED)
        }
        val results = withTimeoutOrNull(answerTimeoutMs) { answer.await() }
        waiting.remove(req)
        if (results == null) return failAll(to, "The watch add-on did not answer.")
        // An add-on that stopped mid send completes the wait with an empty answer.
        return if (results.isEmpty()) failAll(to, NOT_CONNECTED) else results
    }

    private fun failAll(to: Set<Long>, reason: String) = to.associateWith { SendResult.Failed(reason) }

    companion object {
        /** A send to several watches tries each up to five times with waits, so the answer can take a while. */
        const val ANSWER_TIMEOUT_MS = 60_000L
        private const val NOT_CONNECTED = "The watch add-on is not running."
    }
}
