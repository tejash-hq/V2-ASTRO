package com.example

import androidx.compose.ui.text.AnnotatedString
import com.example.ui.components.DateMaskVisualTransformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateMaskVisualTransformationTest {

    private val mask = DateMaskVisualTransformation()

    @Test
    fun formatsDigitsAndMaintainsValidBidirectionalOffsetMapping() {
        val samples = listOf(
            "" to "",
            "1" to "1",
            "11" to "11",
            "110" to "11/0",
            "1103" to "11/03",
            "11032" to "11/03/2",
            "110320" to "11/03/20",
            "1103201" to "11/03/201",
            "11032010" to "11/03/2010"
        )

        for ((raw, expected) in samples) {
            val transformed = mask.filter(AnnotatedString(raw))
            assertEquals("Formatted text for '$raw'", expected, transformed.text.text)

            var prevTrans = -1
            for (orig in 0..raw.length) {
                val mapped = transformed.offsetMapping.originalToTransformed(orig)
                assertTrue("origToTrans($orig) out of bounds for '$raw': $mapped", mapped in 0..expected.length)
                assertTrue("origToTrans not monotonic for '$raw'", mapped >= prevTrans)
                prevTrans = mapped
            }

            var prevOrig = -1
            for (trans in 0..expected.length) {
                val mapped = transformed.offsetMapping.transformedToOriginal(trans)
                assertTrue("transToOrig($trans) out of bounds for '$raw': $mapped", mapped in 0..raw.length)
                assertTrue("transToOrig not monotonic for '$raw'", mapped >= prevOrig)
                prevOrig = mapped
            }

            // End-of-input cursor stays cleanly at end of transformed string
            assertEquals(expected.length, transformed.offsetMapping.originalToTransformed(raw.length))
            assertEquals(raw.length, transformed.offsetMapping.transformedToOriginal(expected.length))
        }
    }
}
