package com.gravity.browser.omnibox

import android.text.Spannable
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import androidx.annotation.ColorInt
import androidx.annotation.IntDef
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import java.util.Locale

/**
 * Port of Chromium's `org.chromium.components.security_state.ConnectionSecurityLevel`.
 */
@IntDef(
    ConnectionSecurityLevel.NONE,
    ConnectionSecurityLevel.WARNING,
    ConnectionSecurityLevel.SECURE,
    ConnectionSecurityLevel.DANGEROUS
)
@Retention(AnnotationRetention.SOURCE)
annotation class ConnectionSecurityLevelDef

object ConnectionSecurityLevel {
    const val NONE = 0
    const val WARNING = 1
    const val SECURE = 2
    const val DANGEROUS = 5
}

/** A styled slice of a URL produced by [OmniboxUrlEmphasizer.buildEmphasizedSegments]. */
data class UrlEmphasisSegment(
    val start: Int,
    val end: Int,
    val colorArgb: Int,
    val strikeThrough: Boolean = false
)

/**
 * Native Kotlin port of Chromium's
 * `org.chromium.components.omnibox.OmniboxUrlEmphasizer`.
 *
 * Parses URL scheme and host components, applies host/scheme/path emphasis and anti-spoofing
 * styling (for `data:` and dangerous `http://` schemes), supports both Android [Spannable] views
 * and Jetpack Compose [AnnotatedString], and computes `getOriginEndIndex()` for TLD scrolling.
 */
object OmniboxUrlEmphasizer {

    private val INTERNAL_SCHEMES = setOf(
        "chrome",
        "chrome-native",
        "about",
        "file",
        "content",
        "gravity",
        "view-source"
    )

    private const val HTTP_SCHEME = "http"
    private const val HTTPS_SCHEME = "https"
    private const val DATA_SCHEME = "data"

    /** Describes the components of a URL that should be emphasized. */
    data class EmphasizeComponentsResponse(
        val schemeStart: Int,
        val schemeLength: Int,
        val hostStart: Int,
        val hostLength: Int
    ) {
        fun hasScheme(): Boolean = schemeLength > 0

        fun hasHost(): Boolean = hostLength > 0

        fun extractScheme(url: String): String {
            if (!hasScheme()) return ""
            val end = (schemeStart + schemeLength).coerceAtMost(url.length)
            if (schemeStart < 0 || schemeStart >= end) return ""
            return url.substring(schemeStart, end).lowercase(Locale.US)
        }
    }

    /** Denotes that a span is used for emphasizing the URL. */
    interface UrlEmphasisSpan

    /** Emphasizes a URL segment by changing its foreground text color. */
    class UrlEmphasisColorSpan(@ColorInt val emphasisColor: Int) :
        ForegroundColorSpan(emphasisColor), UrlEmphasisSpan {
        override fun equals(other: Any?): Boolean =
            other is UrlEmphasisColorSpan && other.emphasisColor == emphasisColor

        override fun hashCode(): Int = emphasisColor

        override fun toString(): String = "${javaClass.name}, color: $emphasisColor"
    }

    /** Emphasizes a dangerous URL scheme by applying strikethrough styling. */
    class UrlEmphasisSecurityErrorSpan : StrikethroughSpan(), UrlEmphasisSpan {
        override fun equals(other: Any?): Boolean = other is UrlEmphasisSecurityErrorSpan
        override fun hashCode(): Int = javaClass.hashCode()
    }

