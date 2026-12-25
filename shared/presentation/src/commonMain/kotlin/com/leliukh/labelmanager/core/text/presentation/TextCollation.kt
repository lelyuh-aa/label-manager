package com.leliukh.labelmanager.core.text.presentation

/**
 * Compares text the way the user's language does, for sorting and searching. Each platform
 * implements it with its own language rules.
 */
public interface TextCollation {

    /**
     * Orders texts as the user's language does, e.g. "Émile" between "Eli" and "Fatou". Taken
     * anew for each sort, so a change of the language applies at once.
     */
    public fun comparator(): Comparator<String>

    /**
     * The text as search compares it: lower case and without accents, so "theo" finds "Théo"
     * and "cote" finds "Côte d’Ivoire".
     */
    public fun searchKey(text: String): String
}

/**
 * Whether [text] contains [query] as search compares them; a blank query matches everything.
 *
 * @param text the text searched in
 * @param query what the user typed
 */
internal fun TextCollation.matches(text: String, query: String): Boolean {
    val needle = searchKey(query.trim())
    return needle.isEmpty() || needle in searchKey(text)
}
