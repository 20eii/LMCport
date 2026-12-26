package com.lmcport.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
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

    @Test fun importedRgbMatrixIsAppliedToFilterMatrix() {
        val matrix = cameraFilterMatrix(
            CameraFilterConfig(colorRr = 0f, colorRg = 1f, colorRb = 0f)
        ).array
        // First output channel now reads the green input channel.
        assertEquals(0f, matrix[0], 0.0001f)
        assertEquals(1f, matrix[1], 0.0001f)
        assertEquals(0f, matrix[2], 0.0001f)
    }

    @Test fun defaultRgbMatrixRemainsIdentity() {
        val matrix = cameraFilterMatrix(CameraFilterConfig()).array
        assertEquals(1f, matrix[0], 0.0001f)
        assertEquals(1f, matrix[6], 0.0001f)
        assertEquals(1f, matrix[12], 0.0001f)
    }
}
