package com.k1monfared.metronome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenDimTest {
    private val dimWhilePlaying = ScreenSettings(KeepOn.PLAYING, dim = true)

    @Test fun notDimmedWhileTheUserIsActive() {
        assertFalse(shouldDim(dimWhilePlaying, playing = true, idleMs = 5_000, timeoutMs = 30_000))
    }

    @Test fun dimmedOnceThePhonesOwnTimeoutHasPassed() {
        assertTrue(shouldDim(dimWhilePlaying, playing = true, idleMs = 30_000, timeoutMs = 30_000))
        assertTrue(shouldDim(dimWhilePlaying, playing = true, idleMs = 120_000, timeoutMs = 60_000))
    }

    @Test fun neverDimmedWhenTheScreenIsNotKeptOn() {
        assertFalse(shouldDim(dimWhilePlaying, playing = false, idleMs = 120_000, timeoutMs = 30_000))
        assertFalse(shouldDim(ScreenSettings(KeepOn.NEVER, dim = true), playing = true, idleMs = 120_000, timeoutMs = 30_000))
    }

    @Test fun neverDimmedWithNormalBrightness() {
        assertFalse(shouldDim(ScreenSettings(KeepOn.ALWAYS, dim = false), playing = true, idleMs = 120_000, timeoutMs = 30_000))
    }

    @Test fun timeoutFromThePhonesSetting() {
        assertEquals(60_000L, screenTimeoutMs(60_000))
        assertEquals(DEFAULT_SCREEN_TIMEOUT_MS, screenTimeoutMs(null))
        assertEquals(DEFAULT_SCREEN_TIMEOUT_MS, screenTimeoutMs(0))
        // "Never" is stored as a huge number, so the screen is not dimmed in any real session.
        assertFalse(shouldDim(ScreenSettings(KeepOn.ALWAYS, dim = true), true, 8 * 60 * 60 * 1000L, screenTimeoutMs(Int.MAX_VALUE)))
    }
}
