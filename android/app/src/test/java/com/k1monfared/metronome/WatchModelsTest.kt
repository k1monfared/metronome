package com.k1monfared.metronome

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchModelsTest {
    private val json = File("src/main/assets/models.json").readText()
    private val files = WatchModels.parse(json)

    @Test fun theAppCopyMatchesTheWebPageData() {
        assertEquals(File("../../docs/models.json").readText(), json)
    }

    @Test fun everyWatchAppFileIsListedOnce() {
        assertEquals(134, files.size)
        assertEquals(files.size, files.map { it.file }.toSet().size)
    }

    @Test fun releaseFilesComeFromTheGithubRelease() {
        val f = files.first { it.file == "metronome-fenix7.prg" }
        assertEquals("https://github.com/k1monfared/metronome/releases/download/metronome-v1/metronome-fenix7.prg", f.url)
    }

    @Test fun repoFilesComeFromTheWebPage() {
        val f = files.first { it.file == "metronome-fenix843mm.prg" }
        assertEquals("https://k1monfared.com/metronome/downloads/metronome-fenix843mm.prg", f.url)
    }

    @Test fun searchIgnoresAccentsAndCase() {
        val found = WatchModels.search(files, "FENIX 7S")
        assertTrue(found.any { it.file == "metronome-fenix7s.prg" })
    }

    @Test fun searchNeedsEveryWord() {
        val found = WatchModels.search(files, "fenix 8 solar")
        assertTrue(found.isNotEmpty())
        assertTrue(found.all { "solar" in WatchModels.fold(it.label) && "8" in it.label })
    }

    @Test fun aNumberMatchesTheStartOfAWordNotTheMiddle() {
        val found = WatchModels.search(files, "fenix 7")
        assertTrue(found.isNotEmpty())
        assertTrue(found.none { it.label.startsWith("fēnix 9") || it.label.startsWith("fēnix 8") })
        assertTrue(found.all { Regex("\\b7").containsMatchIn(it.label) })
    }

    @Test fun anEmptyQueryFindsNothing() {
        assertTrue(WatchModels.search(files, "  ").isEmpty())
    }

    @Test fun anUnknownModelFindsNothing() {
        assertTrue(WatchModels.search(files, "toaster").isEmpty())
    }
}