    /**
     * Parses [text] into scheme and host component ranges matching Chromium's native
     * `parseForEmphasizeComponents`.
     */
    fun parseForEmphasizeComponents(text: String): EmphasizeComponentsResponse {
        if (text.isEmpty()) {
            return EmphasizeComponentsResponse(0, 0, 0, 0)
        }

        val colonIndex = text.indexOf(':')
        val hasValidScheme = colonIndex > 0 && isValidSchemePrefix(text, colonIndex)

        if (!hasValidScheme) {
            // Bare host[/path] string (e.g. "google.com/search?q=hi")
            if (text.startsWith(" ") || text.contains(" ")) {
                return EmphasizeComponentsResponse(0, 0, 0, 0)
            }
            val hostEnd = findHostEnd(text, 0)
            return if (hostEnd > 0 && (text.substring(0, hostEnd).contains('.') || text.substring(0, hostEnd) == "localhost")) {
                EmphasizeComponentsResponse(0, 0, 0, hostEnd)
            } else {
                EmphasizeComponentsResponse(0, 0, 0, 0)
            }
        }

        val scheme = text.substring(0, colonIndex).lowercase(Locale.US)
        if (scheme == DATA_SCHEME) {
            return EmphasizeComponentsResponse(
                schemeStart = 0,
                schemeLength = colonIndex,
                hostStart = 0,
                hostLength = 0
            )
        }

        val afterColon = colonIndex + 1
        val hasDoubleSlash = afterColon + 1 < text.length && text[afterColon] == '/' && text[afterColon + 1] == '/'
        if (!hasDoubleSlash) {
            // Opaque schemes like about:blank, javascript:...
            return EmphasizeComponentsResponse(
                schemeStart = 0,
                schemeLength = colonIndex,
                hostStart = 0,
                hostLength = 0
            )
        }

        val authorityStart = afterColon + 2
        if (authorityStart >= text.length) {
            return EmphasizeComponentsResponse(0, colonIndex, 0, 0)
        }

        // For file:// URLs Chromium treats the path as non-host opaque origin
        if (scheme == "file" || scheme == "content") {
            return EmphasizeComponentsResponse(0, colonIndex, 0, 0)
        }

        val authorityEnd = findHostEnd(text, authorityStart)
        val hostStart = authorityStart
        val hostLength = (authorityEnd - authorityStart).coerceAtLeast(0)

        return EmphasizeComponentsResponse(
            schemeStart = 0,
            schemeLength = colonIndex,
            hostStart = hostStart,
            hostLength = hostLength
        )
    }

    /**
     * Pure Kotlin computation of all emphasis segments matching `OmniboxUrlEmphasizer.emphasizeUrl`.
     */
    fun buildEmphasizedSegments(
        urlString: String,
        @ConnectionSecurityLevelDef securityLevel: Int,
        emphasizeScheme: Boolean,
        @ColorInt nonEmphasizedColor: Int,
        @ColorInt emphasizedColor: Int,
        @ColorInt dangerColor: Int,
        @ColorInt secureColor: Int
    ): List<UrlEmphasisSegment> {
        if (urlString.isEmpty()) return emptyList()
        val response = parseForEmphasizeComponents(urlString)
        val scheme = response.extractScheme(urlString)
        val isInternalPage = scheme in INTERNAL_SCHEMES
        val segments = mutableListOf<UrlEmphasisSegment>()

        val startScheme = response.schemeStart
        val endScheme = response.schemeStart + response.schemeLength
        val startHost = response.hostStart
        val endHost = response.hostStart + response.hostLength

        if (response.hasScheme()) {
            var schemeColor = nonEmphasizedColor
            var strikeThrough = false
            if (!isInternalPage) {
                when (securityLevel) {
                    ConnectionSecurityLevel.NONE, ConnectionSecurityLevel.WARNING -> {
                        if (scheme == DATA_SCHEME) {
                            schemeColor = emphasizedColor
                        }
                    }
                    ConnectionSecurityLevel.DANGEROUS -> {
                        if (emphasizeScheme) schemeColor = dangerColor
                        strikeThrough = true
                    }
                    ConnectionSecurityLevel.SECURE -> {
                        if (emphasizeScheme) schemeColor = secureColor
                    }
                }
            }
            segments.add(UrlEmphasisSegment(startScheme, endScheme, schemeColor, strikeThrough))

            if (response.hasHost() && endScheme < startHost) {
                segments.add(UrlEmphasisSegment(endScheme, startHost, nonEmphasizedColor))
            }
        }

        if (response.hasHost()) {
            segments.add(UrlEmphasisSegment(startHost, endHost, emphasizedColor))
            if (endHost < urlString.length) {
                segments.add(UrlEmphasisSegment(endHost, urlString.length, nonEmphasizedColor))
            }
        } else if (scheme == DATA_SCHEME && endScheme < urlString.length) {
            segments.add(UrlEmphasisSegment(endScheme, urlString.length, nonEmphasizedColor))
        }

        return segments
    }

