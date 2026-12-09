package com.termux.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RaquazaHardwareTest {
    @Test fun cpuCountersExcludeGuestTimes() {
        assertEquals("cpu3" to (36L to 9L),
            RaquazaHardware.cpuCounters("cpu3 1 2 3 4 5 6 7 8 500 600"))
        assertNull(RaquazaHardware.cpuCounters("intr 1 2 3 4 5"))
        assertNull(RaquazaHardware.cpuCounters("cpu 1 2 no 4 5"))
    }

    @Test fun kgslRejectsMissingAndInvalidIntervals() {
        assertEquals(35, RaquazaHardware.gpuBusyInterval("350   1000"))
        assertEquals(0, RaquazaHardware.gpuBusyInterval("0 1000"))
        assertNull(RaquazaHardware.gpuBusyInterval("0 0"))
        assertNull(RaquazaHardware.gpuBusyInterval("101 100"))
        assertNull(RaquazaHardware.gpuBusyInterval("N/A"))
    }

    @Test fun utilizationRequiresValidCounterDeltas() {
        assertEquals(60, RaquazaHardware.utilization(100L to 60L, 200L to 100L))
        assertNull(RaquazaHardware.utilization(null, 100L to 60L))
        assertNull(RaquazaHardware.utilization(100L to 60L, 90L to 40L))
        assertNull(RaquazaHardware.utilization(100L to 10L, 105L to 20L))
    }
}
