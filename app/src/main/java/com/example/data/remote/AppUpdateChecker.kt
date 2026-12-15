package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateSettings(
    val autoCheckEnabled: Boolean = true,
    val manifestUrl: String = AppUpdateChecker.DEFAULT_MANIFEST_URL,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val downloadUrl: String = "",
    val releaseNotesAr: String = "",
    val lastCheckedMillis: Long = 0L
) {
    fun hasAvailableUpdate(currentVersionCode: Int, currentVersionName: String): Boolean {
        if (downloadUrl.isBlank()) return false
        return AppUpdateChecker.isRemoteNewer(
            remoteVersionCode = latestVersionCode,
            remoteVersionName = latestVersionName,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )
    }
}

sealed class AppUpdateCheckResult {
    data class UpdateAvailable(
        val versionCode: Int,
        val versionName: String,
        val downloadUrl: String,
        val releaseNotes: String
    ) : AppUpdateCheckResult()

    data class UpToDate(
        val versionCode: Int,
        val versionName: String
    ) : AppUpdateCheckResult()

    data class Error(val messageAr: String) : AppUpdateCheckResult()
}

class AppUpdateChecker(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {

    suspend fun checkForUpdate(
        rawSource: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeReleaseFeedUrl(rawSource)
            ?: return@withContext AppUpdateCheckResult.Error(
                "أدخل رابط موقع التحديث أو ملف version.json (مثال: https://... أو owner/repo)"
            )

        val candidateUrls = buildCandidateManifestUrls(normalizedUrl)
        var sawHtmlPortal = false
        var lastHttpCode: Int? = null

        try {
            for (candidateUrl in candidateUrls) {
                val requestUrl = appendCacheBusterIfRawFeed(candidateUrl)
                val request = Request.Builder()
                    .url(requestUrl)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Cache-Control", "no-cache, no-store, max-age=0")
                    .header("Pragma", "no-cache")
                    .header("Accept", "application/json")
                    .header("User-Agent", "alkarim-Android-Updater")
                    .build()

                client.newCall(request).execute().use { response ->
                    val finalUrl = response.request.url.toString()
                    val contentType = response.header("Content-Type")
                    val body = response.body?.string().orEmpty()

                    if (isAuthGateResponse(finalUrl, body)) {
                        return@withContext AppUpdateCheckResult.Error(
                            "موقع التحديث محمي بتسجيل دخول المطور في المتصفح — اضغط «فتح موقع التحديث» أدناه، أو استخدم رابط version.json عام."
                        )
                    }

                    if (!response.isSuccessful) {
                        lastHttpCode = response.code
                        if (candidateUrls.size == 1) {
                            return@withContext AppUpdateCheckResult.Error(
                                "تعذّر التحقق من التحديث (رمز HTTP ${response.code})"
                            )
                        }
                        return@use
                    }

                    if (body.isBlank()) {
                        if (candidateUrls.size == 1) {
                            return@withContext AppUpdateCheckResult.Error("استجابة فارغة من خادم التحديثات")
                        }
                        return@use
                    }

                    if (looksLikeHtml(body, contentType)) {
                        sawHtmlPortal = true
                        return@use
                    }

                    val parsed = parseUpdatePayload(
                        jsonRaw = body,
                        currentVersionCode = currentVersionCode,
                        currentVersionName = currentVersionName,
                        baseOriginUrl = finalUrl
                    )
                    if (parsed is AppUpdateCheckResult.UpdateAvailable || parsed is AppUpdateCheckResult.UpToDate) {
                        return@withContext parsed
                    }
                    if (candidateUrls.size == 1) {
                        return@withContext parsed
                    }
                }
            }

            when {
                sawHtmlPortal -> AppUpdateCheckResult.Error(
                    "موقع التحديث متصل كصفحة ويب بدون ملف JSON عام — افتح موقع التحديث مباشرة في المتصفح من الزر أدناه."
                )
                lastHttpCode != null -> AppUpdateCheckResult.Error(
                    "تعذّر التحقق من التحديث (رمز HTTP $lastHttpCode)"
                )
                else -> AppUpdateCheckResult.Error(
                    "تعذّر الاتصال بخادم التحديثات — تأكد من الإنترنت وصحة الرابط"
                )
            }
        } catch (_: Exception) {
            AppUpdateCheckResult.Error("تعذّر الاتصال بخادم التحديثات — تأكد من الإنترنت وصحة الرابط")
        }
    }

    internal fun parseUpdatePayload(
        jsonRaw: String,
        currentVersionCode: Int,
        currentVersionName: String,
        baseOriginUrl: String? = null
    ): AppUpdateCheckResult {
        val rawRoot = runCatching { JSONObject(jsonRaw) }.getOrNull()
            ?: return AppUpdateCheckResult.Error("تنسيق JSON غير صالح في استجابة التحديث")

        val root = unwrapPayloadObject(rawRoot)

        val isGitHubRelease = root.has("tag_name") || root.has("assets")
        val remoteVersionCode: Int
        val remoteVersionName: String
        val downloadUrl: String
        val releaseNotes: String

        if (isGitHubRelease) {
            val tagName = root.optString("tag_name", "").trim()
            val cleanVer = tagName.removePrefix("v").removePrefix("V").trim()
            remoteVersionName = cleanVer.ifEmpty { root.optString("name", "").trim() }
            remoteVersionCode = readIntOrString(root, "versionCode", "version_code", "buildNumber", "build")
            releaseNotes = root.optString("body", "").trim()

            var releaseApkUrl = ""
            var anyApkUrl = ""
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    val resolved = resolveSafeHttpUrl(url, baseOriginUrl)
                    if (assetName.endsWith(".apk", ignoreCase = true) && resolved.isNotBlank()) {
                        if (anyApkUrl.isBlank()) anyApkUrl = resolved
                        if (assetName.contains("release", ignoreCase = true) && releaseApkUrl.isBlank()) {
                            releaseApkUrl = resolved
                        } else if (assetName.contains("debug", ignoreCase = true) && releaseApkUrl.isBlank()) {
                            anyApkUrl = resolved
                        }
                    }
                }
            }
            val apkAssetUrl = releaseApkUrl.ifBlank { anyApkUrl }
            val htmlUrl = resolveSafeHttpUrl(root.optString("html_url", "").trim(), baseOriginUrl)
            downloadUrl = when {
                apkAssetUrl.isNotBlank() -> apkAssetUrl
                htmlUrl.isNotBlank() -> htmlUrl
                else -> ""
            }
        } else {
            remoteVersionCode = readIntOrString(
                root,
                "versionCode",
                "version_code",
                "buildNumber",
                "build_number",
                "build",
                "code"
            )
            remoteVersionName = firstNonBlankString(
                root,
                "versionName",
                "version_name",
                "version",
                "latestVersion",
                "latest_version"
            )
            releaseNotes = firstNonBlankString(
                root,
                "releaseNotes",
                "release_notes",
                "notes",
                "changelog",
                "description"
            )
            val candidateUrl = firstNonBlankString(
                root,
                "downloadUrl",
                "download_url",
                "apkUrl",
                "apk_url",
                "fileUrl",
                "file_url",
                "url",
                "apk"
            )
            downloadUrl = resolveSafeHttpUrl(candidateUrl, baseOriginUrl)
        }

        val newerAvailable = isRemoteNewer(
            remoteVersionCode = remoteVersionCode,
            remoteVersionName = remoteVersionName,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )

        return if (newerAvailable && downloadUrl.isNotBlank()) {
            AppUpdateCheckResult.UpdateAvailable(
                versionCode = remoteVersionCode,
                versionName = remoteVersionName.ifEmpty { "v$remoteVersionCode" },
                downloadUrl = downloadUrl,
                releaseNotes = releaseNotes.ifEmpty { "يتوفر إصدار أحدث من تطبيق alkarim." }
            )
        } else {
            AppUpdateCheckResult.UpToDate(
                versionCode = currentVersionCode,
                versionName = currentVersionName
            )
        }
    }

    private fun unwrapPayloadObject(rawRoot: JSONObject): JSONObject {
        val hasDirectKeys = listOf(
            "tag_name", "assets", "versionCode", "version_code", "versionName",
            "version_name", "version", "downloadUrl", "download_url", "apkUrl", "apk_url", "url"
        ).any { rawRoot.has(it) }
        if (hasDirectKeys) return rawRoot

        for (wrapperKey in listOf("latest", "update", "release", "android", "data")) {
            val nested = rawRoot.optJSONObject(wrapperKey)
            if (nested != null) return nested
        }
        return rawRoot
    }

    private fun firstNonBlankString(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.optString(key, "").trim()
            if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) {
                return value
            }
        }
        return ""
    }

    private fun readIntOrString(obj: JSONObject, vararg keys: String): Int {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key)
            when (raw) {
                is Number -> return raw.toInt()
                is String -> raw.trim().toIntOrNull()?.let { return it }
            }
        }
        return 0
    }

    suspend fun checkForUpdateWithFallback(
        rawSource: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateCheckResult {
        val primary = checkForUpdate(
            rawSource = rawSource,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )
        if (primary is AppUpdateCheckResult.UpdateAvailable) return primary

        val normalizedPrimary = normalizeReleaseFeedUrl(rawSource).orEmpty()
        val alreadyCheckedAlkarimRepo = normalizedPrimary.contains(GITHUB_ALKARIM_REPO, ignoreCase = true)
        if (alreadyCheckedAlkarimRepo) return primary

        val fallback = checkForUpdate(
            rawSource = GITHUB_ALKARIM_RELEASES_API_URL,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )
        return when (fallback) {
            is AppUpdateCheckResult.UpdateAvailable -> fallback
            is AppUpdateCheckResult.UpToDate -> fallback
            is AppUpdateCheckResult.Error -> primary
        }
    }

    companion object {
        const val DEVELOPER_PORTAL_URL =
            "https://ais-dev-pbb243ak4wcrfmbdpfvvid-913751017831.europe-west2.run.app/developer"

        const val DEFAULT_MANIFEST_URL = DEVELOPER_PORTAL_URL

        const val LEGACY_GITHUB_MANIFEST_URL =
            "https://raw.githubusercontent.com/saferelanaka2017-a11y/MyApp-Updates/refs/heads/main/version.json"

        const val GITHUB_ALKARIM_REPO = "saferelanaka2017-a11y/-alkarim"

        const val GITHUB_ALKARIM_RELEASE_APK_URL =
            "https://github.com/saferelanaka2017-a11y/-alkarim/releases/download/v.0.1/app-release.apk"

        const val GITHUB_ALKARIM_RELEASES_API_URL =
            "https://api.github.com/repos/saferelanaka2017-a11y/-alkarim/releases/latest"

        const val GITHUB_ALKARIM_RELEASES_PAGE_URL =
            "https://github.com/saferelanaka2017-a11y/-alkarim/releases"

        fun isRemoteNewer(
            remoteVersionCode: Int,
            remoteVersionName: String,
            currentVersionCode: Int,
            currentVersionName: String
        ): Boolean {
            if (remoteVersionCode > currentVersionCode) return true
            if (remoteVersionName.isNotBlank() &&
                compareSemanticVersions(remoteVersionName, currentVersionName) > 0
            ) {
                return remoteVersionCode <= 0 || remoteVersionCode >= currentVersionCode
            }
            return false
        }

        fun isSafeHttpUrl(url: String): Boolean {
            val trimmed = url.trim().lowercase()
            return trimmed.startsWith("https://") || trimmed.startsWith("http://")
        }

        fun resolveSafeHttpUrl(candidateUrl: String, baseOriginUrl: String? = null): String {
            val trimmed = candidateUrl.trim()
            if (trimmed.isBlank()) return ""
            if (isSafeHttpUrl(trimmed)) return trimmed
            val baseHttp = baseOriginUrl?.toHttpUrlOrNull() ?: return ""
            val resolved = baseHttp.resolve(trimmed)?.toString().orEmpty()
            return if (isSafeHttpUrl(resolved)) resolved else ""
        }

        fun resolvePortalUrl(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.isBlank()) return DEVELOPER_PORTAL_URL
            val slugRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
            if (slugRegex.matches(trimmed)) {
                return "https://github.com/$trimmed/releases"
            }
            val apiMatch = Regex("^https?://api\\.github\\.com/repos/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)(?:/.*)?$")
                .matchEntire(trimmed)
            if (apiMatch != null) {
                return "https://github.com/${apiMatch.groupValues[1]}/${apiMatch.groupValues[2]}/releases"
            }
            return if (isSafeHttpUrl(trimmed)) trimmed else DEVELOPER_PORTAL_URL
        }

        internal fun isAuthGateResponse(finalUrl: String, body: String): Boolean {
            val lowerUrl = finalUrl.lowercase()
            if (lowerUrl.contains("__cookie_check") ||
                lowerUrl.contains("accounts.google.com") ||
                lowerUrl.contains("/signin")
            ) {
                return true
            }
            val lowerBody = body.take(2048).lowercase()
            return lowerBody.contains("_aistudio-iframe.js") ||
                lowerBody.contains("__cookie_check") ||
                lowerBody.contains("accounts.google.com/v3/signin")
        }

        internal fun looksLikeHtml(body: String, contentType: String?): Boolean {
            if (contentType?.contains("text/html", ignoreCase = true) == true) return true
            val trimmed = body.trimStart()
            return trimmed.startsWith("<!doctype", ignoreCase = true) ||
                trimmed.startsWith("<html", ignoreCase = true) ||
                trimmed.startsWith("<head", ignoreCase = true)
        }

        internal fun buildCandidateManifestUrls(normalizedUrl: String): List<String> {
            val parsed = normalizedUrl.toHttpUrlOrNull() ?: return listOf(normalizedUrl)
            val hostLower = parsed.host.lowercase()
            val pathLower = parsed.encodedPath.lowercase()
            if (hostLower == "api.github.com" ||
                hostLower == "raw.githubusercontent.com" ||
                pathLower.endsWith(".json")
            ) {
                return listOf(normalizedUrl)
            }

            val portSuffix = if ((parsed.scheme == "https" && parsed.port == 443) ||
                (parsed.scheme == "http" && parsed.port == 80)
            ) {
                ""
            } else {
                ":${parsed.port}"
            }
            val origin = "${parsed.scheme}://${parsed.host}$portSuffix"
            val cleanSubPath = parsed.encodedPath.trimEnd('/')

            return buildList {
                add(normalizedUrl)
                add("$origin/api/version.json")
                add("$origin/version.json")
                add("$origin/api/update")
                add("$origin/api/updates/latest")
                add("$origin/api/latest")
                add("$origin/api/manifest")
                add("$origin/manifest.json")
                if (cleanSubPath.isNotEmpty() && cleanSubPath != "/") {
                    add("$origin$cleanSubPath/version.json")
                    add("$origin$cleanSubPath/api/version.json")
                    add("$origin$cleanSubPath/api/latest")
                }
            }.distinct()
        }

        internal fun appendCacheBusterIfRawFeed(url: String, nowMillis: Long = System.currentTimeMillis()): String {
            if (!url.contains("raw.githubusercontent.com", ignoreCase = true)) return url
            val sep = if (url.contains('?')) '&' else '?'
            return "${url}${sep}t=$nowMillis"
        }

        fun normalizeReleaseFeedUrl(rawInput: String): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isBlank()) return null

            // Shorthand "owner/repo"
            val slugRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
            if (slugRegex.matches(trimmed)) {
                return "https://api.github.com/repos/$trimmed/releases/latest"
            }

            // Standard GitHub web URL "https://github.com/owner/repo" -> GitHub API latest release
            val ghRepoMatch = Regex("^https?://github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)(?:/.*)?$")
                .matchEntire(trimmed)
            if (ghRepoMatch != null) {
                val owner = ghRepoMatch.groupValues[1]
                val repo = ghRepoMatch.groupValues[2].removeSuffix(".git")
                return "https://api.github.com/repos/$owner/$repo/releases/latest"
            }

            return if (isSafeHttpUrl(trimmed)) trimmed else null
        }

        fun compareSemanticVersions(remote: String, local: String): Int {
            val rParts = remote.removePrefix("v").removePrefix("V")
                .split(".", "-", "_")
                .mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
            val lParts = local.removePrefix("v").removePrefix("V")
                .split(".", "-", "_")
                .mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
            val count = maxOf(rParts.size, lParts.size)
            for (i in 0 until count) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r.compareTo(l)
            }
            return 0
        }
    }
}
