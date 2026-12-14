package com.k1monfared.metronome

import com.k1monfared.metronome.FakeWatchLink.Companion.watch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The watch features only show when the watch add-on is installed. Without it the app is a phone metronome. */
@OptIn(ExperimentalCoroutinesApi::class)
class WatchAvailabilityTest {
    private val link = FakeWatchLink(listOf(watch(1, "Fenix")))
    private val player = FakePlayer()
    private var addonInstalled = false
    private val scope = TestScope(UnconfinedTestDispatcher())
    private fun vm() = MainViewModel(MemoryPresetStore(), link, player, MemorySelectionStore(), scope = scope, watchAddonInstalled = { addonInstalled })

    @Test fun tabsHideWatchWithoutTheAddon() {
        assertEquals(listOf(AppTab.METRONOME, AppTab.PRESETS, AppTab.SETTINGS), tabsFor(false))
    }

    @Test fun tabsShowWatchWithTheAddon() {
        assertEquals(listOf(AppTab.METRONOME, AppTab.WATCH, AppTab.PRESETS, AppTab.SETTINGS), tabsFor(true))
    }

    @Test fun availabilityFollowsTheAddonAfterARefresh() {
        val v = vm()
        assertFalse(v.watchAvailable.value)
        addonInstalled = true
        assertFalse("not until the app looks again", v.watchAvailable.value)
        v.refreshWatchAvailable()
        assertTrue(v.watchAvailable.value)
        addonInstalled = false
        v.refreshWatchAvailable()
        assertFalse(v.watchAvailable.value)
    }

    @Test fun startingOnTheWatchDoesNothingWithoutTheAddon() {
        val v = vm()
        v.startWith(StartTarget.WATCH)
        assertTrue(link.sent.isEmpty())
        assertFalse(player.playing.value)
    }

    @Test fun bothPlaysOnlyThePhoneWithoutTheAddon() {
        val v = vm()
        v.startWith(StartTarget.BOTH)
        assertTrue(link.sent.isEmpty())
        assertTrue(player.playing.value)
    }

    @Test fun sendingDoesNothingWithoutTheAddon() {
        val v = vm()
        v.sendCurrent()
        v.saveCurrent("Waltz")
        v.sendPreset("Waltz")
        assertTrue(link.sent.isEmpty())
    }

    @Test fun watchWorksWithTheAddon() {
        addonInstalled = true
        val v = vm()
        v.sendCurrent()
        assertFalse(link.sent.isEmpty())
    }
}
