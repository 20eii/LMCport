package com.lmcport.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterModelTest {
    @Test fun originalConfigIsMarkedOriginal() {
        assertTrue(CameraFilterConfig().isOriginal)
    }

    @Test fun studioPresetsStayWithinSupportedIntensityRange() {
        studioPreviewPresetConfigs.forEach { (_, config) ->
            assertTrue(config.intensity in 0f..1f)
        }
    }

    @Test fun defaultFilterHasNeutralContrastAndSaturation() {
        assertEquals(1f, CameraFilterConfig().contrast)
        assertEquals(1f, CameraFilterConfig().saturation)
    }
}
