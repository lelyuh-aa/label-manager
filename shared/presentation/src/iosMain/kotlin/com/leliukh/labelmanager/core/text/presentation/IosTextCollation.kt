package com.leliukh.labelmanager.core.text.presentation

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSCaseInsensitiveSearch
import platform.Foundation.NSDiacriticInsensitiveSearch
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.currentLocale
import platform.Foundation.localizedCompare
import platform.Foundation.stringByFoldingWithOptions

/** [TextCollation] with the rules of the user's current locale, from Foundation. */
@OptIn(BetaInteropApi::class)
internal class IosTextCollation : TextCollation {

    override fun comparator(): Comparator<String> =
        Comparator { a, b -> NSString.create(string = a).localizedCompare(b).toInt() }

    override fun searchKey(text: String): String =
        NSString.create(string = text)
            .stringByFoldingWithOptions(
                NSCaseInsensitiveSearch or NSDiacriticInsensitiveSearch,
                NSLocale.currentLocale,
            )
            .lowercase()
}
