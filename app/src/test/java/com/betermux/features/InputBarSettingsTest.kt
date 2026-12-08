package com.betermux.features

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class InputBarSettingsTest {
    @Test
    fun inputPositionSettingPersistsTopAndBottom() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(BeTermuxSettings.INPUT_POSITION_BOTTOM, BeTermuxSettings.getInputBarPosition(context))
        BeTermuxSettings.setInputBarPosition(context, BeTermuxSettings.INPUT_POSITION_TOP)
        assertEquals(BeTermuxSettings.INPUT_POSITION_TOP, BeTermuxSettings.getInputBarPosition(context))
        BeTermuxSettings.setInputBarPosition(context, "invalid")
        assertEquals(BeTermuxSettings.INPUT_POSITION_BOTTOM, BeTermuxSettings.getInputBarPosition(context))
    }
}
