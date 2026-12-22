package com.gravity.browser.extensions

import android.app.DownloadManager
import android.content.Context
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GravityExtensionRuntimeAuditTest {

    private lateinit var context: Context
    private lateinit var stagingDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        stagingDir = File(context.cacheDir, "audit_staging_${System.nanoTime()}").apply { mkdirs() }
        // Clean registry between tests
        context.getSharedPreferences("gravity_extensions_registry", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "gravity_extensions").deleteRecursively()
    }

    /* ==================== 1. CRX2 & CRX3 Cryptographic Verification ==================== */

    @Test
    fun testCrx2ValidAndTamperedSignatures() {
        val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val zipBytes = buildZipBytes(
            mapOf(
                "manifest.json" to """{"manifest_version":2,"name":"CRX2 Test","version":"1.0.0"}"""
            )
        )
        val sig = Signature.getInstance("SHA1withRSA").apply {
            initSign(kp.private)
            update(zipBytes)
        }.sign()
        val pubDer = kp.public.encoded
        val crx2 = buildCrx2Bytes(pubDer, sig, zipBytes)

        val (result, root) = CrxPackageVerifier.unpackAndVerify(crx2.inputStream(), "valid.crx", stagingDir)
        assertEquals(ExtensionPackageFormat.CRX2, result.format)
        assertTrue(result.signatureVerified)
        assertEquals(CrxPackageVerifier.publicKeyToChromiumId(pubDer), result.extensionId)
        assertTrue(File(root, "manifest.json").isFile)

        // Flip 1 byte inside the ZIP payload -> must fail cryptographic verification
        val tampered = crx2.copyOf()
        tampered[tampered.size - 10] = (tampered[tampered.size - 10].toInt() xor 0xFF).toByte()
        try {
            CrxPackageVerifier.unpackAndVerify(tampered.inputStream(), "tampered.crx", stagingDir)
            fail("Expected SecurityException for tampered CRX2 archive")
        } catch (expected: SecurityException) {
            assertTrue(expected.message!!.contains("CRX2"))
        }
    }

    @Test
    fun testCrx3RsaEcdsaValidTamperedAndSpoofedId() {
        val zipBytes = buildZipBytes(
            mapOf(
                "manifest.json" to """{"manifest_version":3,"name":"CRX3 Test","version":"2.1.0"}"""
            )
        )

        // 1) Valid CRX3 RSA
        val rsaKp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val rsaCrxId = MessageDigest.getInstance("SHA-256").digest(rsaKp.public.encoded).copyOfRange(0, 16)
        val validRsaCrx3 = buildCrx3Bytes(rsaKp.public.encoded, rsaKp.private, isEcdsa = false, crxId16 = rsaCrxId, zipBytes = zipBytes)
        val (rsaRes, _) = CrxPackageVerifier.unpackAndVerify(validRsaCrx3.inputStream(), "rsa.crx", stagingDir)
        assertEquals(ExtensionPackageFormat.CRX3, rsaRes.format)
        assertTrue(rsaRes.signatureVerified)
        assertEquals(CrxPackageVerifier.bytesToChromiumId(rsaCrxId), rsaRes.extensionId)

        // 2) Valid CRX3 ECDSA (P-256)
        val ecKp = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val ecCrxId = MessageDigest.getInstance("SHA-256").digest(ecKp.public.encoded).copyOfRange(0, 16)
        val validEcCrx3 = buildCrx3Bytes(ecKp.public.encoded, ecKp.private, isEcdsa = true, crxId16 = ecCrxId, zipBytes = zipBytes)
        val (ecRes, _) = CrxPackageVerifier.unpackAndVerify(validEcCrx3.inputStream(), "ecdsa.crx", stagingDir)
        assertEquals(ExtensionPackageFormat.CRX3, ecRes.format)
        assertTrue(ecRes.signatureVerified)
        assertEquals(CrxPackageVerifier.bytesToChromiumId(ecCrxId), ecRes.extensionId)

        // 3) CRX3 Extension-ID Spoofing Attack: signed validly by rsaKp, but claims ecCrxId!
        val spoofedCrx3 = buildCrx3Bytes(rsaKp.public.encoded, rsaKp.private, isEcdsa = false, crxId16 = ecCrxId, zipBytes = zipBytes)
        try {
            CrxPackageVerifier.unpackAndVerify(spoofedCrx3.inputStream(), "spoofed.crx", stagingDir)
            fail("Expected SecurityException for CRX3 crx_id spoofing attack")
        } catch (expected: SecurityException) {
            assertTrue(expected.message!!.contains("CRX3"))
        }

        // 4) Tampered CRX3 ZIP payload
        val tamperedCrx3 = validRsaCrx3.copyOf()
        tamperedCrx3[tamperedCrx3.size - 8] = (tamperedCrx3[tamperedCrx3.size - 8].toInt() xor 0x55).toByte()
        try {
            CrxPackageVerifier.unpackAndVerify(tamperedCrx3.inputStream(), "tampered.crx", stagingDir)
            fail("Expected SecurityException for tampered CRX3 archive")
        } catch (expected: SecurityException) {
            assertTrue(expected.message!!.contains("CRX3"))
        }
    }

    @Test
    fun testZipSlipTraversalBlocked() {
        val maliciousZip = buildZipBytes(
            mapOf(
                "../../escaped.txt" to "pwned",
                "manifest.json" to """{"manifest_version":3,"name":"Safe Zip","version":"1.0"}"""
            )
        )
        val (res, root) = CrxPackageVerifier.unpackAndVerify(maliciousZip.inputStream(), "safe.zip", stagingDir)
        assertEquals(ExtensionPackageFormat.ZIP, res.format)
        assertFalse(res.signatureVerified)
        assertFalse(File(stagingDir.parentFile, "escaped.txt").exists())
        assertFalse(File(root.parentFile, "escaped.txt").exists())
        assertTrue(File(root, "manifest.json").isFile)
    }

    /* ==================== 2. Manifest V2 & V3 Parsing ==================== */

    @Test
    fun testManifestV2AndV3ParsingAndUnsupportedDetection() {
        // MV2 with _locales, browser_action, background.scripts, combined permissions
        val mv2Dir = File(stagingDir, "mv2_ext").apply { mkdirs() }
        File(mv2Dir, "_locales/en").mkdirs()
        File(mv2Dir, "_locales/en/messages.json").writeText(
            """{"extName":{"message":"MV2 Localized Ext"},"extDesc":{"message":"Localized Desc"}}"""
        )
        File(mv2Dir, "manifest.json").writeText(
            """
            {
              "manifest_version": 2,
              "name": "__MSG_extName__",
              "version": "1.4.2",
              "description": "__MSG_extDesc__",
              "default_locale": "en",
              "permissions": ["storage", "tabs", "cookies", "webRequestBlocking", "<all_urls>"],
              "browser_action": {"default_popup": "popup.html", "default_title": "__MSG_extName__"},
              "background": {"scripts": ["bg.js"]},
              "content_scripts": [{"matches": ["*://*.example.com/*"], "exclude_matches": ["*://admin.example.com/*"], "js": ["content.js"], "css": ["style.css"], "run_at": "document_start"}]
            }
            """.trimIndent()
        )
        val mv2 = ExtensionManifestParser.parseManifest(
            mv2Dir,
            CrxUnpackResult("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", ExtensionPackageFormat.ZIP, false, "", 2)
        )
        assertEquals(2, mv2.manifestVersion)
        assertEquals("MV2 Localized Ext", mv2.name)
        assertEquals("Localized Desc", mv2.description)
        assertTrue(mv2.permissions.containsAll(listOf("storage", "tabs", "cookies", "webRequestBlocking")))
        assertEquals(listOf("<all_urls>"), mv2.hostPermissions)
        assertEquals("popup.html", mv2.action.defaultPopup)
        assertEquals(listOf("bg.js"), mv2.backgroundScripts)
        assertTrue(mv2.unsupportedFeatures.any { it.contains("background.scripts") })
        assertTrue(mv2.unsupportedFeatures.any { it == "api:cookies" })
        assertTrue(mv2.unsupportedFeatures.any { it == "api:webRequestBlocking" })
        assertEquals(1, mv2.contentScripts.size)
        assertEquals(ContentScriptRunAt.DOCUMENT_START, mv2.contentScripts[0].runAt)

        // MV3 with service_worker, host_permissions, action, DNR rule_resources
        val mv3Dir = File(stagingDir, "mv3_ext").apply { mkdirs() }
        File(mv3Dir, "rules.json").writeText(
            """[{"id":1,"priority":1,"action":{"type":"block"},"condition":{"urlFilter":"||ads.example.com^","domainType":"thirdParty","excludedResourceTypes":["main_frame"]}}]"""
        )
        File(mv3Dir, "manifest.json").writeText(
            """
            {
              "manifest_version": 3,
              "name": "MV3 Blocker",
              "version": "3.0.1",
              "permissions": ["declarativeNetRequest", "storage", "alarms"],
              "host_permissions": ["<all_urls>"],
              "action": {"default_popup": "ui/popup.html"},
              "background": {"service_worker": "sw.js"},
              "declarative_net_request": {"rule_resources": [{"id": "main", "enabled": true, "path": "rules.json"}]}
            }
            """.trimIndent()
        )
        val mv3 = ExtensionManifestParser.parseManifest(
            mv3Dir,
            CrxUnpackResult("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", ExtensionPackageFormat.CRX3, true, "", 2)
        )
        assertEquals(3, mv3.manifestVersion)
        assertEquals("sw.js", mv3.backgroundServiceWorker)
        assertTrue(mv3.unsupportedFeatures.any { it.contains("background.service_worker") })
        assertTrue(mv3.unsupportedFeatures.any { it == "api:alarms" })
        val dnrRules = ExtensionManifestParser.loadDnrRules(mv3)
        assertEquals(1, dnrRules.size)
        assertEquals("thirdParty", dnrRules[0].domainType)
        assertEquals(setOf("main_frame"), dnrRules[0].excludedResourceTypes)
    }

    /* ==================== 3. Lifecycle: Install, Enable, Disable, Persist, Uninstall ==================== */

    @Test
    fun testExtensionInstallActivateDeactivatePersistAndRemove() = runBlocking {
        val runtime = GravityExtensionRuntime(context)
        val pkgFile = File(stagingDir, "lifecycle_ext.zip")
        pkgFile.writeBytes(
            buildZipBytes(
                mapOf(
                    "manifest.json" to """
                        {
                          "manifest_version": 3,
                          "name": "Lifecycle Test Ext",
                          "version": "1.2.3",
                          "permissions": ["declarativeNetRequest", "storage"],
                          "content_scripts": [{"matches": ["https://example.org/*"], "js": ["cs.js"], "css": ["cs.css"], "run_at": "document_end"}],
                          "declarative_net_request": {"rule_resources": [{"id": "r1", "enabled": true, "path": "rules.json"}]}
                        }
                    """.trimIndent(),
                    "cs.js" to "document.title = 'injected';",
                    "cs.css" to "body { color: black; }",
                    "rules.json" to """[{"id":1,"priority":1,"action":{"type":"block"},"condition":{"urlFilter":"||tracker.bad.test^"}}]"""
                )
            )
        )

        // Install
        val outcome = runtime.installFromFile(pkgFile)
        assertNull(outcome.errorMessage)
        val installed = outcome.extension!!
        assertEquals(1, runtime.extensions.size)
        assertEquals(1, installed.loadedDnrRuleCount)

        // Active: blocks tracker & injects CSS+JS
        assertNotNull(runtime.interceptRequest("https://tracker.bad.test/a.js", "https://example.org/", false, null))
        assertEquals(2, runtime.collectContentScriptPayloads("https://example.org/page", isDocumentStart = false).size)

        // Deactivate: stops blocking & stops injecting
        runtime.setExtensionEnabled(installed.id, false)
        assertNull(runtime.interceptRequest("https://tracker.bad.test/a.js", "https://example.org/", false, null))
        assertEquals(0, runtime.collectContentScriptPayloads("https://example.org/page", isDocumentStart = false).size)

        // Persist across cold runtime restart
        val restarted = GravityExtensionRuntime(context)
        assertEquals(1, restarted.extensions.size)
        assertFalse(restarted.extensions[0].enabled)

        // Re-activate
        restarted.setExtensionEnabled(installed.id, true)
        assertNotNull(restarted.interceptRequest("https://tracker.bad.test/a.js", "https://example.org/", false, null))

        // Uninstall: removes directory, prefs, rules, registry
        val installDir = File(installed.installDirPath)
        assertTrue(installDir.isDirectory)
        restarted.uninstallExtension(installed.id)
        assertEquals(0, restarted.extensions.size)
        assertFalse(installDir.exists())
        assertNull(restarted.interceptRequest("https://tracker.bad.test/a.js", "https://example.org/", false, null))
    }

    /* ==================== 4. Content Script Isolation & Untrusted Webpage Security ==================== */

    @Test
    fun testContentScriptIsolationAndUntrustedWebpageProtection() = runBlocking {
        val runtime = GravityExtensionRuntime(context)
        val pkgFile = File(stagingDir, "sec_ext.zip")
        pkgFile.writeBytes(
            buildZipBytes(
                mapOf(
                    "manifest.json" to """
                        {
                          "manifest_version": 3,
                          "name": "Security Audit Ext",
                          "version": "1.0.0",
                          "permissions": ["storage", "tabs", "scripting", "downloads", "declarativeNetRequest", "proxy"],
                          "action": {"default_popup": "popup.html"},
                          "content_scripts": [{"matches": ["https://untrusted.site/*"], "exclude_matches": ["https://untrusted.site/private/*"], "js": ["cs.js"], "run_at": "document_start"}]
                        }
                    """.trimIndent(),
                    "cs.js" to "const x = chrome.runtime.id;",
                    "popup.html" to "<html><head></head><body>Popup</body></html>"
                )
            )
        )
        val ext = runtime.installFromFile(pkgFile).extension!!

        // 1) Content script payload matches allowed URL & excludes excluded URL
        val payloads = runtime.collectContentScriptPayloads("https://untrusted.site/home", isDocumentStart = true)
        assertEquals(1, payloads.size)
        assertEquals(0, runtime.collectContentScriptPayloads("https://untrusted.site/private/doc", isDocumentStart = true).size)

        // 2) Content script MUST NOT expose privileged APIs or pollute window.chrome/window.__gravity*
        val js = payloads[0]
        assertTrue(js.contains("'use strict'"))
        assertFalse("Content script must not assign window.chrome", js.contains("window.chrome"))
        assertFalse("Content script must not assign window.browser", js.contains("window.browser"))
        assertFalse("Content script must not reference native bridge", js.contains("__gravityExt"))
        assertFalse("Content script must not expose tabs API", js.contains("tabsCreate"))
        assertFalse("Content script must not expose downloads API", js.contains("downloadsStart"))
        assertFalse("Content script must not expose scripting API", js.contains("scriptingExecute"))

        // 3) Popup bridge rejects wrong/missing tokens on EVERY privileged API
        val (bridge, validToken) = runtime.createPopupBridge(ext.id)
        val badToken = "forged_token_from_untrusted_webpage"
        assertEquals("{}", bridge.getManifestJson(badToken))
        assertFalse(bridge.storageSet(badToken, "local", """{"k":"v"}"""))
        assertEquals("{}", bridge.storageGet(badToken, "local", "null"))
        assertEquals("[]", bridge.tabsQuery(badToken))
        assertEquals(-1, bridge.tabsCreate(badToken, "https://evil.test", true))
        assertFalse(bridge.tabsUpdate(badToken, 1, "https://evil.test"))
        assertFalse(bridge.tabsRemove(badToken, 1))
        assertFalse(bridge.scriptingExecute(badToken, "alert(1)"))
        assertEquals(-1L, bridge.downloadsStart(badToken, "https://evil.test/a.bin", "a.bin"))
        assertFalse(bridge.dnrUpdateDynamicRules(badToken, "[]", "[]"))
        assertFalse(bridge.actionSetBadgeText(badToken, "99"))

        // 4) Even with a valid token, dangerous URL schemes are rejected
        assertEquals(-1, bridge.tabsCreate(validToken, "javascript:alert(1)", true))
        assertEquals(-1, bridge.tabsCreate(validToken, "file:///etc/hosts", true))
        assertEquals(-1L, bridge.downloadsStart(validToken, "file:///data/data/secret", "x"))

        // 5) Disabled extension cannot invoke bridge even with valid token
        runtime.setExtensionEnabled(ext.id, false)
        assertFalse(bridge.storageSet(validToken, "local", """{"k":"v"}"""))
        assertEquals("[]", bridge.tabsQuery(validToken))

        // 6) Path traversal blocked in serveExtensionResource
        assertNull(runtime.serveExtensionResource(ext.id, "../../shared_prefs/secret.xml", validToken))
    }

    /* ==================== 5. All chrome.* APIs Verification ==================== */

    @Test
    fun testAllChromeApisAndPermissionEnforcement() = runBlocking {
        val runtime = GravityExtensionRuntime(context)
        val createdTabs = mutableListOf<Pair<String, Boolean>>()
        val updatedTabs = mutableListOf<Pair<Int, String>>()
        val closedTabs = mutableListOf<Int>()
        var reloadCount = 0

        runtime.browserDelegate = object : ExtensionBrowserDelegate {
            override fun getTabsJson(): String = """[{"id":1,"active":true,"url":"https://example.com/","title":"Example"}]"""
            override fun createTab(url: String, active: Boolean): Int {
                createdTabs.add(url to active)
                return createdTabs.size + 1
            }
            override fun updateTabUrl(tabId: Int, url: String) { updatedTabs.add(tabId to url) }
            override fun closeTab(tabId: Int) { closedTabs.add(tabId) }
            override fun reloadActiveTab() { reloadCount++ }
            override fun getActiveWebView(): WebView? = null
        }

        val pkgFile = File(stagingDir, "full_api_ext.zip")
        pkgFile.writeBytes(
            buildZipBytes(
                mapOf(
                    "manifest.json" to """
                        {
                          "manifest_version": 3,
                          "name": "Full API Ext",
                          "version": "1.0.0",
                          "permissions": ["storage", "tabs", "scripting", "downloads", "declarativeNetRequest", "proxy"],
                          "host_permissions": ["https://example.com/*"],
                          "action": {"default_popup": "popup.html"}
                        }
                    """.trimIndent(),
                    "popup.html" to "<html><head></head><body>API Popup</body></html>"
                )
            )
        )
        val ext = runtime.installFromFile(pkgFile).extension!!
        val (bridge, token) = runtime.createPopupBridge(ext.id)

        // chrome.runtime
        val manifestObj = JSONObject(bridge.getManifestJson(token))
        assertEquals("Full API Ext", manifestObj.getString("name"))

        // chrome.storage (local & sync: set, get, defaults, remove, clear)
        assertTrue(bridge.storageSet(token, "local", """{"theme":"dark","count":42}"""))
        assertTrue(bridge.storageSet(token, "sync", """{"synced":true}"""))
        val gotLocal = JSONObject(bridge.storageGet(token, "local", """{"theme":"light","missing":"fallback"}"""))
        assertEquals("dark", gotLocal.getString("theme"))
        assertEquals("fallback", gotLocal.getString("missing"))
        assertTrue(bridge.storageRemove(token, "local", """["count"]"""))
        val afterRemove = JSONObject(bridge.storageGet(token, "local", "null"))
        assertFalse(afterRemove.has("count"))
        assertTrue(afterRemove.has("theme"))
        assertTrue(bridge.storageClear(token, "local"))
        assertEquals("{}", bridge.storageGet(token, "local", "null"))

        // chrome.tabs
        val tabsArr = JSONArray(bridge.tabsQuery(token))
        assertEquals(1, tabsArr.length())
        assertEquals(2, bridge.tabsCreate(token, "https://kotlinlang.org", true))
        assertEquals("https://kotlinlang.org", createdTabs[0].first)
        assertTrue(bridge.tabsUpdate(token, 1, "https://android.com"))
        assertEquals(1 to "https://android.com", updatedTabs[0])
        assertTrue(bridge.tabsReload(token))
        assertEquals(1, reloadCount)
        assertTrue(bridge.tabsRemove(token, 2))
        assertEquals(listOf(2), closedTabs)

        // chrome.scripting
        assertTrue(bridge.scriptingExecute(token, "console.log('ok')"))
        assertTrue(bridge.scriptingInsertCss(token, "body{background:#111}"))

        // chrome.downloads (verifies real DownloadManager enqueue via Robolectric)
        val dlId = bridge.downloadsStart(token, "https://example.com/file.pdf", "../../evil/report.pdf")
        assertTrue("Expected valid DownloadManager ID, got $dlId", dlId >= 0L)
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val shadowDm = Shadows.shadowOf(dm)
        assertEquals(1, shadowDm.requestCount)

        // chrome.action
        assertTrue(bridge.actionSetBadgeText(token, "12345"))
        assertEquals("1234", runtime.extensions.first { it.id == ext.id }.badgeText)
        assertTrue(bridge.actionSetBadgeColor(token, "#E53935"))
        assertEquals("#E53935", runtime.extensions.first { it.id == ext.id }.badgeColorHex)
        assertFalse(bridge.actionSetBadgeColor(token, "javascript:bad"))

        // chrome.declarativeNetRequest dynamic rules
        val addJson = """[{"id":500,"priority":10,"action":{"type":"block"},"condition":{"urlFilter":"||dynamic-ad.test^"}}]"""
        assertTrue(bridge.dnrUpdateDynamicRules(token, addJson, "[]"))
        assertNotNull(runtime.interceptRequest("https://dynamic-ad.test/banner.js", "https://news.site/", false, null))
        assertTrue(bridge.dnrUpdateDynamicRules(token, "[]", "[500]"))
        assertNull(runtime.interceptRequest("https://dynamic-ad.test/banner.js", "https://news.site/", false, null))

        // chrome.permissions
        val permsObj = JSONObject(bridge.permissionsGetAll(token))
        assertTrue(permsObj.getJSONArray("permissions").length() >= 6)
        assertEquals(1, permsObj.getJSONArray("origins").length())

        // Revoke `tabs` permission -> tabs calls must immediately be denied
        runtime.togglePermission(ext.id, "tabs", false)
        assertEquals("[]", bridge.tabsQuery(token))
        assertEquals(-1, bridge.tabsCreate(token, "https://example.com", true))

        // chrome.proxy (honest non-simulated response on WebView)
        val proxyObj = JSONObject(bridge.proxyGetSettings(token))
        assertEquals("not_controllable", proxyObj.getString("levelOfControl"))
        assertFalse(bridge.proxySetSettings(token, """{"value":{"mode":"fixed_servers"}}"""))

        // Popup HTML injection strips global bridge reference
        val resp = runtime.serveExtensionResource(ext.id, "popup.html", token)
        assertNotNull(resp)
        val servedHtml = resp!!.data.bufferedReader().readText()
        assertTrue(servedHtml.contains("delete window.__gravityExtPopupBridge"))
    }

    /* ==================== 6. DNR Filtering Accuracy & 25,000-Rule Performance Benchmark ==================== */

    @Test
    fun testDnrFilteringAccuracyAnd25kRulesBenchmark() = runBlocking {
        val runtime = GravityExtensionRuntime(context)
        val rulesArray = JSONArray()
        // Rule 1: block third-party analytics script
        rulesArray.put(
            JSONObject(
                """{"id":1,"priority":1,"action":{"type":"block"},"condition":{"urlFilter":"||doubleclick.net^","domainType":"thirdParty","resourceTypes":["script","image"]}}"""
            )
        )
        // Rule 2: higher-priority allow exception on trusted.example.com
        rulesArray.put(
            JSONObject(
                """{"id":2,"priority":2,"action":{"type":"allow"},"condition":{"urlFilter":"||doubleclick.net^","initiatorDomains":["trusted.example.com"]}}"""
            )
        )
        // Rule 3: block first-party only tracking endpoint
        rulesArray.put(
            JSONObject(
                """{"id":3,"priority":1,"action":{"type":"block"},"condition":{"urlFilter":"/telemetry/collect","domainType":"firstParty"}}"""
            )
        )
        // Add 25,000 realistic ad-network domain rules for benchmark
        for (i in 10 until 25_010) {
            rulesArray.put(
                JSONObject(
                    """{"id":$i,"priority":1,"action":{"type":"block"},"condition":{"urlFilter":"||adnet$i.tracking.test^","domainType":"thirdParty"}}"""
                )
            )
        }

        val pkgFile = File(stagingDir, "bench_dnr.zip")
        pkgFile.writeBytes(
            buildZipBytes(
                mapOf(
                    "manifest.json" to """
                        {
                          "manifest_version": 3,
                          "name": "DNR Benchmark Blocker",
                          "version": "1.0.0",
                          "permissions": ["declarativeNetRequest"],
                          "declarative_net_request": {"rule_resources": [{"id": "easy", "enabled": true, "path": "rules.json"}]}
                        }
                    """.trimIndent(),
                    "rules.json" to rulesArray.toString()
                )
            )
        )

        val memBefore = usedHeapBytes()
        val tInstallStart = System.nanoTime()
        val outcome = runtime.installFromFile(pkgFile)
        val installMs = (System.nanoTime() - tInstallStart) / 1_000_000.0
        assertNull(outcome.errorMessage)
        assertEquals(25_003, outcome.extension!!.loadedDnrRuleCount)

        // Functional checks
        // Third-party script on doubleclick.net -> BLOCKED
        assertNotNull(runtime.interceptRequest("https://pubads.g.doubleclick.net/gampad/ads.js", "https://news.site/article", false, null))
        // First-party request on doubleclick.net -> ALLOWED (domainType = thirdParty)
        assertNull(runtime.interceptRequest("https://pubads.g.doubleclick.net/gampad/ads.js", "https://doubleclick.net/home", false, null))
        // Initiator exception on trusted.example.com -> ALLOWED (priority 2 > priority 1)
        assertNull(runtime.interceptRequest("https://pubads.g.doubleclick.net/gampad/ads.js", "https://trusted.example.com/page", false, null))
        // Main frame never blocked by subresource filter
        assertNull(runtime.interceptRequest("https://pubads.g.doubleclick.net/gampad/ads.js", "https://news.site/", true, null))
        // First-party telemetry -> BLOCKED
        assertNotNull(runtime.interceptRequest("https://shop.example.org/telemetry/collect?id=1", "https://shop.example.org/", false, null))
        // Clean request -> ALLOWED
        assertNull(runtime.interceptRequest("https://cdn.wikipedia.org/static/app.js", "https://en.wikipedia.org/", false, null))

        // Cold startup reload benchmark (loading 25,003 persisted rules)
        val tStartup = System.nanoTime()
        val coldRuntime = GravityExtensionRuntime(context)
        val coldStartupMs = (System.nanoTime() - tStartup) / 1_000_000.0
        val memAfter = usedHeapBytes()
        assertEquals(25_003, coldRuntime.totalLoadedDnrRules)

        // 1,000 request interception latency benchmark
        val latenciesUs = LongArray(1000)
        var blockedCount = 0
        for (i in 0 until 1000) {
            val url = if (i % 4 == 0) {
                "https://cdn.adnet${10 + (i * 17) % 25000}.tracking.test/pixel.js"
            } else {
                "https://assets.clean-site-$i.org/static/bundle.js"
            }
            val t0 = System.nanoTime()
            val res = coldRuntime.interceptRequest(url, "https://publisher.example.com/post", false, null)
            latenciesUs[i] = (System.nanoTime() - t0) / 1_000L
            if (res != null) blockedCount++
        }
        latenciesUs.sort()
        val avgUs = latenciesUs.average()
        val p95Us = latenciesUs[950]
        assertEquals(250, blockedCount)

        // Check actual compiled debug APK size on disk
        val apkFile = listOf(
            File("build/outputs/apk/debug/app-debug.apk"),
            File("app/build/outputs/apk/debug/app-debug.apk")
        ).firstOrNull { it.isFile }
        val apkBytes = apkFile?.length() ?: -1L

        println(
            "AUDIT_BENCHMARK: rules=25003 installMs=${"%.1f".format(installMs)} " +
                "coldStartupMs=${"%.1f".format(coldStartupMs)} " +
                "avgLookupUs=${"%.1f".format(avgUs)} p95LookupUs=$p95Us " +
                "heapDeltaMB=${"%.2f".format((memAfter - memBefore) / (1024.0 * 1024.0))} " +
                "apkBytes=$apkBytes"
        )
    }

    /* ==================== 7. Real Open-Source Extensions Audit (uBlock Origin Lite & Dark Reader) ==================== */

    @Test
    fun testRealOpenSourceExtensionsIfNetworkAvailable() = runBlocking {
        // Attempt to fetch official release ZIPs from GitHub Releases (no simulation if offline)
        val ubolZip = downloadLatestGithubReleaseAsset(
            apiUrl = "https://api.github.com/repos/uBlockOrigin/uBOL-home/releases/latest",
            assetPredicate = { name -> name.endsWith(".chromium.mv3.zip") || (name.contains("chromium") && name.endsWith(".zip")) },
            destFile = File(stagingDir, "ubol_real.zip")
        )
        val darkReaderZip = downloadLatestGithubReleaseAsset(
            apiUrl = "https://api.github.com/repos/darkreader/darkreader/releases/latest",
            assetPredicate = { name -> name == "darkreader-chrome.zip" || name == "darkreader-chrome-mv3.zip" || (name.contains("chrome") && name.endsWith(".zip")) },
            destFile = File(stagingDir, "darkreader_real.zip")
        )

        if (ubolZip == null && darkReaderZip == null) {
            println("AUDIT_REAL_EXT: OFFLINE_NO_GITHUB_ACCESS")
            return@runBlocking
        }

        val runtime = GravityExtensionRuntime(context)

        if (ubolZip != null) {
            val t0 = System.nanoTime()
            val out = runtime.installFromFile(ubolZip)
            val ms = (System.nanoTime() - t0) / 1_000_000.0
            assertNull("uBOL install failed: ${out.errorMessage}", out.errorMessage)
            val ext = out.extension!!
            val blocksDoubleclick = runtime.interceptRequest(
                "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
                "https://www.bbc.com/news",
                false,
                null
            ) != null
            val blocksAnalytics = runtime.interceptRequest(
                "https://www.google-analytics.com/analytics.js",
                "https://www.bbc.com/news",
                false,
                null
            ) != null
            val allowsWikipedia = runtime.interceptRequest(
                "https://en.wikipedia.org/static/images/icons/wikipedia.png",
                "https://en.wikipedia.org/wiki/Android",
                false,
                "image/png"
            ) == null
            println(
                "AUDIT_REAL_UBOL: name=${ext.name} ver=${ext.version} mv=${ext.manifestVersion} " +
                    "installMs=${"%.1f".format(ms)} dnrRuleResources=${ext.dnrRuleResources.size} " +
                    "loadedRules=${ext.loadedDnrRuleCount} blocksAdSense=$blocksDoubleclick " +
                    "blocksGA=$blocksAnalytics allowsWiki=$allowsWikipedia " +
                    "popup=${ext.action.defaultPopup} sw=${ext.backgroundServiceWorker} " +
                    "unsupported=${ext.unsupportedFeatures}"
            )
            assertTrue("uBOL should load real DNR rules", ext.loadedDnrRuleCount > 1000)
            assertTrue("uBOL should block AdSense", blocksDoubleclick)
            assertTrue("uBOL should allow Wikipedia image", allowsWikipedia)
        }

        if (darkReaderZip != null) {
            val t0 = System.nanoTime()
            val out = runtime.installFromFile(darkReaderZip)
            val ms = (System.nanoTime() - t0) / 1_000_000.0
            assertNull("Dark Reader install failed: ${out.errorMessage}", out.errorMessage)
            val ext = out.extension!!
            val injectedStart = runtime.collectContentScriptPayloads("https://example.com/", isDocumentStart = true).size
            val injectedEnd = runtime.collectContentScriptPayloads("https://example.com/", isDocumentStart = false).size
            println(
                "AUDIT_REAL_DARKREADER: name=${ext.name} ver=${ext.version} mv=${ext.manifestVersion} " +
                    "installMs=${"%.1f".format(ms)} contentScripts=${ext.contentScripts.size} " +
                    "injectedStart=$injectedStart injectedEnd=$injectedEnd " +
                    "popup=${ext.action.defaultPopup} sw=${ext.backgroundServiceWorker} " +
                    "bgScripts=${ext.backgroundScripts} bgPage=${ext.backgroundPage} " +
                    "unsupported=${ext.unsupportedFeatures}"
            )
        }
    }

    /* ==================== Helpers ==================== */

    private fun usedHeapBytes(): Long {
        System.gc()
        val rt = Runtime.getRuntime()
        return rt.totalMemory() - rt.freeMemory()
    }

    private fun downloadLatestGithubReleaseAsset(
        apiUrl: String,
        assetPredicate: (String) -> Boolean,
        destFile: File
    ): File? = runCatching {
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_500
            readTimeout = 4_000
            setRequestProperty("User-Agent", "GravityBrowser-Audit")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        if (conn.responseCode != 200) return null
        val json = JSONObject(conn.inputStream.bufferedReader().readText())
        val assets = json.optJSONArray("assets") ?: return null
        var downloadUrl: String? = null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            val name = a.optString("name")
            if (assetPredicate(name)) {
                downloadUrl = a.optString("browser_download_url")
                break
            }
        }
        if (downloadUrl.isNullOrBlank()) return null
        val dlConn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_500
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "GravityBrowser-Audit")
        }
        if (dlConn.responseCode != 200) return null
        dlConn.inputStream.use { inp -> destFile.outputStream().use { out -> inp.copyTo(out) } }
        destFile.takeIf { it.isFile && it.length() > 1024 }
    }.getOrNull()

    private fun buildZipBytes(entries: Map<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            for ((path, content) in entries) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    private fun buildCrx2Bytes(pubKeyDer: ByteArray, sig: ByteArray, zip: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        val header = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x34327243) // Cr24
            .putInt(2)
            .putInt(pubKeyDer.size)
            .putInt(sig.size)
            .array()
        out.write(header)
        out.write(pubKeyDer)
        out.write(sig)
        out.write(zip)
        return out.toByteArray()
    }

    private fun buildCrx3Bytes(
        pubKeyDer: ByteArray,
        privateKey: java.security.PrivateKey,
        isEcdsa: Boolean,
        crxId16: ByteArray,
        zipBytes: ByteArray
    ): ByteArray {
        val signedHeaderData = encodeProtoBytesField(1, crxId16)
        val prefix = "CRX3 SignedData\u0000".toByteArray(Charsets.US_ASCII)
        val lenLe = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(signedHeaderData.size).array()
        val sigAlg = if (isEcdsa) "SHA256withECDSA" else "SHA256withRSA"
        val signature = Signature.getInstance(sigAlg).apply {
            initSign(privateKey)
            update(prefix)
            update(lenLe)
            update(signedHeaderData)
            update(zipBytes)
        }.sign()

        val proofMsg = ByteArrayOutputStream().apply {
            write(encodeProtoBytesField(1, pubKeyDer))
            write(encodeProtoBytesField(2, signature))
        }.toByteArray()

        val crxHeader = ByteArrayOutputStream().apply {
            write(encodeProtoBytesField(if (isEcdsa) 3 else 2, proofMsg))
            write(encodeProtoBytesField(10000, signedHeaderData))
        }.toByteArray()

        val preamble = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x34327243) // Cr24
            .putInt(3)
            .putInt(crxHeader.size)
            .array()

        return ByteArrayOutputStream().apply {
            write(preamble)
            write(crxHeader)
            write(zipBytes)
        }.toByteArray()
    }

    private fun encodeProtoBytesField(fieldNumber: Int, data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        writeVarint(out, ((fieldNumber shl 3) or 2).toLong())
        writeVarint(out, data.size.toLong())
        out.write(data)
        return out.toByteArray()
    }

    private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
        var v = value
        while ((v and 0x7FL.inv()) != 0L) {
            out.write(((v and 0x7FL) or 0x80L).toInt())
            v = v ushr 7
        }
        out.write((v and 0x7FL).toInt())
    }
}
