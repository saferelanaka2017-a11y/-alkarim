package com.example.ui.components

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOnTotalSilence
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.alarm.PrayerAlarmScheduler

data class DevicePermissionsStatus(
    val hasNotifications: Boolean,
    val hasExactAlarms: Boolean,
    val hasFullScreenIntent: Boolean,
    val hasBatteryExemption: Boolean,
    val hasLocation: Boolean,
    val hasDndAccess: Boolean
) {
    val allEssentialNotificationsGranted: Boolean
        get() = hasNotifications && hasExactAlarms && hasFullScreenIntent && hasBatteryExemption

    val grantedEssentialCount: Int
        get() = listOf(hasNotifications, hasExactAlarms, hasFullScreenIntent, hasBatteryExemption).count { it }
}

object NotificationPermissionsHelper {

    fun evaluate(context: Context): DevicePermissionsStatus {
        val runtimeNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val notificationsEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)

        val exactAlarms = PrayerAlarmScheduler.canScheduleExactAlarms(context)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val fullScreenIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { notificationManager?.canUseFullScreenIntent() ?: true }.getOrDefault(true)
        } else {
            true
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryExempt = runCatching {
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        }.getOrDefault(true)

        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val dndGranted = runCatching {
            notificationManager?.isNotificationPolicyAccessGranted ?: false
        }.getOrDefault(false)

        return DevicePermissionsStatus(
            hasNotifications = runtimeNotifGranted && notificationsEnabled,
            hasExactAlarms = exactAlarms,
            hasFullScreenIntent = fullScreenIntent,
            hasBatteryExemption = batteryExempt,
            hasLocation = hasFine || hasCoarse,
            hasDndAccess = dndGranted
        )
    }

    fun missingStartupRuntimePermissions(context: Context): Array<String> {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                list.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            list.add(Manifest.permission.ACCESS_COARSE_LOCATION)
            list.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return list.toTypedArray()
    }

    fun openNotificationSettings(context: Context) {
        val opened = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (!opened) openAppDetailsSettings(context)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
            if (opened) return
        }
        openAppDetailsSettings(context)
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
            if (opened) return
        }
        openNotificationSettings(context)
    }

    fun openBatteryOptimizationPrompt(context: Context) {
        val directOpened = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (!directOpened) {
            val listOpened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
            if (!listOpened) openAppDetailsSettings(context)
        }
    }

    fun openDndPolicySettings(context: Context) {
        val opened = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        }.getOrDefault(false)
        if (!opened) openAppDetailsSettings(context)
    }

    fun openAppDetailsSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationPermissionsSheet(
    onRequestRuntimeNotifications: () -> Unit,
    onRequestLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember { mutableStateOf(NotificationPermissionsHelper.evaluate(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                status = NotificationPermissionsHelper.evaluate(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("permissions_wizard_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = if (status.allEssentialNotificationsGranted) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "صلاحيات تشغيل الإشعارات والتنبيهات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (status.allEssentialNotificationsGranted) {
                            "جميع الصلاحيات الأساسية مُفعّلة — ستعمل إشعارات الأذان والأذكار بدون مشاكل"
                        } else {
                            "فعّل هذه الصلاحيات (${status.grantedEssentialCount}/٤) لضمان وصول الأذان والأذكار في وقتها دائماً"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.allEssentialNotificationsGranted) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("permissions_wizard_summary")
                    )
                }
            }

            PermissionItemRow(
                icon = Icons.Default.NotificationsActive,
                title = "إذن إرسال الإشعارات",
                subtitle = "لعرض تنبيهات الأذان والأذكار والتسبيح وتذكير الفجر على الهاتف",
                isGranted = status.hasNotifications,
                rowTag = "perm_row_notifications",
                buttonTag = "perm_enable_notifications_btn",
                onEnable = {
                    val runtimeNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    } else true
                    if (!runtimeNotifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        onRequestRuntimeNotifications()
                    } else {
                        NotificationPermissionsHelper.openNotificationSettings(context)
                    }
                }
            )

            PermissionItemRow(
                icon = Icons.Default.AlarmOn,
                title = "إذن المنبّه الدقيق",
                subtitle = "لضبط مواعيد الأذان بالثانية الدقيقة حتى عند إغلاق التطبيق",
                isGranted = status.hasExactAlarms,
                rowTag = "perm_row_exact_alarm",
                buttonTag = "perm_enable_exact_alarm_btn",
                onEnable = { NotificationPermissionsHelper.openExactAlarmSettings(context) }
            )

            PermissionItemRow(
                icon = Icons.Default.PhoneLocked,
                title = "الظهور على شاشة القفل للأذان",
                subtitle = "لإظهار شاشة الأذان والتنبيه الفوري حتى والهاتف مقفول",
                isGranted = status.hasFullScreenIntent,
                rowTag = "perm_row_lockscreen",
                buttonTag = "perm_enable_lockscreen_btn",
                onEnable = { NotificationPermissionsHelper.openFullScreenIntentSettings(context) }
            )

            PermissionItemRow(
                icon = Icons.Default.BatteryChargingFull,
                title = "استثناء توفير البطارية",
                subtitle = "يمنع نظام الهاتف من إيقاف تنبيهات الأذان والأذكار في الخلفية",
                isGranted = status.hasBatteryExemption,
                rowTag = "perm_row_battery",
                buttonTag = "perm_enable_battery_btn",
                onEnable = { NotificationPermissionsHelper.openBatteryOptimizationPrompt(context) }
            )

            PermissionItemRow(
                icon = Icons.Default.LocationOn,
                title = "إذن الموقع الجغرافي (GPS)",
                subtitle = "لتحديد مدينتك ومواقيت الصلاة واتجاه القبلة تلقائياً (اختياري)",
                isGranted = status.hasLocation,
                rowTag = "perm_row_location",
                buttonTag = "perm_enable_location_btn",
                onEnable = onRequestLocation
            )

            PermissionItemRow(
                icon = Icons.Default.DoNotDisturbOnTotalSilence,
                title = "إذن عدم الإزعاج لصامت الصلاة",
                subtitle = "يُفعل وضع الصامت تلقائياً وقت الصلاة ثم يعيد الصوت بعد الانتهاء (اختياري)",
                isGranted = status.hasDndAccess,
                rowTag = "perm_row_dnd",
                buttonTag = "perm_enable_dnd_btn",
                onEnable = { NotificationPermissionsHelper.openDndPolicySettings(context) }
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (!status.allEssentialNotificationsGranted) {
                Button(
                    onClick = {
                        when {
                            !status.hasNotifications -> {
                                val runtimeNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                } else true
                                if (!runtimeNotifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    onRequestRuntimeNotifications()
                                } else {
                                    NotificationPermissionsHelper.openNotificationSettings(context)
                                }
                            }
                            !status.hasExactAlarms -> NotificationPermissionsHelper.openExactAlarmSettings(context)
                            !status.hasFullScreenIntent -> NotificationPermissionsHelper.openFullScreenIntentSettings(context)
                            !status.hasBatteryExemption -> NotificationPermissionsHelper.openBatteryOptimizationPrompt(context)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("perm_activate_next_btn")
                ) {
                    Text(
                        text = "تفعيل الصلاحية المطلوبة التالية",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { status = NotificationPermissionsHelper.evaluate(context) },
                    modifier = Modifier.testTag("perm_refresh_btn")
                ) {
                    Text("تحديث الحالة")
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("perm_done_btn")
                ) {
                    Text(if (status.allEssentialNotificationsGranted) "تم" else "لاحقاً")
                }
            }
        }
    }
}

@Composable
private fun PermissionItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    rowTag: String,
    buttonTag: String,
    onEnable: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGranted) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isGranted) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(rowTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isGranted) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "مُفعّل",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "مُفعّل",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            } else {
                FilledTonalButton(
                    onClick = onEnable,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(buttonTag)
                ) {
                    Text("تفعيل")
                }
            }
        }
    }
}
