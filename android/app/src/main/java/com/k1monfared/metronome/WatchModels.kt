package com.k1monfared.metronome

import org.json.JSONArray
import java.text.Normalizer

/** One downloadable watch app file, for one or more watch models. */
data class WatchFile(val label: String, val file: String, val url: String, val kb: Int)

/** The watch app files, read from assets/models.json, which is a copy of docs/models.json. */
object WatchModels {
    /** Files marked "release" are attached to the GitHub release, the others are served by the web page. */
    const val RELEASE_URL = "https://github.com/k1monfared/metronome/releases/download/metronome-v1/"
    const val PAGE_URL = "https://k1monfared.com/metronome/downloads/"

    fun parse(json: String): List<WatchFile> {
        val out = ArrayList<WatchFile>()
        val series = JSONArray(json)
        for (s in 0 until series.length()) {
            val models = series.getJSONObject(s).getJSONArray("models")
            for (m in 0 until models.length()) {
                val files = models.getJSONObject(m).getJSONArray("files")
                for (f in 0 until files.length()) {
                    val o = files.getJSONObject(f)
                    val file = o.getString("file")
                    val base = if (o.getString("host") == "repo") PAGE_URL else RELEASE_URL
                    out += WatchFile(o.getString("label"), file, base + file, o.optInt("kb"))
                }
            }
        }
        return out
    }

    /** Lower case with accents removed, so "fenix" finds "fēnix". */
    fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

    /** Files where every word typed starts a word of the label, ignoring case and accents: "7" finds "7S" but not "47mm". */
    fun search(files: List<WatchFile>, query: String): List<WatchFile> {
        val words = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        return files.filter { f ->
            val tokens = fold(f.label).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
            words.all { w -> tokens.any { it.startsWith(w) } }
        }
    }
}
