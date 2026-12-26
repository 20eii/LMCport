package com.lmcport.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFilterMatrixTest {
    @Test fun convertsAndroidMatrixToOpenGlLayout() {
        val input = FloatArray(20) { it.toFloat() }
        val expected = floatArrayOf(
            0f, 5f, 10f, 15f,
            1f, 6f, 11f, 16f,
            2f, 7f, 12f, 17f,
            4f, 9f, 14f, 19f
        )
        assertArrayEquals(expected, colorMatrix4x5ToOpenGl4x4(input), 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidAndroidMatrixSize() {
        colorMatrix4x5ToOpenGl4x4(FloatArray(19))
    }
}
