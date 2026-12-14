package com.k1monfared.metronome.garmin

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import com.k1monfared.metronome.AddonProtocol
import com.k1monfared.metronome.Snapshot
import com.k1monfared.metronome.WatchLink
import com.k1monfared.metronome.Wire
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Lets the phone app use the watch link in this app. The phone app subscribes and gets the state of the link
 * whenever it changes, and sends requests that are answered when the watches have answered. Only apps signed
 * with the same key can bind to it, see the manifest.
 */
class WatchLinkService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val clients = mutableSetOf<Messenger>()
    private var link: WatchLink? = null

    private val handler = Handler(Looper.getMainLooper()) { m -> handle(m); true }
    private val messenger = Messenger(handler)

    override fun onBind(intent: Intent): IBinder = messenger.binder

    private fun handle(m: Message) {
        when (m.what) {
            AddonProtocol.SUBSCRIBE -> m.replyTo?.let { subscribe(it) }
            AddonProtocol.UNSUBSCRIBE -> clients.remove(m.replyTo)
            AddonProtocol.SEND -> m.replyTo?.let { to -> send(Wire.decodeSend(m.data.getString(AddonProtocol.KEY)), to) }
        }
    }

    private fun subscribe(client: Messenger) {
        clients.add(client)
        if (link == null) startLink()
        // A client that joins later gets the current state at once.
        link?.let { push(client, snapshotOf(it)) }
    }

    private fun snapshotOf(l: WatchLink) = Snapshot(l.status.value, l.devices.value, l.watchStates.value)

    private fun startLink() {
        val l = GarminWatchLink(applicationContext)
        link = l
        l.start(this)
        scope.launch {
            combine(l.status, l.devices, l.watchStates) { s, d, w -> Snapshot(s, d, w) }
                .collect { snap -> clients.toList().forEach { push(it, snap) } }
        }
    }

    private fun send(request: com.k1monfared.metronome.SendRequest?, client: Messenger) {
        val l = link
        if (request == null || l == null) return
        scope.launch {
            val results = l.send(request.message, request.to)
            reply(client, AddonProtocol.RESULT, Wire.encodeResult(request.req, results))
        }
    }

    private fun push(client: Messenger, snap: Snapshot) = reply(client, AddonProtocol.SNAPSHOT, Wire.encodeSnapshot(snap))

    private fun reply(client: Messenger, what: Int, json: String) {
        try {
            client.send(Message.obtain(null, what).apply { data = Bundle().apply { putString(AddonProtocol.KEY, json) } })
        } catch (_: RemoteException) {
            clients.remove(client)
        }
    }

    override fun onDestroy() {
        link?.stop()
        scope.cancel()
        super.onDestroy()
    }
}
