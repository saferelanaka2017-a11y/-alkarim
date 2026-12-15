package com.example.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.alarm.NotificationChannels
import com.example.data.local.PreferencesRepository
import com.example.data.remote.AppUpdateCheckResult
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateDownloader
import com.example.data.remote.AppUpdateSettings
import java.util.concurrent.TimeUnit

object AppUpdateScheduler {
    const val UNIQUE_APP_UPDATE_WORK = "miqat_periodic_app_update_check"
    const val EXTRA_TRIGGER_APP_UPDATE_INSTALL = "extra_trigger_app_update_install"

    fun schedulePeriodicCheck(context: Context, settings: AppUpdateSettings) {
        val manager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return

        if (!settings.autoCheckEnabled || settings.manifestUrl.isBlank()) {
            manager.cancelUniqueWork(UNIQUE_APP_UPDATE_WORK)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<AppUpdateCheckWorker>(
            15L, TimeUnit.MINUTES,
            5L, TimeUnit.MINUTES
        )
            .setInitialDelay(1L, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .addTag("miqat_app_update")
            .build()

        manager.enqueueUniquePeriodicWork(
            UNIQUE_APP_UPDATE_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

class AppUpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = PreferencesRepository(applicationContext)
        val settings = repo.getSnapshot().appUpdate
        if (!settings.autoCheckEnabled || settings.manifestUrl.isBlank()) {
            return Result.success()
        }

        val checker = AppUpdateChecker()
        return when (
            val result = checker.checkForUpdateWithFallback(
                rawSource = settings.manifestUrl,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
        ) {
            is AppUpdateCheckResult.UpdateAvailable -> {
                val previousCode = settings.latestVersionCode
                val previousName = settings.latestVersionName
                repo.updateAppUpdateSettings {
                    it.copy(
                        latestVersionCode = result.versionCode,
                        latestVersionName = result.versionName,
                        downloadUrl = result.downloadUrl,
                        releaseNotesAr = result.releaseNotes,
                        lastCheckedMillis = System.currentTimeMillis()
                    )
                }

                // Automatically pre-download APK in background so install is instant on tap
                val downloader = AppUpdateDownloader()
                val apkReady = downloader.downloadApk(
                    context = applicationContext,
                    downloadUrl = result.downloadUrl,
                    versionName = result.versionName
                ).isSuccess

                val isFreshDiscovery = (result.versionCode > previousCode) ||
                    (result.versionName != previousName && result.versionName.isNotBlank())
                if (isFreshDiscovery || apkReady) {
                    showUpdateAvailableNotification(
                        context = applicationContext,
                        versionName = result.versionName,
                        releaseNotes = result.releaseNotes,
                        isApkReady = apkReady
                    )
                }
                Result.success()
            }
            is AppUpdateCheckResult.UpToDate -> {
                repo.updateAppUpdateSettings {
                    it.copy(
                        latestVersionCode = BuildConfig.VERSION_CODE,
                        latestVersionName = BuildConfig.VERSION_NAME,
                        downloadUrl = "",
                        releaseNotesAr = "",
                        lastCheckedMillis = System.currentTimeMillis()
                    )
                }
                Result.success()
            }
            is AppUpdateCheckResult.Error -> Result.retry()
        }
    }

    companion object {
        private const val UPDATE_NOTIFICATION_ID = 4901

        fun showUpdateAvailableNotification(
            context: Context,
            versionName: String,
            releaseNotes: String,
            isApkReady: Boolean
        ) {
            NotificationChannels.createAll(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val openUpdateIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(AppUpdateScheduler.EXTRA_TRIGGER_APP_UPDATE_INSTALL, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }

            val tapPendingIntent = PendingIntent.getActivity(
                context,
                UPDATE_NOTIFICATION_ID,
                openUpdateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = if (isApkReady) {
                "التحديث جاهز للتثبيت ($versionName) • alkarim"
            } else {
                "تحديث جديد متاح ($versionName) • alkarim"
            }
            val actionHint = if (isApkReady) {
                "تم تنزيل الإصدار $versionName تلقائياً — اضغط للتثبيت الآن"
            } else {
                "يتوفر الإصدار $versionName — اضغط للتنزيل والتثبيت"
            }
            val summary = buildString {
                append(actionHint)
                if (releaseNotes.isNotBlank()) {
                    append("\n")
                    append(releaseNotes)
                }
            }

            val notification = NotificationCompat.Builder(context, NotificationChannels.APP_UPDATES_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(actionHint)
                .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(tapPendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        }
    }
}
