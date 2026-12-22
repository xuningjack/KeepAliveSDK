package com.jack.keepalive.util

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.jack.keepalive.KeepAliveLogger
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 面向 Android 8.0 ~ Android 16 (API 26 ~ API 36) 的合规前台服务启动与晋升助手。
 * - API 31+ (Android 12+) 自动检测前台豁免窗口，后台请求不盲目强拉，避免 ForegroundServiceStartNotAllowedException
 * - API 34+ (Android 14+) 通过 ServiceCompat.startForeground 显式传入 FOREGROUND_SERVICE_TYPE_DATA_SYNC
 */
object ServiceForegroundHelper {

    private const val TAG = "ServiceForegroundHelper"
    const val FOREGROUND_SERVICE_NOTIFICATION_ID = 37201

    private val pendingForegroundStart = AtomicBoolean(false)

    fun hasPendingForegroundStart(): Boolean = pendingForegroundStart.get()

    fun clearPendingForegroundStart() {
        pendingForegroundStart.set(false)
    }

    /**
     * 安全启动前台服务。若当前处于 Android 12+ 后台限制态，自动挂起意图并返回 false，
     * 待应用回到前台时由 KeepAliveEngine 平滑补拉起。
     */
    fun startForegroundServiceSafely(
        starter: String,
        context: Context,
        serviceIntent: Intent
    ): Boolean {
        val appContext = context.applicationContext
        KeepAliveLogger.i(TAG, "$starter startForegroundServiceSafely (API=${Build.VERSION.SDK_INT})")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val allowedByForeground = AppLifecycleMonitor.isForeground()
            val allowedByBatteryWhitelist =
                BatteryOptimizationHelper.isIgnoringBatteryOptimizations(appContext)
            if (!allowedByForeground && !allowedByBatteryWhitelist) {
                pendingForegroundStart.set(true)
                KeepAliveMetrics.recordFgsDeferred()
                KeepAliveLogger.i(
                    TAG,
                    "$starter defer FGS start on API ${Build.VERSION.SDK_INT}: app in background without battery exemption"
                )
                return false
            }
        }

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(appContext, serviceIntent)
            } else {
                appContext.startService(serviceIntent)
            }
            pendingForegroundStart.set(false)
            KeepAliveMetrics.recordFgsStart()
            true
        } catch (t: Throwable) {
            KeepAliveMetrics.recordIpcError()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isFgsNotAllowedException(t)) {
                pendingForegroundStart.set(true)
                KeepAliveMetrics.recordFgsDeferred()
                KeepAliveLogger.i(TAG, "$starter caught ForegroundServiceStartNotAllowedException, deferred safely")
            } else {
                KeepAliveLogger.e(TAG, t)
            }
            false
        }
    }

    /**
     * 将 Service 晋升为合规前台服务（适配 API 34+ foregroundServiceType）。
     */
    fun promoteToForeground(
        starter: String,
        service: Service,
        notificationId: Int = FOREGROUND_SERVICE_NOTIFICATION_ID,
        channelId: String = NotificationChannelHelper.CHANNEL_ID_POLL,
        customNotification: Notification? = null
    ) {
        val safeNotificationId = if (notificationId <= 0) FOREGROUND_SERVICE_NOTIFICATION_ID else notificationId
        try {
            val appContext = service.applicationContext
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            NotificationChannelHelper.createNotificationChannel(appContext, manager, channelId)

            val notification = customNotification ?: buildDefaultNotification(service, channelId)
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(service, safeNotificationId, notification, fgsType)
            KeepAliveLogger.i(TAG, "$starter promoteToForeground success (id=$safeNotificationId, type=$fgsType)")
        } catch (t: Throwable) {
            KeepAliveMetrics.recordIpcError()
            KeepAliveLogger.e(TAG, t)
        }
    }

    fun buildDefaultNotification(context: Context, channelId: String): Notification {
        val appContext = context.applicationContext
        val pendingIntent = PendingIntentCompatHelper.getActivity(
            appContext,
            0,
            BatteryOptimizationHelper.createAppDetailsSettingsIntent(appContext)
        )
        val title = KeepAliveLogger.getAppNotificationTitle().ifEmpty { "KeepAlive" }
        val content = KeepAliveLogger.getAppNotificationContent().ifEmpty { "后台保活服务运行中" }
        val smallIcon = appContext.applicationInfo.icon.takeIf { it != 0 }
            ?: android.R.drawable.stat_notify_sync

        return NotificationCompat.Builder(appContext, channelId)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(smallIcon)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun isFgsNotAllowedException(throwable: Throwable): Boolean {
        return throwable is ForegroundServiceStartNotAllowedException
    }
}
