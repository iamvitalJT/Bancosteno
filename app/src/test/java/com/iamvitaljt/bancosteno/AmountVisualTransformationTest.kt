package com.iamvitaljt.bancosteno

import androidx.compose.ui.text.AnnotatedString
import com.iamvitaljt.bancosteno.ui.util.ThousandsSeparatorVisualTransformation
import com.iamvitaljt.bancosteno.ui.util.formatAmountForInput
import com.iamvitaljt.bancosteno.ui.util.hasAmountFormatError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountVisualTransformationTest {

    private val transformation = ThousandsSeparatorVisualTransformation()

    @Test
    fun testThousandsSeparatorFormatting() {
        assertEquals("", transformation.filter(AnnotatedString("")).text.text)
        assertEquals("3", transformation.filter(AnnotatedString("3")).text.text)
        assertEquals("30", transformation.filter(AnnotatedString("30")).text.text)
        assertEquals("300", transformation.filter(AnnotatedString("300")).text.text)
        assertEquals("3.000", transformation.filter(AnnotatedString("3000")).text.text)
        assertEquals("30.000", transformation.filter(AnnotatedString("30000")).text.text)
        assertEquals("300.000", transformation.filter(AnnotatedString("300000")).text.text)
        assertEquals("3.000.000", transformation.filter(AnnotatedString("3000000")).text.text)
        assertEquals("3.000,54", transformation.filter(AnnotatedString("3000,54")).text.text)
        assertEquals("300,54", transformation.filter(AnnotatedString("300,54")).text.text)
        assertEquals("3.000,", transformation.filter(AnnotatedString("3000,")).text.text)
        assertEquals(",50", transformation.filter(AnnotatedString(",50")).text.text)
    }

    @Test
    fun testInvalidCharactersLeftUnmodified() {
        // If it contains a dot or letters, it is not formatted with thousand separators
        assertEquals("3000.54", transformation.filter(AnnotatedString("3000.54")).text.text)
        assertEquals("3.000", transformation.filter(AnnotatedString("3.000")).text.text)
        assertEquals("3000abc", transformation.filter(AnnotatedString("3000abc")).text.text)
        assertEquals("12,34,56", transformation.filter(AnnotatedString("12,34,56")).text.text)
    }

    @Test
    fun testOffsetMapping() {
        val result = transformation.filter(AnnotatedString("3000,54"))
        assertEquals("3.000,54", result.text.text)
        val mapping = result.offsetMapping

        // Original "3000,54" (length 7) -> Transformed "3.000,54" (length 8)
        // Original indices:
        // 0 (before 3) -> 0
        // 1 (after 3) -> 2 (after 3 and dot)
        // 4 (after last 0) -> 5
        // 5 (after comma) -> 6
        // 7 (after 4) -> 8
        assertEquals(0, mapping.originalToTransformed(0))
        assertEquals(2, mapping.originalToTransformed(1))
        assertEquals(5, mapping.originalToTransformed(4))
        assertEquals(6, mapping.originalToTransformed(5))
        assertEquals(8, mapping.originalToTransformed(7))

        // Transformed to Original:
        assertEquals(0, mapping.transformedToOriginal(0))
        assertEquals(1, mapping.transformedToOriginal(1)) // before dot
        assertEquals(1, mapping.transformedToOriginal(2)) // after dot
        assertEquals(4, mapping.transformedToOriginal(5))
        assertEquals(7, mapping.transformedToOriginal(8))
    }

    @Test
    fun testHasAmountFormatError() {
        assertFalse(hasAmountFormatError(""))
        assertFalse(hasAmountFormatError("300"))
        assertFalse(hasAmountFormatError("3000"))
        assertFalse(hasAmountFormatError("3000,54"))
        assertFalse(hasAmountFormatError("3000,"))
        assertFalse(hasAmountFormatError(",50"))

        // Invalid: contains dot
        assertTrue(hasAmountFormatError("3000.54"))
        assertTrue(hasAmountFormatError("3.000"))
        assertTrue(hasAmountFormatError("."))

        // Invalid: multiple commas
        assertTrue(hasAmountFormatError("3000,50,10"))

        // Invalid: non-digit characters
        assertTrue(hasAmountFormatError("3000a"))
        assertTrue(hasAmountFormatError("$3000"))
        assertTrue(hasAmountFormatError("300 0"))
        assertTrue(hasAmountFormatError("-3000"))
    }

    @Test
    fun testFormatAmountForInput() {
        assertEquals("", formatAmountForInput(0.0))
        assertEquals("3000", formatAmountForInput(3000.0))
        assertEquals("3000,54", formatAmountForInput(3000.54))
        assertEquals("0,5", formatAmountForInput(0.5))
        assertEquals("1234567,89", formatAmountForInput(1234567.89))
    }
}
