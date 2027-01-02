package com.k1monfared.metronome.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class CueTimingTest {
    private val sr = 48000

    @Test fun aFrameAheadOfTheSpeakerWaitsForIt() {
        // The speaker played frame 1000 just now, frame 1000 + 4800 is heard 100 ms later.
        assertEquals(100L, CueTiming.delayMs(5800, 1000, 0, 0, sr))
    }

    @Test fun timePassedSinceTheTimestampIsTakenOff() {
        // The timestamp is 30 ms old, so 30 ms of the 100 have already gone by.
        assertEquals(70L, CueTiming.delayMs(5800, 1000, 0, 30_000_000, sr))
    }

    @Test fun aFrameAlreadyHeardIsCuedAtOnce() {
        assertEquals(0L, CueTiming.delayMs(500, 1000, 0, 0, sr))
    }

    @Test fun aWholeBufferOfLatencyIsTheBufferLength() {
        // Written 2048 frames beyond what has been heard at 48 kHz: about 42 ms.
        assertEquals(42L, CueTiming.delayMs(12048, 10000, 5_000_000_000, 5_000_000_000, sr))
    }

    @Test fun framesPastTheIntRangeStillWork() {
        val far = 3_000_000_000L
        assertEquals(1000L, CueTiming.delayMs(far + sr, far, 0, 0, sr))
    }
}

class LoudnessTest {
    @Test fun theirOwnVolumeIsNoBoost() {
        assertEquals(0, Loudness.gainMillibels(100))
        assertEquals(0, Loudness.gainMillibels(50))
    }

    @Test fun doubleIsSixDecibels() {
        assertEquals(602, Loudness.gainMillibels(200))
    }

    @Test fun everyChoiceIsLouderThanTheLast() {
        val gains = com.k1monfared.metronome.Limits.BEEP_BOOSTS.map { Loudness.gainMillibels(it) }
        assertEquals(gains.sorted(), gains)
        assertEquals(listOf(0, 352, 602, 954), gains)
    }
}