    /**
     * Applies emphasis spans directly to an Android [Spannable] buffer.
     */
    fun emphasizeUrl(
        url: Spannable,
        @ConnectionSecurityLevelDef securityLevel: Int,
        emphasizeScheme: Boolean,
        @ColorInt nonEmphasizedColor: Int,
        @ColorInt emphasizedColor: Int,
        @ColorInt dangerColor: Int,
        @ColorInt secureColor: Int
    ) {
        val segments = buildEmphasizedSegments(
            urlString = url.toString(),
            securityLevel = securityLevel,
            emphasizeScheme = emphasizeScheme,
            nonEmphasizedColor = nonEmphasizedColor,
            emphasizedColor = emphasizedColor,
            dangerColor = dangerColor,
            secureColor = secureColor
        )
        for (segment in segments) {
            if (segment.strikeThrough) {
                url.setSpan(
                    UrlEmphasisSecurityErrorSpan(),
                    segment.start,
                    segment.end,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            url.setSpan(
                UrlEmphasisColorSpan(segment.colorArgb),
                segment.start,
                segment.end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
    }

    /**
     * Builds a Jetpack Compose [AnnotatedString] with real Chromium URL emphasis styling.
     */
    fun buildEmphasizedAnnotatedString(
        urlString: String,
        @ConnectionSecurityLevelDef securityLevel: Int,
        emphasizeScheme: Boolean,
        nonEmphasizedColor: Color,
        emphasizedColor: Color,
        dangerColor: Color,
        secureColor: Color
    ): AnnotatedString {
        val segments = buildEmphasizedSegments(
            urlString = urlString,
            securityLevel = securityLevel,
            emphasizeScheme = emphasizeScheme,
            nonEmphasizedColor = colorToArgb(nonEmphasizedColor),
            emphasizedColor = colorToArgb(emphasizedColor),
            dangerColor = colorToArgb(dangerColor),
            secureColor = colorToArgb(secureColor)
        )
        return buildAnnotatedString {
            append(urlString)
            for (segment in segments) {
                if (segment.start in 0 until segment.end && segment.end <= urlString.length) {
                    addStyle(
                        style = SpanStyle(
                            color = Color(segment.colorArgb),
                            textDecoration = if (segment.strikeThrough) {
                                TextDecoration.LineThrough
                            } else {
                                TextDecoration.None
                            }
                        ),
                        start = segment.start,
                        end = segment.end
                    )
                }
            }
        }
    }

    fun deEmphasizeUrl(url: Spannable) {
        val spans = getEmphasisSpans(url)
        for (span in spans) {
            url.removeSpan(span)
        }
    }

    fun hasEmphasisSpans(url: Spannable): Boolean = getEmphasisSpans(url).isNotEmpty()

    fun getEmphasisSpans(url: Spannable): Array<UrlEmphasisSpan> =
        url.getSpans(0, url.length, UrlEmphasisSpan::class.java)

    /**
     * Port of `OmniboxUrlEmphasizer.getOriginEndIndex()`:
     * - `http://www.google.com/?q=foo` -> 21
     * - `https://www.google.com/?q=foo` -> 22
     * - `data:kf94hfJEj#N` -> 0
     * - `file://my/pc/somewhere/foo.html` -> 31
     * - `about:blank` -> 11
     * - `chrome://version` -> 16
     * - `invalidurl` -> 10
     */
    fun getOriginEndIndex(url: String): Int {
        val response = parseForEmphasizeComponents(url)
        if (!response.hasScheme()) return url.length
        return when (response.extractScheme(url)) {
            HTTP_SCHEME, HTTPS_SCHEME -> response.hostStart + response.hostLength
            DATA_SCHEME -> 0
            else -> url.length
        }
    }

    /** Infers Chromium [ConnectionSecurityLevel] for a live WebView URL. */
    @ConnectionSecurityLevelDef
    fun resolveSecurityLevelForUrl(url: String): Int {
        val response = parseForEmphasizeComponents(url)
        if (!response.hasScheme()) return ConnectionSecurityLevel.NONE
        return when (response.extractScheme(url)) {
            HTTPS_SCHEME -> ConnectionSecurityLevel.SECURE
            HTTP_SCHEME -> {
                val host = if (response.hasHost()) {
                    url.substring(response.hostStart, response.hostStart + response.hostLength)
                        .substringBefore(':')
                        .lowercase(Locale.US)
                } else ""
                if (host == "localhost" || host == "127.0.0.1") {
                    ConnectionSecurityLevel.NONE
                } else {
                    ConnectionSecurityLevel.DANGEROUS
                }
            }
            DATA_SCHEME -> ConnectionSecurityLevel.WARNING
            else -> ConnectionSecurityLevel.NONE
        }
    }

    private fun isValidSchemePrefix(text: String, colonIndex: Int): Boolean {
        val first = text[0]
        if (!first.isLetter()) return false
        for (i in 1 until colonIndex) {
            val c = text[i]
            if (!c.isLetterOrDigit() && c != '+' && c != '-' && c != '.') return false
        }
        return true
    }

    private fun findHostEnd(text: String, start: Int): Int {
        var i = start
        var inIpv6 = false
        while (i < text.length) {
            val c = text[i]
            if (c == '[') inIpv6 = true
            if (c == ']') inIpv6 = false
            if (!inIpv6 && (c == '/' || c == '?' || c == '#')) break
            i++
        }
        return i
    }

    private fun colorToArgb(color: Color): Int {
        val a = (color.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
