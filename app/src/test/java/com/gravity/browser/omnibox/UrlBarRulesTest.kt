package com.gravity.browser.omnibox

import android.text.TextUtils
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlBarRulesTest {

    @Test
    fun getOriginEndIndexWithoutPort_stripsPortButNotSchemeOrEmptyHost() {
        val withPort = "https://example.com:8080/path"
        assertEquals(
            "https://example.com".length,
            UrlBarRules.getOriginEndIndexWithoutPort(withPort, "https://example.com:8080".length)
        )

        val withoutPort = "https://example.com/path"
        assertEquals(
            "https://example.com".length,
            UrlBarRules.getOriginEndIndexWithoutPort(withoutPort, "https://example.com".length)
        )

        val emptyHost = "http://:8080/path"
        assertEquals(
            "http://:8080".length,
            UrlBarRules.getOriginEndIndexWithoutPort(emptyHost, "http://:8080".length)
        )

        val schemeOnly = "chrome:123"
        assertEquals(
            "chrome".length,
            UrlBarRules.getOriginEndIndexWithoutPort(schemeOnly, schemeOnly.length)
        )

        assertEquals(0, UrlBarRules.getOriginEndIndexWithoutPort("", 5))
    }

    @Test
    fun computeSafeMeasurementLength_capsAt150AndAvoidsSplittingSurrogatePair() {
        val short = "https://example.com"
        assertEquals(short.length, UrlBarRules.computeSafeMeasurementLength(short))

        val longAscii = "a".repeat(220)
        assertEquals(UrlBarConstants.MAX_URL_LENGTH_FOR_MEASUREMENT, UrlBarRules.computeSafeMeasurementLength(longAscii))

        // Place a UTF-16 surrogate pair straddling index 149 / 150
        val emoji = "\uD83D\uDE80"
        val withSplitPair = "a".repeat(149) + emoji + "b".repeat(20)
        assertEquals(149, UrlBarRules.computeSafeMeasurementLength(withSplitPair))
    }

    @Test
    fun resolveTextDirectionMode_coversAllFourChromiumStates() {
        val empty = UrlBarRules.resolveTextDirectionMode(textLength = 0, isFocused = false, useNaturalTextDirection = false)
        assertEquals(View.TEXT_DIRECTION_INHERIT, empty.textDirection)
        assertEquals(View.TEXT_ALIGNMENT_VIEW_START, empty.textAlignment)

        val focused = UrlBarRules.resolveTextDirectionMode(textLength = 12, isFocused = true, useNaturalTextDirection = false)
        assertEquals(View.TEXT_DIRECTION_INHERIT, focused.textDirection)
        assertEquals(View.TEXT_ALIGNMENT_TEXT_START, focused.textAlignment)

        val naturalUnfocused = UrlBarRules.resolveTextDirectionMode(textLength = 12, isFocused = false, useNaturalTextDirection = true)
        assertEquals(View.TEXT_DIRECTION_INHERIT, naturalUnfocused.textDirection)
        assertEquals(View.TEXT_ALIGNMENT_TEXT_START, naturalUnfocused.textAlignment)

        val committedUrl = UrlBarRules.resolveTextDirectionMode(textLength = 12, isFocused = false, useNaturalTextDirection = false)
        assertEquals(View.TEXT_DIRECTION_LTR, committedUrl.textDirection)
        assertEquals(View.TEXT_ALIGNMENT_TEXT_START, committedUrl.textAlignment)
    }

    @Test
    fun sanitizeEllipsizeMode_allowsOnlyEndOrNull() {
        assertNull(UrlBarRules.sanitizeEllipsizeMode(null))
        assertEquals(TextUtils.TruncateAt.END, UrlBarRules.sanitizeEllipsizeMode(TextUtils.TruncateAt.END))
        assertEquals(TextUtils.TruncateAt.END, UrlBarRules.sanitizeEllipsizeMode(TextUtils.TruncateAt.START))
        assertEquals(TextUtils.TruncateAt.END, UrlBarRules.sanitizeEllipsizeMode(TextUtils.TruncateAt.MIDDLE))
        assertEquals(TextUtils.TruncateAt.END, UrlBarRules.sanitizeEllipsizeMode(TextUtils.TruncateAt.MARQUEE))
    }

    @Test
    fun computeDisplayableEllipsisRange_protectsOriginAndCapsLength() {
        val short = "https://example.com"
        assertNull(
            UrlBarRules.computeDisplayableEllipsisRange(
                text = short,
                originEndIndex = short.length,
                boundsSpanStart = -1,
                maxLength = 100,
                isFocused = false,
                boundsEllipsisEnabled = true
            )
        )

        val longUrl = "https://example.com/" + "x".repeat(200)
        // Unfocused with bounds ellipsis enabled -> trailing ellipsis after maxLength
        assertEquals(
            UrlBarEllipsisSpanRange(start = 100, end = longUrl.length),
            UrlBarRules.computeDisplayableEllipsisRange(
                text = longUrl,
                originEndIndex = "https://example.com".length,
                boundsSpanStart = -1,
                maxLength = 100,
                isFocused = false,
                boundsEllipsisEnabled = true
            )
        )

        // Focused -> middle ellipsis preserving prefix and suffix
        assertEquals(
            UrlBarEllipsisSpanRange(start = 50, end = longUrl.length - 50),
            UrlBarRules.computeDisplayableEllipsisRange(
                text = longUrl,
                originEndIndex = "https://example.com".length,
                boundsSpanStart = -1,
                maxLength = 100,
                isFocused = true,
                boundsEllipsisEnabled = true
            )
        )
    }

    @Test
    fun fadingEdgeAndClipboardSanitization_matchUrlBar() {
        assertEquals(0f, UrlBarRules.computeLeftFadingEdgeStrength(0), 0.0001f)
        assertEquals(1f, UrlBarRules.computeLeftFadingEdgeStrength(12), 0.0001f)
        assertEquals(0f, UrlBarRules.computeRightFadingEdgeStrength(), 0.0001f)

        assertNull(UrlBarRules.sanitizeClipboardText(null))
        assertNull(UrlBarRules.sanitizeClipboardText("   "))
        assertEquals("https://example.com", UrlBarRules.sanitizeClipboardText("  https://example.com\n"))
    }
}
