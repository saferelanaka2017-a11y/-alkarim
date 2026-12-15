package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.local.PreferencesRepository
import com.example.data.remote.AppUpdateCheckResult
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateDownloader
import com.example.data.remote.AppUpdateSettings
import com.example.worker.AppUpdateScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateFeatureTest {

    private lateinit var context: Context
    private lateinit var prefsRepo: PreferencesRepository
    private val checker = AppUpdateChecker()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        prefsRepo = PreferencesRepository(context)
        runBlocking { prefsRepo.clearAllPreferences() }
    }

    @Test
    fun `PreferencesRepository defaults to developer update portal and migrates legacy GitHub default`() = runBlocking {
        val defaults = prefsRepo.getSnapshot().appUpdate
        assertTrue(defaults.autoCheckEnabled)
        assertEquals(
            "https://ais-dev-pbb243ak4wcrfmbdpfvvid-913751017831.europe-west2.run.app/developer",
            defaults.manifestUrl
        )

        // Legacy saved GitHub default auto-migrates to the new developer portal
        prefsRepo.updateAppUpdateSettings {
            it.copy(manifestUrl = AppUpdateChecker.LEGACY_GITHUB_MANIFEST_URL)
        }
        val migrated = prefsRepo.getSnapshot().appUpdate
        assertEquals(AppUpdateChecker.DEVELOPER_PORTAL_URL, migrated.manifestUrl)
    }

    @Test
    fun `normalizeReleaseFeedUrl, resolvePortalUrl, and buildCandidateManifestUrls handle portal and GitHub URLs`() {
        assertEquals(
            "https://api.github.com/repos/myuser/miqat-app/releases/latest",
            AppUpdateChecker.normalizeReleaseFeedUrl("myuser/miqat-app")
        )
        assertEquals(
            "https://api.github.com/repos/myuser/miqat-app/releases/latest",
            AppUpdateChecker.normalizeReleaseFeedUrl("https://github.com/myuser/miqat-app.git")
        )
        assertEquals(
            "https://cdn.example.com/miqat/version.json",
            AppUpdateChecker.normalizeReleaseFeedUrl("https://cdn.example.com/miqat/version.json")
        )
        assertEquals(
            AppUpdateChecker.DEFAULT_MANIFEST_URL,
            AppUpdateChecker.normalizeReleaseFeedUrl(AppUpdateChecker.DEFAULT_MANIFEST_URL)
        )
        assertNull(AppUpdateChecker.normalizeReleaseFeedUrl("file:///sdcard/app-debug.apk"))
        assertNull(AppUpdateChecker.normalizeReleaseFeedUrl("   "))

        assertEquals(
            AppUpdateChecker.DEVELOPER_PORTAL_URL,
            AppUpdateChecker.resolvePortalUrl("")
        )
        assertEquals(
            "https://github.com/myuser/miqat-app/releases",
            AppUpdateChecker.resolvePortalUrl("myuser/miqat-app")
        )

        val candidates = AppUpdateChecker.buildCandidateManifestUrls(AppUpdateChecker.DEVELOPER_PORTAL_URL)
        val origin = "https://ais-dev-pbb243ak4wcrfmbdpfvvid-913751017831.europe-west2.run.app"
        assertEquals(AppUpdateChecker.DEVELOPER_PORTAL_URL, candidates.first())
        assertTrue(candidates.contains("$origin/api/version.json"))
        assertTrue(candidates.contains("$origin/version.json"))
        assertTrue(candidates.contains("$origin/api/latest"))
        assertTrue(candidates.contains("$origin/developer/version.json"))
    }

    @Test
    fun `parseUpdatePayload parses nested web portal JSON and resolves relative APK paths`() {
        val nestedWebPayload = """
            {
              "latest": {
                "version_code": 5,
                "version_name": "v2.5",
                "apk_url": "/api/downloads/alkarim-v2.5.apk",
                "changelog": "تحديث من بوابة المطور"
              }
            }
        """.trimIndent()

        val result = checker.parseUpdatePayload(
            jsonRaw = nestedWebPayload,
            currentVersionCode = 1,
            currentVersionName = "1.0",
            baseOriginUrl = AppUpdateChecker.DEVELOPER_PORTAL_URL
        )
        assertTrue(result is AppUpdateCheckResult.UpdateAvailable)
        val available = result as AppUpdateCheckResult.UpdateAvailable
        assertEquals(5, available.versionCode)
        assertEquals("v2.5", available.versionName)
        assertEquals(
            "https://ais-dev-pbb243ak4wcrfmbdpfvvid-913751017831.europe-west2.run.app/api/downloads/alkarim-v2.5.apk",
            available.downloadUrl
        )
        assertEquals("تحديث من بوابة المطور", available.releaseNotes)
    }

    @Test
    fun `checkForUpdate probes portal api endpoints when developer page returns HTML`() = runBlocking {
        val mockClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                val (code, contentType, body) = when (path) {
                    "/developer" -> Triple(200, "text/html; charset=utf-8", "<!doctype html><html><body>Portal</body></html>")
                    "/api/version.json" -> Triple(
                        200,
                        "application/json",
                        """{"versionCode": 2, "versionName": "2.0", "downloadUrl": "/downloads/alkarim-2.0.apk", "releaseNotes": "إصدار جديد"}"""
                    )
                    else -> Triple(404, "text/plain", "Not Found")
                }
                okhttp3.Response.Builder()
                    .request(req)
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(code)
                    .message("OK")
                    .header("Content-Type", contentType)
                    .body(
                        with(okhttp3.ResponseBody.Companion) {
                            with(okhttp3.MediaType.Companion) {
                                body.toResponseBody(contentType.toMediaType())
                            }
                        }
                    )
                    .build()
            }
            .build()

        val mockChecker = AppUpdateChecker(client = mockClient)
        val result = mockChecker.checkForUpdate(
            rawSource = AppUpdateChecker.DEVELOPER_PORTAL_URL,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(result is AppUpdateCheckResult.UpdateAvailable)
        val update = result as AppUpdateCheckResult.UpdateAvailable
        assertEquals("2.0", update.versionName)
        assertEquals(
            "https://ais-dev-pbb243ak4wcrfmbdpfvvid-913751017831.europe-west2.run.app/downloads/alkarim-2.0.apk",
            update.downloadUrl
        )
    }

    @Test
    fun `checkForUpdate reports clear message when developer site is gated by browser cookie check`() = runBlocking {
        val mockClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val origReq = chain.request()
                val redirectedReq = origReq.newBuilder()
                    .url("https://ais-dev-pbb243ak4wcrfmbdpfvvid-913751017831.europe-west2.run.app/__cookie_check.html?return_url=%2Fdeveloper")
                    .build()
                okhttp3.Response.Builder()
                    .request(redirectedReq)
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "text/html")
                    .body(
                        with(okhttp3.ResponseBody.Companion) {
                            with(okhttp3.MediaType.Companion) {
                                "<html><script src=\"/_aistudio-iframe.js\"></script></html>"
                                    .toResponseBody("text/html".toMediaType())
                            }
                        }
                    )
                    .build()
            }
            .build()

        val mockChecker = AppUpdateChecker(client = mockClient)
        val result = mockChecker.checkForUpdate(
            rawSource = AppUpdateChecker.DEVELOPER_PORTAL_URL,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(result is AppUpdateCheckResult.Error)
        val err = result as AppUpdateCheckResult.Error
        assertTrue(err.messageAr.contains("فتح موقع التحديث"))
    }

    @Test
    fun `parseUpdatePayload parses GitHub Release JSON and selects app-debug apk asset`() {
        val githubJson = """
            {
              "tag_name": "v1.4.0",
              "html_url": "https://github.com/myuser/miqat-app/releases/tag/v1.4.0",
              "body": "تحسينات في الأذان والودجت",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://github.com/myuser/miqat-app/releases/download/v1.4.0/checksums.txt"
                },
                {
                  "name": "app-debug.apk",
                  "browser_download_url": "https://github.com/myuser/miqat-app/releases/download/v1.4.0/app-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val result = checker.parseUpdatePayload(
            jsonRaw = githubJson,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(result is AppUpdateCheckResult.UpdateAvailable)
        val update = result as AppUpdateCheckResult.UpdateAvailable
        assertEquals("1.4.0", update.versionName)
        assertEquals(
            "https://github.com/myuser/miqat-app/releases/download/v1.4.0/app-debug.apk",
            update.downloadUrl
        )
        assertEquals("تحسينات في الأذان والودجت", update.releaseNotes)
    }

    @Test
    fun `parseUpdatePayload detects v1_0 vs v2_0 accurately even when versionCode stays 1`() {
        val remoteV1 = """
            {
              "versionCode": 1,
              "versionName": "v1.0",
              "downloadUrl": "https://github.com/saferelanaka2017-a11y/MyApp-Updates/releases/download/v1.0/app-debug.apk"
            }
        """.trimIndent()
        val v1Result = checker.parseUpdatePayload(
            jsonRaw = remoteV1,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(v1Result is AppUpdateCheckResult.UpToDate)

        val remoteV2SameCode = """
            {
              "versionCode": 1,
              "versionName": "v2.0",
              "downloadUrl": "https://github.com/saferelanaka2017-a11y/MyApp-Updates/releases/download/v2.0/app-debug.apk"
            }
        """.trimIndent()
        val v2Result = checker.parseUpdatePayload(
            jsonRaw = remoteV2SameCode,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(v2Result is AppUpdateCheckResult.UpdateAvailable)
        val available = v2Result as AppUpdateCheckResult.UpdateAvailable
        assertEquals("v2.0", available.versionName)
        assertEquals(
            "https://github.com/saferelanaka2017-a11y/MyApp-Updates/releases/download/v2.0/app-debug.apk",
            available.downloadUrl
        )

        // And once device updates to 2.0 / v2.0, remote v2.0 is UpToDate
        val afterUpdate = checker.parseUpdatePayload(
            jsonRaw = remoteV2SameCode,
            currentVersionCode = 1,
            currentVersionName = "v2.0"
        )
        assertTrue(afterUpdate is AppUpdateCheckResult.UpToDate)
    }

    @Test
    fun `parseUpdatePayload parses version json manifest and detects UpToDate vs UpdateAvailable`() {
        val manifestNewer = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "downloadUrl": "https://example.com/releases/app-debug.apk",
              "releaseNotes": "نسخة جديدة"
            }
        """.trimIndent()

        val newerResult = checker.parseUpdatePayload(
            jsonRaw = manifestNewer,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(newerResult is AppUpdateCheckResult.UpdateAvailable)
        assertEquals(3, (newerResult as AppUpdateCheckResult.UpdateAvailable).versionCode)

        val manifestSame = """
            {
              "versionCode": 1,
              "versionName": "1.0",
              "downloadUrl": "https://example.com/releases/app-debug.apk"
            }
        """.trimIndent()
        val sameResult = checker.parseUpdatePayload(
            jsonRaw = manifestSame,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(sameResult is AppUpdateCheckResult.UpToDate)
    }

    @Test
    fun `AppUpdateSettings hasAvailableUpdate and PreferencesRepository persistence work end to end`() = runBlocking {
        val saved = AppUpdateSettings(
            autoCheckEnabled = true,
            manifestUrl = "myuser/miqat-app",
            latestVersionCode = 1,
            latestVersionName = "v2.0",
            downloadUrl = "https://github.com/myuser/miqat-app/releases/download/v2.0/app-debug.apk",
            releaseNotesAr = "تحديث رئيسي",
            lastCheckedMillis = 123456789L
        )
        prefsRepo.updateAppUpdateSettings { saved }

        val loaded = prefsRepo.getSnapshot().appUpdate
        assertEquals(saved, loaded)
        assertTrue(loaded.hasAvailableUpdate(currentVersionCode = 1, currentVersionName = "1.0"))
        assertFalse(loaded.hasAvailableUpdate(currentVersionCode = 1, currentVersionName = "2.0"))
    }

    @Test
    fun `AppUpdateDownloader validates APK zip header and manages cached update files`() {
        AppUpdateDownloader.clearCachedApks(context)
        val apkFile = AppUpdateDownloader.apkFileForVersion(context, "v2.0")

        // HTML error page should be rejected
        apkFile.writeBytes("<html>404 Not Found</html>".repeat(60).toByteArray())
        assertFalse(AppUpdateDownloader.isValidApkFile(apkFile))
        assertNull(AppUpdateDownloader.findCachedApk(context, "v2.0"))

        // Valid ZIP/APK magic bytes + size >= 1024 should be accepted
        val validBytes = ByteArray(2048).apply {
            this[0] = 0x50 // 'P'
            this[1] = 0x4B // 'K'
        }
        apkFile.writeBytes(validBytes)
        assertTrue(AppUpdateDownloader.isValidApkFile(apkFile))
        assertNotNull(AppUpdateDownloader.findCachedApk(context, "v2.0"))

        AppUpdateDownloader.clearCachedApks(context)
        assertNull(AppUpdateDownloader.findCachedApk(context, "v2.0"))
    }

    @Test
    fun `AppUpdateScheduler enqueues periodic update worker when configured and cancels when disabled`() {
        val workManager = WorkManager.getInstance(context)
        AppUpdateScheduler.schedulePeriodicCheck(
            context = context,
            settings = AppUpdateSettings(
                autoCheckEnabled = true,
                manifestUrl = AppUpdateChecker.DEFAULT_MANIFEST_URL
            )
        )
        val enqueued = workManager
            .getWorkInfosForUniqueWork(AppUpdateScheduler.UNIQUE_APP_UPDATE_WORK)
            .get()
        assertTrue(enqueued.any { it.state == WorkInfo.State.ENQUEUED })

        AppUpdateScheduler.schedulePeriodicCheck(
            context = context,
            settings = AppUpdateSettings(
                autoCheckEnabled = false,
                manifestUrl = AppUpdateChecker.DEFAULT_MANIFEST_URL
            )
        )
        val afterDisable = workManager
            .getWorkInfosForUniqueWork(AppUpdateScheduler.UNIQUE_APP_UPDATE_WORK)
            .get()
        assertTrue(afterDisable.isEmpty() || afterDisable.all { it.state == WorkInfo.State.CANCELLED })
    }

    @Test
    fun `alkarim GitHub release link normalizes, prefers app-release apk, and works as automatic fallback`() = runBlocking {
        assertEquals(
            AppUpdateChecker.GITHUB_ALKARIM_RELEASES_API_URL,
            AppUpdateChecker.normalizeReleaseFeedUrl(AppUpdateChecker.GITHUB_ALKARIM_RELEASE_APK_URL)
        )
        assertEquals(
            AppUpdateChecker.GITHUB_ALKARIM_RELEASES_PAGE_URL,
            AppUpdateChecker.resolvePortalUrl(AppUpdateChecker.GITHUB_ALKARIM_RELEASES_API_URL)
        )

        val dualAssetsReleaseJson = """
            {
              "tag_name": "v2.1.0",
              "html_url": "https://github.com/saferelanaka2017-a11y/-alkarim/releases/tag/v2.1.0",
              "body": "دمج دعاء الشعراوي وتحديث مصحف المعلم",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "browser_download_url": "https://github.com/saferelanaka2017-a11y/-alkarim/releases/download/v2.1.0/app-debug.apk"
                },
                {
                  "name": "app-release.apk",
                  "browser_download_url": "https://github.com/saferelanaka2017-a11y/-alkarim/releases/download/v2.1.0/app-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = checker.parseUpdatePayload(
            jsonRaw = dualAssetsReleaseJson,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        ) as AppUpdateCheckResult.UpdateAvailable
        assertEquals(
            "https://github.com/saferelanaka2017-a11y/-alkarim/releases/download/v2.1.0/app-release.apk",
            parsed.downloadUrl
        )

        // Fallback check hits GitHub releases/latest if primary portal returns HTML without JSON
        val mockClient = okhttp3.OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val urlStr = req.url.toString()
                val (code, cType, body) = when {
                    urlStr.contains("api.github.com/repos/saferelanaka2017-a11y/-alkarim/releases/latest") ->
                        Triple(200, "application/json", dualAssetsReleaseJson)
                    else -> Triple(200, "text/html", "<html><body>Portal</body></html>")
                }
                okhttp3.Response.Builder()
                    .request(req)
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(code)
                    .message("OK")
                    .header("Content-Type", cType)
                    .body(
                        with(okhttp3.ResponseBody.Companion) {
                            with(okhttp3.MediaType.Companion) {
                                body.toResponseBody(cType.toMediaType())
                            }
                        }
                    )
                    .build()
            }
            .build()

        val fallbackChecker = AppUpdateChecker(client = mockClient)
        val fallbackResult = fallbackChecker.checkForUpdateWithFallback(
            rawSource = AppUpdateChecker.DEFAULT_MANIFEST_URL,
            currentVersionCode = 1,
            currentVersionName = "1.0"
        )
        assertTrue(fallbackResult is AppUpdateCheckResult.UpdateAvailable)
        assertEquals(
            "https://github.com/saferelanaka2017-a11y/-alkarim/releases/download/v2.1.0/app-release.apk",
            (fallbackResult as AppUpdateCheckResult.UpdateAvailable).downloadUrl
        )
    }
}
