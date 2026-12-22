package com.jack.keepalive.polling

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.location.ILocationKeepAliveProvider
import com.jack.keepalive.util.AppLifecycleMonitor
import com.jack.keepalive.util.KeepAliveMetrics
import com.jack.keepalive.util.NotificationChannelHelper
import com.jack.keepalive.util.ServiceForegroundHelper

/**
 * 现代合规 dataSync 前台保活服务（兼容 Android 5.0 ~ Android 16 / API 21 ~ API 36）。
 * 核心特性：
 * - Android 14+ (API 34+) 使用 ServiceCompat.startForeground 显式声明 FOREGROUND_SERVICE_TYPE_DATA_SYNC
 * - Android 15/16+ (API 35/36) 显式重写 onTimeout(startId, fgsType)，在 6 小时配额耗尽前主动安全停机并移交 JobScheduler 续接
 * - 支持可插拔 ILocationKeepAliveProvider SPI，彻底剥离闭源定位依赖
 */
class KeepAliveForegroundService : Service() {

    private var locationProvider: ILocationKeepAliveProvider? = null

    override fun onCreate() {
        super.onCreate()
        promoteForeground()

        val strategy = KeepAliveLogger.getStrategy()
        if (strategy?.enableJobSchedulerWakeUp == true) {
            PollingWakeUpJobService.start(applicationContext)
        }
        if (strategy?.enableLocationKeepAlive == true) {
            locationProvider = strategy.locationProvider
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteForeground()
        syncLocationKeepAliveState()

        val action = intent?.action
        KeepAliveLogger.i(TAG, "onStartCommand action=$action")
        when (action) {
            ACTION_SCHEDULE_JOB -> {
                val jobId = intent.getIntExtra(EXTRA_JOB_ID, -1)
                val intervalMillis = intent.getLongExtra(EXTRA_JOB_INTERVAL, -1L)
                if (jobId >= 0 && intervalMillis > 0L) {
                    JobManager.startScheduleJob(applicationContext, jobId, intervalMillis)
                }
            }

            ACTION_DO_ALARM_JOB -> {
                val jobId = intent.getIntExtra(EXTRA_JOB_ID, -1)
                val intervalMillis = intent.getLongExtra(EXTRA_JOB_INTERVAL, -1L)
                if (jobId >= 0) {
                    JobManager.onChannelTriggered(
                        context = applicationContext,
                        jobId = jobId,
                        fallbackIntervalMillis = intervalMillis,
                        source = KeepAliveMetrics.SOURCE_ALARM
                    )
                }
            }
        }
        return START_STICKY
    }

    /**
     * Android 14 (API 34) shortService 超时回调兜底。
     */
    override fun onTimeout(startId: Int) {
        handleForegroundTimeout(startId, 0)
    }

    /**
     * Android 15/16 (API 35/36) dataSync 6 小时配额超时回调：
     * 必须在数秒内主动 stopSelf，否则系统将抛出 RemoteServiceException 强杀进程。
     */
    override fun onTimeout(startId: Int, fgsType: Int) {
        handleForegroundTimeout(startId, fgsType)
    }

    private fun handleForegroundTimeout(startId: Int, fgsType: Int) {
        KeepAliveMetrics.recordFgsTimeout()
        KeepAliveLogger.i(TAG, "FGS onTimeout(startId=$startId, fgsType=$fgsType), handing off to JobScheduler")
        KeepAliveLogger.onForegroundServiceTimeout(fgsType)
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
    }

    private fun promoteForeground() {
        val customNotification = try {
            KeepAliveLogger.getConfig()?.getForegroundNotification(applicationContext)
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
            null
        }
        ServiceForegroundHelper.promoteToForeground(
            starter = TAG,
            service = this,
            notificationId = ServiceForegroundHelper.FOREGROUND_SERVICE_NOTIFICATION_ID,
            channelId = NotificationChannelHelper.CHANNEL_ID_POLL,
            customNotification = customNotification
        )
    }

    private fun syncLocationKeepAliveState() {
        val provider = locationProvider ?: return
        val enabled = KeepAliveLogger.getStrategy()?.enableLocationKeepAlive == true
        if (!enabled) {
            if (provider.isRunning()) provider.stopLocationUpdates()
            return
        }
        if (AppLifecycleMonitor.isForeground()) {
            if (provider.isRunning()) provider.stopLocationUpdates()
        } else {
            if (!provider.isRunning()) {
                provider.startLocationUpdates(applicationContext, LOCATION_INTERVAL_MILLIS) { location ->
                    KeepAliveLogger.i(TAG, "location keepalive tick: (${location.latitude}, ${location.longitude})")
                }
            }
        }
    }

    override fun onDestroy() {
        KeepAliveLogger.i(TAG, "onDestroy")
        try {
            locationProvider?.stopLocationUpdates()
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "KeepAliveForegroundService"
        private const val LOCATION_INTERVAL_MILLIS = 180_000L

        const val ACTION_SCHEDULE_JOB = "com.jack.keepalive.action.SCHEDULE_JOB"
        const val ACTION_DO_ALARM_JOB = "com.jack.keepalive.action.DO_ALARM_JOB"
        const val ACTION_KEEP_ALIVE_PING = "com.jack.keepalive.action.KEEP_ALIVE_PING"

        const val EXTRA_JOB_ID = "job_id"
        const val EXTRA_JOB_INTERVAL = "job_interval"
    }
}
