package com.gravity.browser.omnibox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OmniboxUrlEmphasizerTest {

    private val nonEmphasized = 0xFF5F6368.toInt()
    private val emphasized = 0xFF1F1F1F.toInt()
    private val danger = 0xFFD93025.toInt()
    private val secure = 0xFF188038.toInt()

    @Test
    fun parseForEmphasizeComponents_handlesStandardBareOpaqueAndDataUrls() {
        val https = OmniboxUrlEmphasizer.parseForEmphasizeComponents("https://www.google.com/search?q=test")
        assertTrue(https.hasScheme())
        assertTrue(https.hasHost())
        assertEquals("https", https.extractScheme("https://www.google.com/search?q=test"))
        assertEquals(8, https.hostStart)
        assertEquals("www.google.com".length, https.hostLength)

        val bare = OmniboxUrlEmphasizer.parseForEmphasizeComponents("google.com/maps")
        assertFalse(bare.hasScheme())
        assertTrue(bare.hasHost())
        assertEquals(0, bare.hostStart)
        assertEquals("google.com".length, bare.hostLength)

        val data = OmniboxUrlEmphasizer.parseForEmphasizeComponents("data:text/html,<h1>Hi</h1>")
        assertTrue(data.hasScheme())
        assertFalse(data.hasHost())
        assertEquals("data", data.extractScheme("data:text/html,<h1>Hi</h1>"))

        val about = OmniboxUrlEmphasizer.parseForEmphasizeComponents("about:blank")
        assertTrue(about.hasScheme())
        assertFalse(about.hasHost())
        assertEquals("about", about.extractScheme("about:blank"))

        val ipv6 = OmniboxUrlEmphasizer.parseForEmphasizeComponents("http://[::1]:8080/index")
        assertTrue(ipv6.hasHost())
        assertEquals("[::1]:8080".length, ipv6.hostLength)
    }

    @Test
    fun getOriginEndIndex_matchesChromiumJavadocExamples() {
        assertEquals(21, OmniboxUrlEmphasizer.getOriginEndIndex("http://www.google.com/?q=foo"))
        assertEquals(22, OmniboxUrlEmphasizer.getOriginEndIndex("https://www.google.com/?q=foo"))
        assertEquals(0, OmniboxUrlEmphasizer.getOriginEndIndex("data:kf94hfJEj#N"))
        assertEquals(31, OmniboxUrlEmphasizer.getOriginEndIndex("file://my/pc/somewhere/foo.html"))
        assertEquals(11, OmniboxUrlEmphasizer.getOriginEndIndex("about:blank"))
        assertEquals(16, OmniboxUrlEmphasizer.getOriginEndIndex("chrome://version"))
        assertEquals(10, OmniboxUrlEmphasizer.getOriginEndIndex("invalidurl"))
    }

    @Test
    fun buildEmphasizedSegments_appliesSecureDangerAndAntiSpoofingRules() {
        val secureUrl = "https://example.com/path"
        val secureSegs = OmniboxUrlEmphasizer.buildEmphasizedSegments(
            urlString = secureUrl,
            securityLevel = ConnectionSecurityLevel.SECURE,
            emphasizeScheme = true,
            nonEmphasizedColor = nonEmphasized,
            emphasizedColor = emphasized,
            dangerColor = danger,
            secureColor = secure
        )
        // scheme (https), separator (://), host (example.com), path (/path)
        assertEquals(4, secureSegs.size)
        assertEquals(UrlEmphasisSegment(0, 5, secure, false), secureSegs[0])
        assertEquals(UrlEmphasisSegment(5, 8, nonEmphasized, false), secureSegs[1])
        assertEquals(UrlEmphasisSegment(8, 19, emphasized, false), secureSegs[2])
        assertEquals(UrlEmphasisSegment(19, 24, nonEmphasized, false), secureSegs[3])

        val dangerUrl = "http://insecure.test/login"
        val dangerSegs = OmniboxUrlEmphasizer.buildEmphasizedSegments(
            urlString = dangerUrl,
            securityLevel = ConnectionSecurityLevel.DANGEROUS,
            emphasizeScheme = true,
            nonEmphasizedColor = nonEmphasized,
            emphasizedColor = emphasized,
            dangerColor = danger,
            secureColor = secure
        )
        assertEquals(UrlEmphasisSegment(0, 4, danger, true), dangerSegs[0])
        assertEquals(UrlEmphasisSegment(7, 20, emphasized, false), dangerSegs[2])

        // data: URI emphasizes "data" and dims the rest for anti-spoofing
        val dataUrl = "data:text/html,spoof"
        val dataSegs = OmniboxUrlEmphasizer.buildEmphasizedSegments(
            urlString = dataUrl,
            securityLevel = ConnectionSecurityLevel.WARNING,
            emphasizeScheme = true,
            nonEmphasizedColor = nonEmphasized,
            emphasizedColor = emphasized,
            dangerColor = danger,
            secureColor = secure
        )
        assertEquals(2, dataSegs.size)
        assertEquals(UrlEmphasisSegment(0, 4, emphasized, false), dataSegs[0])
        assertEquals(UrlEmphasisSegment(4, dataUrl.length, nonEmphasized, false), dataSegs[1])
    }

    @Test
    fun internalScheme_isNeverMarkedDangerousOrStruckThrough() {
        val internalUrl = "chrome://settings"
        val segs = OmniboxUrlEmphasizer.buildEmphasizedSegments(
            urlString = internalUrl,
            securityLevel = ConnectionSecurityLevel.DANGEROUS,
            emphasizeScheme = true,
            nonEmphasizedColor = nonEmphasized,
            emphasizedColor = emphasized,
            dangerColor = danger,
            secureColor = secure
        )
        assertEquals(nonEmphasized, segs[0].colorArgb)
        assertFalse(segs[0].strikeThrough)
    }

    @Test
    fun resolveSecurityLevelForUrl_classifiesRealSchemesCorrectly() {
        assertEquals(ConnectionSecurityLevel.SECURE, OmniboxUrlEmphasizer.resolveSecurityLevelForUrl("https://google.com"))
        assertEquals(ConnectionSecurityLevel.DANGEROUS, OmniboxUrlEmphasizer.resolveSecurityLevelForUrl("http://example.com"))
        assertEquals(ConnectionSecurityLevel.NONE, OmniboxUrlEmphasizer.resolveSecurityLevelForUrl("http://localhost:3000"))
        assertEquals(ConnectionSecurityLevel.NONE, OmniboxUrlEmphasizer.resolveSecurityLevelForUrl("http://127.0.0.1/app"))
        assertEquals(ConnectionSecurityLevel.WARNING, OmniboxUrlEmphasizer.resolveSecurityLevelForUrl("data:text/plain,hi"))
        assertEquals(ConnectionSecurityLevel.NONE, OmniboxUrlEmphasizer.resolveSecurityLevelForUrl("about:blank"))
    }
}
