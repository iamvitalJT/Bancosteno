package com.iamvitaljt.bancosteno.ui.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.math.BigDecimal
import kotlin.math.abs

/**
 * VisualTransformation that dynamically formats amounts by inserting thousand separators ('.')
 * every 3 digits to the left of the decimal separator (',').
 *
 * It does not alter the underlying text value.
 * If the input contains invalid characters (e.g. '.', letters, or multiple commas),
 * it returns the text unmodified so that the user sees what they typed.
 */
class ThousandsSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        // If there are invalid characters, a dot, or multiple commas, don't format
        if (hasAmountFormatError(raw)) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val commaIndex = raw.indexOf(',')
        val intLen = if (commaIndex != -1) commaIndex else raw.length

        // If the integer part has 3 or fewer digits, no thousands dots are needed
        if (intLen <= 3) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val transformed = StringBuilder()
        val origToTrans = IntArray(raw.length + 1)
        val transToOrig = mutableListOf<Int>()

        for (i in 0 until raw.length) {
            origToTrans[i] = transformed.length
            val char = raw[i]
            transformed.append(char)
            transToOrig.add(i)

            // Insert a dot if we are in the integer part and 3 digits remain to the right
            if (i < intLen && (intLen - (i + 1)) > 0 && (intLen - (i + 1)) % 3 == 0) {
                transformed.append('.')
                transToOrig.add(i + 1)
            }
        }
        origToTrans[raw.length] = transformed.length
        transToOrig.add(raw.length)

        val transToOrigArray = transToOrig.toIntArray()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                return origToTrans[clamped].coerceIn(0, transformed.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, transToOrigArray.size - 1)
                return transToOrigArray[clamped].coerceIn(0, raw.length)
            }
        }

        return TransformedText(AnnotatedString(transformed.toString()), offsetMapping)
    }
}

/**
 * Checks whether the amount text contains any invalid character.
 * Valid characters are only digits [0-9] and at most one decimal comma (',').
 * Returns true if text contains '.', characters other than digits and comma, or more than one comma.
 */
fun hasAmountFormatError(text: String): Boolean {
    if (text.isEmpty()) return false
    if (text.contains('.')) return true
    if (text.count { it == ',' } > 1) return true
    return text.any { !it.isDigit() && it != ',' }
}

/**
 * Converts a numeric amount (Double) into the input string format using ',' for decimals
 * and without thousands dots (e.g. 3000.54 -> "3000,54", 3000.0 -> "3000").
 */
fun formatAmountForInput(amount: Double): String {
    val absAmt = abs(amount)
    if (absAmt == 0.0) return ""
    return BigDecimal.valueOf(absAmt)
        .stripTrailingZeros()
        .toPlainString()
        .replace('.', ',')
}
