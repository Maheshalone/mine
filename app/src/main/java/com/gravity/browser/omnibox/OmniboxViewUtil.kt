package com.gravity.browser.omnibox

import android.text.Spanned

/**
 * Native Kotlin port of Chromium's `OmniboxViewUtil` helpers used by [AutocompleteEditText].
 */
object OmniboxViewUtil {

    /**
     * Sanitizes pasted clipboard text matching Chromium's `OmniboxViewUtil.sanitizeTextForPaste`.
     * - Replaces CR/LF/tabs with spaces (or strips them inside URL-like strings)
     * - Removes ASCII control characters (`0x00..0x1F`, `0x7F`)
     * - Strips dangerous leading `javascript:` obfuscation whitespace/newlines
     * - Trims leading and trailing whitespace
     */
    fun sanitizeTextForPaste(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        var lastWasSpace = false
        for (ch in raw) {
            when {
                ch == '\r' || ch == '\n' || ch == '\t' -> {
                    if (sb.isNotEmpty() && !lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }
                ch.code < 0x20 || ch.code == 0x7F -> {
                    // Drop control characters.
                }
                ch == ' ' -> {
                    if (sb.isNotEmpty() && !lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }
                else -> {
                    sb.append(ch)
                    lastWasSpace = false
                }
            }
        }
        val cleaned = sb.toString().trim()
        // If someone pastes a multi-line URL broken across lines, strip spaces if it starts with a scheme.
        return if (
            cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            if (cleaned.contains(" ") && !cleaned.contains("?q=")) {
                cleaned.substringBefore(' ').ifBlank { cleaned }
            } else {
                cleaned
            }
        } else {
            cleaned
        }
    }

    /**
     * Returns whether two [CharSequence] values carry equivalent spans of type [spanClass],
     * matching Chromium's `OmniboxViewUtil.haveEquivalentSpans`.
     */
    fun <T> haveEquivalentSpans(
        a: CharSequence,
        b: CharSequence,
        spanClass: Class<T>
    ): Boolean {
        val spannedA = a as? Spanned
        val spannedB = b as? Spanned
        if (spannedA == null && spannedB == null) return true
        if (spannedA == null || spannedB == null) return false

        val spansA = spannedA.getSpans(0, spannedA.length, spanClass)
        val spansB = spannedB.getSpans(0, spannedB.length, spanClass)
        if (spansA.size != spansB.size) return false

        for (i in spansA.indices) {
            val sA = spansA[i]
            val sB = spansB[i]
            if (spannedA.getSpanStart(sA) != spannedB.getSpanStart(sB) ||
                spannedA.getSpanEnd(sA) != spannedB.getSpanEnd(sB) ||
                spannedA.getSpanFlags(sA) != spannedB.getSpanFlags(sB)
            ) {
                return false
            }
        }
        return true
    }

    /**
     * Returns true when [raw] resembles a direct URL navigation rather than a search query.
     */
    fun looksLikeDirectUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return false
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true)
        ) {
            return true
        }
        val hostPart = trimmed.substringBefore('/').substringBefore('?').substringBefore('#')
        return hostPart.contains('.') &&
            !hostPart.startsWith('.') &&
            !hostPart.endsWith('.') &&
            hostPart.substringAfterLast('.').length >= 2
    }

    /**
     * Computes the inline autocomplete suffix for [userText] against [candidate], preserving
     * the user's exact prefix capitalization. Returns `null` if [candidate] is not a strict
     * prefix match longer than [userText].
     */
    fun computeInlineAutocomplete(userText: String, candidate: String): String? {
        if (userText.isEmpty() || candidate.length <= userText.length) return null
        return if (candidate.startsWith(userText, ignoreCase = true)) {
            candidate.substring(userText.length)
        } else {
            null
        }
    }

    /**
     * Resolves a Chromium-style site-search keyword trigger (e.g., `@youtube `, `@wikipedia `,
     * `@github `, `@reddit `). Returns `(chipLabel, searchTemplate)` or `null`.
     */
    data class SiteSearchMatch(
        val keyword: String,
        val displayLabel: String,
        val queryUrlTemplate: String
    )

    private val siteSearchEntries = listOf(
        SiteSearchMatch("@youtube", "YouTube", "https://m.youtube.com/results?search_query=%s"),
        SiteSearchMatch("@wikipedia", "Wikipedia", "https://en.m.wikipedia.org/wiki/Special:Search?search=%s"),
        SiteSearchMatch("@github", "GitHub", "https://github.com/search?q=%s"),
        SiteSearchMatch("@reddit", "Reddit", "https://www.reddit.com/search/?q=%s"),
        SiteSearchMatch("@google", "Google", "https://www.google.com/search?q=%s"),
        SiteSearchMatch("@amazon", "Amazon", "https://www.amazon.com/s?k=%s")
    )

    fun detectSiteSearchTrigger(text: String): SiteSearchMatch? {
        if (!text.startsWith("@") || !text.endsWith(" ")) return null
        val trigger = text.trimEnd().lowercase()
        return siteSearchEntries.firstOrNull { it.keyword == trigger }
    }

    fun findSiteSearchByLabel(label: String?): SiteSearchMatch? {
        if (label.isNullOrBlank()) return null
        return siteSearchEntries.firstOrNull {
            it.displayLabel.equals(label, ignoreCase = true) ||
                it.keyword.equals(label, ignoreCase = true)
        }
    }
}
