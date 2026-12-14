package com.k1monfared.metronome

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import kotlinx.coroutines.flow.StateFlow

/** The watch link, through the watch add-on. This app has no Garmin code, the add-on has it all. */
class AddonWatchLink(context: Context) : WatchLink {
    private val appContext = context.applicationContext
    private var service: Messenger? = null
    private var bound = false

    private val incoming: Messenger = Messenger(Handler(Looper.getMainLooper()) { m ->
        core.received(m.what, m.data.getString(AddonProtocol.KEY))
        true
    })

    private val core: AddonLinkCore = AddonLinkCore(sendRaw = { what, json ->
        val s = service
        try {
            if (s == null) false
            else {
                s.send(Message.obtain(null, what).apply {
                    replyTo = incoming
                    data = Bundle().apply { putString(AddonProtocol.KEY, json) }
                })
                true
            }
        } catch (_: RemoteException) {
            false
        }
    })

    override val status: StateFlow<LinkStatus> get() = core.status
    override val devices: StateFlow<List<WatchDevice>> get() = core.devices
    override val watchStates: StateFlow<Map<Long, WatchState>> get() = core.watchStates

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            service = Messenger(binder)
            core.connected()
        }

        override fun onServiceDisconnected(name: ComponentName) {
            service = null
            core.disconnected("The watch add-on stopped.")
        }

        override fun onBindingDied(name: ComponentName) {
            service = null
            core.disconnected("The watch add-on stopped.")
        }
    }

    override fun start(context: Context) {
        if (bound) return
        val intent = Intent().setClassName(AddonProtocol.PACKAGE, AddonProtocol.SERVICE)
        bound = try {
            appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        } catch (_: SecurityException) {
            false
        }
        if (!bound) core.disconnected("The watch add-on is not installed, or was not signed by the same key.")
    }

    override suspend fun send(message: Map<String, Any>, to: Set<Long>): Map<Long, SendResult> = core.send(message, to)

    override fun stop() {
        if (!bound) return
        try { service?.send(Message.obtain(null, AddonProtocol.UNSUBSCRIBE).apply { replyTo = incoming }) } catch (_: RemoteException) {}
        appContext.unbindService(connection)
        bound = false
        service = null
    }
}
