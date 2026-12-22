package com.gravity.browser.extensions

import android.net.Uri
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Native Kotlin port of Chromium's `extensions/common/url_pattern.cc` and
 * `components/url_matcher` / Declarative Net Request `urlFilter` matching engine.
 */
object ExtensionUrlMatcher {

    private val regexCache = ConcurrentHashMap<String, Regex>()

    private val MULTI_PART_TLDS = setOf(
        "co.uk", "org.uk", "ac.uk", "gov.uk",
        "com.au", "net.au", "org.au",
        "co.in", "net.in", "org.in", "ac.in", "gov.in",
        "co.jp", "ne.jp", "or.jp",
        "com.br", "com.mx", "com.sg", "com.hk", "com.tw", "co.kr", "co.nz", "co.za"
    )

    /**
     * Evaluates a Chrome Extension Match Pattern (such as `<all_urls>` or wildcard host patterns)
     * against a page URL.
     */
    fun matchesPattern(pattern: String, url: String): Boolean {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty() || url.isBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        val pathAndQuery = buildString {
            append(uri.encodedPath?.ifEmpty { "/" } ?: "/")
            if (!uri.encodedQuery.isNullOrEmpty()) {
                append('?')
                append(uri.encodedQuery)
            }
        }

        if (trimmed == "<all_urls>") {
            return scheme in setOf("http", "https", "file", "ftp")
        }

        val schemeSep = trimmed.indexOf("://")
        if (schemeSep <= 0) return false
        val patScheme = trimmed.substring(0, schemeSep).lowercase(Locale.ROOT)
        val schemeMatches = when (patScheme) {
            "*" -> scheme == "http" || scheme == "https"
            else -> patScheme == scheme
        }
        if (!schemeMatches) return false

        val rest = trimmed.substring(schemeSep + 3)
        val pathSlash = rest.indexOf('/')
        if (pathSlash < 0) return false
        val patHost = rest.substring(0, pathSlash).lowercase(Locale.ROOT)
        val patPath = rest.substring(pathSlash)

        val hostMatches = when {
            patHost == "*" -> true
            patHost.startsWith("*.") -> {
                val baseDomain = patHost.removePrefix("*.")
                host == baseDomain || host.endsWith(".$baseDomain")
            }
            else -> host == patHost
        }
        if (!hostMatches) return false

        if (patPath == "/*" || patPath == "*") return true
        val pathRegex = globToRegex(patPath, caseSensitive = true)
        return pathRegex.matches(pathAndQuery)
    }

    fun matchesContentScript(script: ExtensionContentScript, pageUrl: String): Boolean {
        val included = script.matches.any { matchesPattern(it, pageUrl) }
        if (!included) return false
        if (script.excludeMatches.any { matchesPattern(it, pageUrl) }) return false
        return true
    }

    /**
     * Evaluates a Chromium MV3 `declarativeNetRequest` rule against a subresource/navigation request.
     */
    fun matchesDnrRule(
        rule: DnrRule,
        requestUrl: String,
        requestHost: String,
        initiatorHost: String?,
        resourceType: String
    ): Boolean {
        if (rule.resourceTypes.isNotEmpty() && resourceType !in rule.resourceTypes) {
            return false
        }
        if (rule.excludedResourceTypes.isNotEmpty() && resourceType in rule.excludedResourceTypes) {
            return false
        }

        if (rule.domainType != null) {
            val isFirstParty = isSameSite(requestHost, initiatorHost)
            if (rule.domainType == "firstParty" && !isFirstParty) return false
            if (rule.domainType == "thirdParty" && isFirstParty) return false
        }

        if (rule.requestDomains.isNotEmpty()) {
            if (!matchesAnyDomain(requestHost, rule.requestDomains)) return false
        }
        if (rule.excludedRequestDomains.isNotEmpty()) {
            if (matchesAnyDomain(requestHost, rule.excludedRequestDomains)) return false
        }

        if (rule.initiatorDomains.isNotEmpty()) {
            val init = initiatorHost ?: return false
            if (!matchesAnyDomain(init, rule.initiatorDomains)) return false
        }
        if (rule.excludedInitiatorDomains.isNotEmpty() && initiatorHost != null) {
            if (matchesAnyDomain(initiatorHost, rule.excludedInitiatorDomains)) return false
        }

        val regexStr = rule.regexFilter
        if (!regexStr.isNullOrEmpty()) {
            val compiled = compileCachedRegex(regexStr, rule.isCaseSensitive) ?: return false
            return compiled.containsMatchIn(requestUrl)
        }

        val filter = rule.urlFilter
        if (!filter.isNullOrEmpty()) {
            return matchesDnrUrlFilter(filter, requestUrl, rule.isCaseSensitive)
        }

        // Rule with domain/resource constraints and no urlFilter matches if constraints passed
        return rule.requestDomains.isNotEmpty() || rule.initiatorDomains.isNotEmpty()
    }

