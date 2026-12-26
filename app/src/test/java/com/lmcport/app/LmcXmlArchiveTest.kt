package com.lmcport.app

import android.util.Xml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
class LmcXmlArchiveTest {
    @Test
    fun parsesSharedPreferencesValuesAndStringSets() {
        val xml = """
            <map>
                <string name="lib_contrast">1.1</string>
                <set name="pref_recent_items">
                    <string>first</string>
                    <string>second</string>
                </set>
            </map>
        """.trimIndent()

        val parameters = LmcXmlArchive.parseParameters(xml, Xml.newPullParser())

        assertEquals(2, parameters.size)
        assertEquals("lib_contrast", parameters[0].key)
        assertEquals("1.1", parameters[0].value)
        assertEquals("pref_recent_items", parameters[1].key)
        assertEquals(listOf("first", "second"), parameters[1].items)
    }

    @Test
    fun keepsUnknownKeysOutOfExecutableFilterMapping() {
        val parameters = listOf(
            LmcXmlParameter("lib_contrast", "float", "1.2"),
            LmcXmlParameter("lib_unknown_algorithm", "string", "opaque")
        )

        val mapping = LmcFilterImportMapper.map(parameters)

        assertEquals(1, mapping.recognized)
        assertEquals(1, mapping.skipped)
        assertTrue("lib_contrast" in mapping.recognizedKeys)
        assertFalse("lib_unknown_algorithm" in mapping.recognizedKeys)
        assertEquals(1.2f, mapping.config.contrast, 0.0001f)
    }

    @Test
    fun profileResolverNeverFallsBackToMainProfile() {
        val keys = setOf("lib_saturation_key", "lib_saturation_key_2")

        assertEquals(
            "lib_saturation_key_2",
            LmcProfileResolver.resolveExactKey("lib_saturation_key", LmcCameraProfile.AUX_1, keys)
        )
        assertNull(
            LmcProfileResolver.resolveExactKey("lib_contrast_key", LmcCameraProfile.AUX_1, keys)
        )
    }

    @Test
    fun xmlCopyEnforcesConfiguredSizeLimit() {
        val input = ByteArrayInputStream("12345".toByteArray())
        val output = ByteArrayOutputStream()

        val error = runCatching {
            LmcXmlArchive.copyWithSizeLimit(input, output, maxBytes = 4)
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(4, output.size())
    }
}
