package com.jack.keepalive.demo

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import com.jack.keepalive.KeepAlive
import com.jack.keepalive.channel.ILongLinkClient
import com.jack.keepalive.config.IKeepAliveCallback
import com.jack.keepalive.config.KeepAliveConfig
import com.jack.keepalive.config.KeepAliveStrategy
import com.jack.keepalive.location.SystemLocationProvider
import com.jack.keepalive.util.NotificationChannelHelper
import com.jack.keepalive.util.PendingIntentCompatHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : AppCompatActivity() {

    private lateinit var tvDeviceStatus: TextView
    private lateinit var tvMetrics: TextView
    private lateinit var tvLogs: TextView

    private val logLines = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val demoLongLinkClient = DemoLongLinkClient { msg -> appendLog("LongLink", msg) }
    private var longLinkAttached = false

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        appendLog(TAG, "POST_NOTIFICATIONS 授权结果: $granted")
        refreshDashboard()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvDeviceStatus = findViewById(R.id.tv_device_status)
        tvMetrics = findViewById(R.id.tv_metrics)
        tvLogs = findViewById(R.id.tv_logs)

        initKeepAliveSdk()
        bindActions()
        refreshDashboard()
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun initKeepAliveSdk() {
        val appName = getString(R.string.app_name)
        val config = KeepAliveConfig(
            notificationTitle = appName,
            notificationContent = "$appName 后台合规保活运行中",
            isReleaseMode = true,
            enablePollingJobDeadline = true,
            minForegroundIntervalMillis = 5_000L,
            minBackgroundIntervalMillis = 15_000L,
            backgroundBackoffMultiplier = 1.5,
            maxBackgroundIntervalMillis = 15 * 60 * 1_000L,
            foregroundNotificationProvider = { ctx -> buildCustomForegroundNotification(ctx, appName) }
        )

        val strategy = KeepAliveStrategy(
            enableForegroundService = true,
            enableJobSchedulerWakeUp = true,
            enableAlarmWakeUp = true,
            enableAdaptiveThrottling = true,
            enableOnePixelActivityOnLegacyOs = true,
            enableLocationKeepAlive = false,
            locationProvider = SystemLocationProvider()
        )

        KeepAlive.init(
            context = this,
            config = config,
            callback = object : IKeepAliveCallback {
                override fun onLogInfo(tag: String, message: String) {
                    Log.i(tag, message)
                    appendLog(tag, message)
                }

                override fun onLogError(tag: String, throwable: Throwable) {
                    Log.e(tag, throwable.message ?: "error", throwable)
                    appendLog(tag, "ERR: ${throwable.message}")
                }

                override fun onInitSuccess() {
                    appendLog(TAG, "KeepAlive SDK 初始化完成")
                    runOnUiThread { refreshDashboard() }
                }

                override fun onPollingJob(jobId: Int, intervalMillis: Long, triggerSource: String) {
                    appendLog("Polling", "jobId=$jobId, interval=${intervalMillis}ms, src=$triggerSource")
                    if (longLinkAttached) {
                        KeepAlive.getLongLinkManager().sendHeartbeatIfConnected()
                    }
                    runOnUiThread { refreshDashboard() }
                }

                override fun onForegroundServiceTimeout(fgsType: Int) {
                    appendLog("FGS", "收到系统 onTimeout(type=$fgsType)，已平滑移交 JobScheduler")
                    runOnUiThread { refreshDashboard() }
                }
            },
            strategy = strategy
        )

        attachDemoLongLink()
    }

    private fun bindActions() {
        findViewById<Button>(R.id.btn_start_jobs).setOnClickListener {
            KeepAlive.start(this, JOB_ID_PRIMARY, 5_000L)
            KeepAlive.start(this, JOB_ID_SECONDARY, 8_000L)
            appendLog(TAG, "已启动双路轮询任务: #$JOB_ID_PRIMARY (5s) & #$JOB_ID_SECONDARY (8s)")
            refreshDashboard()
        }

        findViewById<Button>(R.id.btn_stop_jobs).setOnClickListener {
            KeepAlive.stopAll(this)
            appendLog(TAG, "已停止全部轮询任务")
            refreshDashboard()
        }

        findViewById<Button>(R.id.btn_request_notify).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                appendLog(TAG, "当前系统 API ${Build.VERSION.SDK_INT} < 33，默认拥有通知权限")
            }
        }

        findViewById<Button>(R.id.btn_battery_settings).setOnClickListener {
            try {
                startActivity(KeepAlive.createIgnoreBatteryOptimizationIntent(this))
            } catch (t: Throwable) {
                appendLog(TAG, "打开电池设置页失败: ${t.message}")
            }
        }

        findViewById<Button>(R.id.btn_toggle_longlink).setOnClickListener {
            if (longLinkAttached) {
                KeepAlive.getLongLinkManager().detachClient()
                longLinkAttached = false
                appendLog(TAG, "已卸载演示长连接 SPI")
            } else {
                attachDemoLongLink()
            }
            refreshDashboard()
        }

        findViewById<Button>(R.id.btn_refresh_status).setOnClickListener {
            refreshDashboard()
        }
    }

    private fun attachDemoLongLink() {
        KeepAlive.registerLongLinkClient(demoLongLinkClient)
        longLinkAttached = true
        appendLog(TAG, "已挂载演示长连接 SPI (ILongLinkClient)")
    }

    private fun buildCustomForegroundNotification(context: Context, appName: String): Notification? {
        return try {
            val contentIntent = PendingIntentCompatHelper.getActivity(
                context,
                1000,
                Intent(context, MainActivity::class.java)
            )
            NotificationCompat.Builder(context, NotificationChannelHelper.CHANNEL_ID_POLL)
                .setSmallIcon(context.applicationInfo.icon)
                .setContentTitle(appName)
                .setContentText("$appName 后台合规调度运行中")
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        } catch (t: Throwable) {
            Log.e(TAG, "buildCustomForegroundNotification error", t)
            null
        }
    }

    private fun refreshDashboard() {
        val strategy = KeepAlive.getStrategy()
        val onePixelState = if (strategy?.isOnePixelEffectiveOnCurrentDevice() == true) {
            "启用 (API < 29)"
        } else {
            "已自动熔断禁用 (API ${Build.VERSION.SDK_INT} 合规)"
        }

        tvDeviceStatus.text = buildString {
            appendLine("设备系统: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("应用状态: ${if (KeepAlive.isAppForeground()) "前台 (FOREGROUND)" else "后台 (BACKGROUND)"}")
            appendLine("活跃任务: ${KeepAlive.getActiveJobIds().ifEmpty { "无" }}")
            appendLine("通知权限 (API 33+): ${if (KeepAlive.hasPostNotificationsPermission(this@MainActivity)) "已授予" else "未授予"}")
            appendLine("精确闹钟 (API 31+): ${if (KeepAlive.canScheduleExactAlarms(this@MainActivity)) "已授予" else "自动降级非精确"}")
            appendLine("电池优化白名单: ${if (KeepAlive.isIgnoringBatteryOptimizations(this@MainActivity)) "已豁免" else "受 Doze 约束"}")
            appendLine("1像素保活策略: $onePixelState")
            append("长连接 SPI: ${KeepAlive.getLongLinkManager().getDiagnosisInfo()}")
        }

        val m = KeepAlive.getMetricsSnapshot()
        tvMetrics.text = buildString {
            appendLine("调度总触发: ${m.totalPollingTriggers} (去重过滤: ${m.deduplicatedTriggers})")
            appendLine("通道分布: Coroutine=${m.coroutineTriggers} | JobScheduler=${m.jobSchedulerTriggers} | Alarm=${m.alarmTriggers}")
            append("FGS 指标: 启动=${m.foregroundServiceStarts} | 后台延迟=${m.foregroundServiceDeferred} | 超时移交=${m.foregroundServiceTimeouts} | IPC拦截=${m.ipcErrorsIntercepted}")
        }
    }

    private fun appendLog(tag: String, message: String) {
        val line = "${timeFormat.format(Date())} [$tag] $message"
        runOnUiThread {
            if (logLines.size >= MAX_LOG_LINES) {
                logLines.removeFirst()
            }
            logLines.addLast(line)
            tvLogs.text = logLines.joinToString("\n")
        }
    }

    private class DemoLongLinkClient(
        private val logger: (String) -> Unit
    ) : ILongLinkClient {
        private val connected = AtomicBoolean(false)
        private val foreground = AtomicBoolean(true)
        private val heartbeatCount = AtomicInteger(0)

        override fun connect() {
            connected.set(true)
            logger("connect() -> CONNECTED")
        }

        override fun disconnect() {
            connected.set(false)
            logger("disconnect() -> DISCONNECTED")
        }

        override fun onAppForegroundChanged(isForeground: Boolean) {
            foreground.set(isForeground)
            logger("mode=${if (isForeground) "ACTIVE_FG" else "LOW_POWER_BG"}")
        }

        override fun sendHeartbeat(): Boolean {
            if (!connected.get()) return false
            val seq = heartbeatCount.incrementAndGet()
            logger("heartbeat #$seq sent")
            return true
        }

        override fun isConnected(): Boolean = connected.get()

        override fun getDiagnosisInfo(): String {
            return if (connected.get()) {
                "CONNECTED (${if (foreground.get()) "FG" else "BG"}, hb=${heartbeatCount.get()})"
            } else {
                "DISCONNECTED"
            }
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val JOB_ID_PRIMARY = 0
        private const val JOB_ID_SECONDARY = 1
        private const val MAX_LOG_LINES = 60
    }
}