    /**
     * Extracts a concrete host anchor from `||domain^` or `||domain/path` DNR `urlFilter` rules
     * so `GravityExtensionRuntime` can index tens of thousands of adblock rules in O(1) buckets.
     */
    fun extractAnchoredDomain(urlFilter: String?): String? {
        if (urlFilter.isNullOrEmpty() || !urlFilter.startsWith("||")) return null
        val rest = urlFilter.substring(2)
        val endIdx = rest.indexOfFirst { it == '^' || it == '/' || it == ':' || it == '*' || it == '?' }
        val candidate = (if (endIdx >= 0) rest.substring(0, endIdx) else rest)
            .lowercase(Locale.ROOT)
            .trimEnd('.')
        if (candidate.isEmpty() || !candidate.contains('.') || candidate.contains('*')) return null
        return candidate
    }

    /**
     * Returns all registrable suffix hosts for `a.b.example.com`:
     * `["a.b.example.com", "b.example.com", "example.com"]`
     */
    fun hostSuffixes(host: String): List<String> {
        val clean = host.lowercase(Locale.ROOT).trimEnd('.')
        if (clean.isEmpty()) return emptyList()
        val out = ArrayList<String>(4)
        var current = clean
        while (current.contains('.')) {
            out.add(current)
            val dot = current.indexOf('.')
            if (dot < 0 || dot + 1 >= current.length) break
            current = current.substring(dot + 1)
        }
        return out
    }

    fun isSameSite(hostA: String, hostB: String?): Boolean {
        if (hostB.isNullOrBlank()) return false
        val regA = registrableDomain(hostA)
        val regB = registrableDomain(hostB)
        return regA.isNotEmpty() && regA == regB
    }

    private fun registrableDomain(host: String): String {
        val parts = host.lowercase(Locale.ROOT).trimEnd('.').split('.').filter { it.isNotEmpty() }
        if (parts.size <= 2) return parts.joinToString(".")
        val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
        return if (lastTwo in MULTI_PART_TLDS && parts.size >= 3) {
            "${parts[parts.size - 3]}.$lastTwo"
        } else {
            lastTwo
        }
    }

    /**
     * Chromium DNR `urlFilter` syntax:
     *  - `||domain^` matches domain anchor (start of host or subdomain boundary)
     *  - `|` at start/end anchors to URL start/end
     *  - `^` matches separator character (anything other than alphanumeric, `_`, `-`, `.`, `%`) or end of URL
     *  - `*` matches any sequence of characters
     */
    fun matchesDnrUrlFilter(
        filter: String,
        requestUrl: String,
        caseSensitive: Boolean
    ): Boolean {
        val cacheKey = "dnr|${if (caseSensitive) "1" else "0"}|$filter"
        val regex = regexCache.getOrPut(cacheKey) {
            buildDnrFilterRegex(filter, caseSensitive)
        }
        return regex.containsMatchIn(requestUrl)
    }

    private fun buildDnrFilterRegex(filter: String, caseSensitive: Boolean): Regex {
        val sb = StringBuilder()
        var i = 0
        var endAnchor = false
        var effectiveEnd = filter.length

        if (filter.startsWith("||")) {
            sb.append("^[a-zA-Z0-9+.-]+://([^/]+\\.)?")
            i = 2
        } else if (filter.startsWith("|")) {
            sb.append("^")
            i = 1
        }

        if (effectiveEnd > i && filter[effectiveEnd - 1] == '|') {
            endAnchor = true
            effectiveEnd--
        }

        while (i < effectiveEnd) {
            when (val ch = filter[i]) {
                '*' -> sb.append(".*")
                '^' -> sb.append("(?:[^a-zA-Z0-9_.%-]|$)")
                '\\', '.', '+', '?', '(', ')', '[', ']', '{', '}', '$', '|' -> {
                    sb.append('\\').append(ch)
                }
                else -> sb.append(ch)
            }
            i++
        }

        if (endAnchor) sb.append("$")
        val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
        return Regex(sb.toString(), options)
    }

    private fun matchesAnyDomain(host: String, domains: Set<String>): Boolean {
        val lowerHost = host.lowercase(Locale.ROOT)
        return domains.any { d ->
            val clean = d.lowercase(Locale.ROOT)
            lowerHost == clean || lowerHost.endsWith(".$clean")
        }
    }

    private fun globToRegex(glob: String, caseSensitive: Boolean): Regex {
        val key = "glob|${if (caseSensitive) "1" else "0"}|$glob"
        return regexCache.getOrPut(key) {
            val sb = StringBuilder("^")
            for (ch in glob) {
                when (ch) {
                    '*' -> sb.append(".*")
                    '\\', '.', '+', '?', '(', ')', '[', ']', '{', '}', '$', '^', '|' -> {
                        sb.append('\\').append(ch)
                    }
                    else -> sb.append(ch)
                }
            }
            sb.append("$")
            val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex(sb.toString(), opts)
        }
    }

    private fun compileCachedRegex(pattern: String, caseSensitive: Boolean): Regex? {
        val key = "re|${if (caseSensitive) "1" else "0"}|$pattern"
        return regexCache[key] ?: runCatching {
            val opts = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex(pattern, opts).also { regexCache[key] = it }
        }.getOrNull()
    }
}
