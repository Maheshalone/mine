package com.gravity.browser.extensions

import androidx.compose.runtime.Immutable

enum class ExtensionPackageFormat(val label: String) {
    CRX3("CRX3"),
    CRX2("CRX2"),
    ZIP("ZIP")
}

enum class ContentScriptRunAt(val raw: String) {
    DOCUMENT_START("document_start"),
    DOCUMENT_END("document_end"),
    DOCUMENT_IDLE("document_idle");

    companion object {
        fun fromRaw(raw: String?): ContentScriptRunAt = when (raw?.lowercase()) {
            "document_start" -> DOCUMENT_START
            "document_end" -> DOCUMENT_END
            else -> DOCUMENT_IDLE
        }
    }
}

enum class DnrActionType {
    BLOCK,
    ALLOW,
    UPGRADE_SCHEME,
    REDIRECT,
    ALLOW_ALL_REQUESTS
}

@Immutable
data class ExtensionContentScript(
    val matches: List<String>,
    val excludeMatches: List<String> = emptyList(),
    val jsFiles: List<String> = emptyList(),
    val cssFiles: List<String> = emptyList(),
    val runAt: ContentScriptRunAt = ContentScriptRunAt.DOCUMENT_IDLE,
    val allFrames: Boolean = false
)

@Immutable
data class ExtensionActionMeta(
    val defaultPopup: String? = null,
    val defaultTitle: String? = null,
    val defaultIconPath: String? = null
)

@Immutable
data class DnrRuleResource(
    val id: String,
    val enabled: Boolean,
    val path: String
)

@Immutable
data class DnrRule(
    val id: Int,
    val priority: Int = 1,
    val actionType: DnrActionType = DnrActionType.BLOCK,
    val redirectUrl: String? = null,
    val urlFilter: String? = null,
    val regexFilter: String? = null,
    val isCaseSensitive: Boolean = false,
    val domainType: String? = null,
    val resourceTypes: Set<String> = emptySet(),
    val excludedResourceTypes: Set<String> = emptySet(),
    val initiatorDomains: Set<String> = emptySet(),
    val excludedInitiatorDomains: Set<String> = emptySet(),
    val requestDomains: Set<String> = emptySet(),
    val excludedRequestDomains: Set<String> = emptySet()
)

@Immutable
data class ExtensionPermissionInfo(
    val name: String,
    val label: String,
    val description: String,
    val isHostPermission: Boolean = false,
    val isHighPrivilege: Boolean = false
)

@Immutable
data class CrxUnpackResult(
    val extensionId: String,
    val format: ExtensionPackageFormat,
    val signatureVerified: Boolean,
    val verificationNote: String,
    val extractedFileCount: Int
)

@Immutable
data class InstalledExtension(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val manifestVersion: Int,
    val installDirPath: String,
    val iconRelativePath: String? = null,
    val packageFormat: ExtensionPackageFormat = ExtensionPackageFormat.ZIP,
    val signatureVerified: Boolean = false,
    val verificationNote: String = "",
    val enabled: Boolean = true,
    val permissions: List<String> = emptyList(),
    val hostPermissions: List<String> = emptyList(),
    val grantedPermissions: Set<String> = emptySet(),
    val contentScripts: List<ExtensionContentScript> = emptyList(),
    val action: ExtensionActionMeta = ExtensionActionMeta(),
    val dnrRuleResources: List<DnrRuleResource> = emptyList(),
    val backgroundServiceWorker: String? = null,
    val backgroundScripts: List<String> = emptyList(),
    val backgroundPage: String? = null,
    val unsupportedFeatures: List<String> = emptyList(),
    val loadedDnrRuleCount: Int = 0,
    val blockedRequestCount: Long = 0L,
    val badgeText: String = "",
    val badgeColorHex: String = "#4252E8",
    val installedAtMs: Long = System.currentTimeMillis()
) {
    val hasPopup: Boolean
        get() = !action.defaultPopup.isNullOrBlank()
}

data class ExtensionInstallOutcome(
    val extension: InstalledExtension? = null,
    val errorMessage: String? = null
)
