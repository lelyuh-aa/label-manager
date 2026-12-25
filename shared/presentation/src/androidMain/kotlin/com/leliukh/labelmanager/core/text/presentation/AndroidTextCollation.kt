package com.leliukh.labelmanager.core.text.presentation

import java.text.Collator
import java.text.Normalizer

private val DIACRITICS = Regex("\\p{Mn}+")

/** [TextCollation] with the rules of the device's default locale. */
internal class AndroidTextCollation : TextCollation {

    override fun comparator(): Comparator<String> {
        val collator = Collator.getInstance()
        return Comparator { a, b -> collator.compare(a, b) }
    }

    override fun searchKey(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase()
}
