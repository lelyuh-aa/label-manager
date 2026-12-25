package com.leliukh.labelmanager.core.text.presentation

/** [TextCollation] for tests of code that uses it: plain order, matching ignores case only. */
class FakeTextCollation : TextCollation {

    override fun comparator(): Comparator<String> = naturalOrder()

    override fun searchKey(text: String): String = text.lowercase()
}
