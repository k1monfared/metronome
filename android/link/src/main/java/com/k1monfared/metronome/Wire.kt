package com.k1monfared.metronome

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Everything the watch add-on tells the phone app: link status, the watches, and what each one reported. */
data class Snapshot(val status: LinkStatus, val devices: List<WatchDevice>, val states: Map<Long, WatchState>)

/** A request to send [message] to the watches in [to]. [req] pairs the answer with the request. */
data class SendRequest(val req: Int, val to: Set<Long>, val message: Map<String, Any>)

/**
 * The text that travels between the phone app and the watch add-on, as JSON. Both sides use this one file, so
 * they cannot drift apart. Decoding never throws: anything that does not fit gives null.
 */
object Wire {
    fun encodeSend(req: Int, to: Set<Long>, message: Map<String, Any>): String = JSONObject()
        .put("req", req)
        .put("to", JSONArray(to.toList()))
        .put("message", JSONObject().also { o ->
            // The watch only understands whole numbers and lists of them, so nothing else is sent.
            message.forEach { (k, v) ->
                when (v) {
                    is Number -> o.put(k, v.toInt())
                    is List<*> -> o.put(k, JSONArray(v.filterIsInstance<Number>().map { it.toInt() }))
                }
            }
        })
        .toString()

    fun decodeSend(text: String?): SendRequest? = parse(text) { o ->
        val msg = o.getJSONObject("message")
        val message = mutableMapOf<String, Any>()
        for (k in msg.keys()) {
            when (val v = msg.get(k)) {
                is Number -> message[k] = v.toInt()
                is JSONArray -> message[k] = (0 until v.length()).map { v.getInt(it) }
            }
        }
        val to = o.getJSONArray("to")
        SendRequest(o.getInt("req"), (0 until to.length()).map { to.getLong(it) }.toSet(), message)
    }

    fun encodeSnapshot(s: Snapshot): String = JSONObject()
        .put("status", when (val st = s.status) {
            is LinkStatus.Ready -> JSONObject().put("kind", "ready")
            is LinkStatus.Searching -> JSONObject().put("kind", "searching")
            is LinkStatus.Unavailable -> JSONObject().put("kind", "unavailable").put("reason", st.reason)
        })
        .put("devices", JSONArray(s.devices.map { d ->
            JSONObject().put("id", d.id).put("name", d.name).put("connected", d.connected)
                .put("installed", d.appInstalled ?: JSONObject.NULL)
        }))
        .put("states", JSONArray(s.states.map { (id, st) ->
            JSONObject().put("id", id).put("running", st.running).put("bpm", st.bpm).put("beats", st.beats)
        }))
        .toString()

    fun decodeSnapshot(text: String?): Snapshot? = parse(text) { o ->
        val st = o.getJSONObject("status")
        val status = when (st.getString("kind")) {
            "ready" -> LinkStatus.Ready
            "searching" -> LinkStatus.Searching
            "unavailable" -> LinkStatus.Unavailable(st.getString("reason"))
            else -> return@parse null
        }
        val ds = o.getJSONArray("devices")
        val devices = (0 until ds.length()).map { i ->
            val d = ds.getJSONObject(i)
            WatchDevice(d.getLong("id"), d.getString("name"), d.getBoolean("connected"),
                if (d.isNull("installed")) null else d.getBoolean("installed"))
        }
        val ss = o.getJSONArray("states")
        val states = (0 until ss.length()).associate { i ->
            val s = ss.getJSONObject(i)
            s.getLong("id") to WatchState(s.getBoolean("running"), s.getInt("bpm"), s.getInt("beats"))
        }
        Snapshot(status, devices, states)
    }

    fun encodeResult(req: Int, results: Map<Long, SendResult>): String = JSONObject()
        .put("req", req)
        .put("results", JSONArray(results.map { (id, r) ->
            JSONObject().put("id", id).also {
                if (r is SendResult.Failed) it.put("failed", r.reason)
            }
        }))
        .toString()

    fun decodeResult(text: String?): Pair<Int, Map<Long, SendResult>>? = parse(text) { o ->
        val rs = o.getJSONArray("results")
        o.getInt("req") to (0 until rs.length()).associate { i ->
            val r = rs.getJSONObject(i)
            r.getLong("id") to (if (r.has("failed")) SendResult.Failed(r.getString("failed")) else SendResult.Delivered)
        }
    }

    private inline fun <T> parse(text: String?, read: (JSONObject) -> T?): T? {
        if (text == null) return null
        return try { read(JSONObject(text)) } catch (_: JSONException) { null }
    }
}

/** The names both apps agree on for the link between them. */
object AddonProtocol {
    const val PACKAGE = "com.k1monfared.metronome.garmin"
    const val SERVICE = "com.k1monfared.metronome.garmin.WatchLinkService"
    const val PERMISSION = "com.k1monfared.metronome.permission.WATCH_LINK"

    /** The key of the text in a message's bundle. */
    const val KEY = "json"

    // Phone app to add-on
    const val SUBSCRIBE = 1
    const val UNSUBSCRIBE = 2
    const val SEND = 3

    // Add-on to phone app
    const val SNAPSHOT = 10
    const val RESULT = 11
}
