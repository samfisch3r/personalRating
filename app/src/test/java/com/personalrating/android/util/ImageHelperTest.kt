package com.personalrating.android.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageHelperTest {

    @Test
    fun parseImageUris_handlesNullBlankAndWhitespace() {
        assertTrue(ImageHelper.parseImageUris(null).isEmpty())
        assertTrue(ImageHelper.parseImageUris("").isEmpty())
        assertTrue(ImageHelper.parseImageUris("   ,  , ").isEmpty())
    }

    @Test
    fun parseImageUris_splitsAndTrimsValidEntries() {
        val raw = " file:///a.jpg , file:///b.jpg,,file:///c.jpg "
        assertEquals(
            listOf("file:///a.jpg", "file:///b.jpg", "file:///c.jpg"),
            ImageHelper.parseImageUris(raw),
        )
    }
}
