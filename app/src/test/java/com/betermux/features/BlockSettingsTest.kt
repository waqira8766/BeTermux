package com.betermux.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BlockSettingsTest {
    @Test
    fun blockSettingsAndDensityPersistAcrossReads() {
        val ctx = RuntimeEnvironment.getApplication()
        assertTrue(BeTermuxSettings.isBlockViewEnabled(ctx))
        assertEquals(BeTermuxSettings.DENSITY_COMFORT, BeTermuxSettings.getBlockDensity(ctx))

        BeTermuxSettings.setBlockViewEnabled(ctx, false)
        BeTermuxSettings.setBlockDensity(ctx, BeTermuxSettings.DENSITY_COMPACT)

        assertFalse(BeTermuxSettings.isBlockViewEnabled(ctx))
        assertEquals(BeTermuxSettings.DENSITY_COMPACT, BeTermuxSettings.getBlockDensity(ctx))
    }
}
