package com.k1monfared.metronome.garmin

import com.garmin.android.connectiq.ConnectIQ.IQMessageStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FailureReasonTest {
    @Test fun failureReasonsAreSentences() {
        for (s in IQMessageStatus.entries) {
            if (s == IQMessageStatus.SUCCESS) continue
            val r = failureReason(s)
            assertTrue("empty reason for $s", r.isNotBlank() && r.endsWith("."))
        }
        assertEquals("The watch is not connected.", failureReason(IQMessageStatus.FAILURE_DEVICE_NOT_CONNECTED))
    }
}
