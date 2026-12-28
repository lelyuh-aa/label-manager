package com.leliukh.labelmanager.core.formatting.presentation

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Shows the digits typed into a text field as money, e.g. `612345` as `$612,345`; see [formatMoney].
 *
 * The field itself has to hold only the digits. If it held the formatted text, the cursor would
 * stay in place when a `$` or a comma appears before it, and the next digit would land in the
 * wrong position. Text that is not a plain number, or has leading zeros, is shown as it is.
 */
internal object MoneyVisualTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val money = text.text.toLongOrNull()?.let(::formatMoney)
        val digits = money?.indices?.filter { money[it].isDigit() }.orEmpty()
        return if (money == null || digits.size != text.length) {
            TransformedText(text, OffsetMapping.Identity)
        } else {
            TransformedText(AnnotatedString(money), DigitOffsets(digits))
        }
    }
}

/**
 * Maps the cursor between plain digits and the formatted amount. The cursor always sits right
 * after a digit, or before the first one.
 *
 * @param digits the positions of the digits in the formatted amount
 */
private class DigitOffsets(private val digits: List<Int>) : OffsetMapping {

    override fun originalToTransformed(offset: Int): Int =
        if (offset == 0) digits.first() else digits[offset - 1] + 1

    override fun transformedToOriginal(offset: Int): Int = digits.count { it < offset }
}
