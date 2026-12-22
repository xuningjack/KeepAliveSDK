package com.jack.keepalive.polling

import android.app.AlarmManager
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.os.SystemClock
import com.jack.keepalive.KeepAliveEngine
import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.config.IKeepAliveConfig
import com.jack.keepalive.config.KeepAliveConfig
import com.jack.keepalive.util.AppLifecycleMonitor
import com.jack.keepalive.util.BatteryOptimizationHelper
import com.jack.keepalive.util.KeepAliveMetrics
import com.jack.keepalive.util.PendingIntentCompatHelper
import com.jack.keepalive.util.ServiceForegroundHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.pow

/**
 * 现代多级自适应轮询调度器（线程安全）。
 * 架构特性：
 * 1. ConcurrentHashMap 管理全部调度任务，彻底消除 ConcurrentModificationException。
 * 2. L1 协程高精度节拍器 + L2 JobScheduler 弹性调度 + L3 AlarmManager 合规降级唤醒 三通道协同。
 * 3. Meta/ByteDance 风格前后台指数退避节流 + 50% 幂等去重时间窗，防止多通道并发重复触发。
 * 4. 所有 system_server Binder 调用经由 KeepAliveEngine 异步单线程隔离执行，防止主线程 ANR。
 */
object JobManager {

    private const val TAG = "JobManager"
    private const val MAX_DEADLINE_EXTRA_MILLIS = 30_000L
    private const val DEDUP_WINDOW_RATIO = 0.5

    internal data class ScheduledJobSpec(
        val jobId: Int,
        val requestedIntervalMillis: Long,
        @Volatile var consecutiveBgTicks: Int = 0,
        @Volatile var lastDispatchElapsedMillis: Long = 0L,
        @Volatile var coroutineJob: Job? = null
    )

    private val jobs = ConcurrentHashMap<Int, ScheduledJobSpec>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * 前后台自适应退避间隔数理计算函数（无副作用，可直接单元测试）：
     * - 前台：max(T_req, T_min_fg)
     * - 后台（开启自适应）：min(T_max_bg, max(T_req, T_min_bg) * beta^k)
     */
    @JvmStatic
    fun computeEffectiveIntervalMillis(
        requestedIntervalMillis: Long,
        isForeground: Boolean,
        consecutiveBgTicks: Int,
        config: IKeepAliveConfig = KeepAliveConfig(),
        adaptiveEnabled: Boolean = true
    ): Long {
        val safeRequested = requestedIntervalMillis.coerceAtLeast(1_000L)
        if (!adaptiveEnabled) {
            return safeRequested.coerceAtLeast(config.minForegroundIntervalMillis)
        }
        return if (isForeground) {
            safeRequested.coerceAtLeast(config.minForegroundIntervalMillis)
        } else {
            val baseBg = safeRequested.coerceAtLeast(config.minBackgroundIntervalMillis)
            val beta = config.backgroundBackoffMultiplier.coerceAtLeast(1.0)
            val exponent = consecutiveBgTicks.coerceAtLeast(0).coerceAtMost(20)
            val scaled = (baseBg.toDouble() * beta.pow(exponent.toDouble())).toLong()
            val bounded = if (scaled <= 0L) config.maxBackgroundIntervalMillis else scaled
            min(config.maxBackgroundIntervalMillis, bounded)
        }
    }

    /**
     * 判断本次通道唤醒是否通过去重幂等时间窗校验。
     */
    internal fun shouldDispatchTrigger(
        spec: ScheduledJobSpec,
        effectiveIntervalMillis: Long,
        nowElapsedMillis: Long
    ): Boolean {
        val last = spec.lastDispatchElapsedMillis
        if (last == 0L) {
            spec.lastDispatchElapsedMillis = nowElapsedMillis
            return true
        }
        val minGap = (effectiveIntervalMillis * DEDUP_WINDOW_RATIO).toLong().coerceAtLeast(1_000L)
        return if (nowElapsedMillis - last >= minGap) {
            spec.lastDispatchElapsedMillis = nowElapsedMillis
            true
        } else {
            false
        }
    }

    fun startScheduleJob(context: Context, jobId: Int, intervalMillis: Long) {
        KeepAliveLogger.i(TAG, "startScheduleJob id=$jobId, requestedInterval=$intervalMillis")
        if (jobId < 0 || intervalMillis <= 0L) {
            if (!KeepAliveLogger.isReleaseMode()) {
                throw IllegalArgumentException("Invalid jobId=$jobId or intervalMillis=$intervalMillis")
            }
            return
        }

        val appContext = context.applicationContext
        stopPollingByJobId(appContext, jobId)

        val spec = ScheduledJobSpec(
            jobId = jobId,
            requestedIntervalMillis = intervalMillis
        )
        jobs[jobId] = spec

        val strategy = KeepAliveLogger.getStrategy()
        if (strategy?.enableForegroundService == true) {
            val fgIntent = Intent(appContext, KeepAliveForegroundService::class.java).apply {
                action = KeepAliveForegroundService.ACTION_KEEP_ALIVE_PING
            }
            ServiceForegroundHelper.startForegroundServiceSafely(TAG, appContext, fgIntent)
        }

        scheduleAllChannels(appContext, spec)
    }

    fun stopPollingByJobId(context: Context, jobId: Int) {
        val appContext = context.applicationContext
        val removed = jobs.remove(jobId)
        removed?.coroutineJob?.cancel()
        stopJobServiceSchedule(appContext, jobId)
        stopAlarmSchedule(appContext, jobId)
    }

    fun stopScheduleAllJob(context: Context) {
        val appContext = context.applicationContext
        // 拷贝快照键列表，彻底杜绝 ConcurrentModificationException
        val snapshotIds = jobs.keys.toList()
        for (jobId in snapshotIds) {
            stopPollingByJobId(appContext, jobId)
        }
        if (KeepAliveLogger.getStrategy()?.enableJobSchedulerWakeUp == true) {
            PollingWakeUpJobService.stop(appContext)
        }
        KeepAliveLogger.i(TAG, "stopped all scheduled jobs (count=${snapshotIds.size})")
    }

    fun getActiveJobIds(): Set<Int> = jobs.keys.toSet()

    internal fun onForegroundChanged(context: Context, isForeground: Boolean) {
        val appContext = context.applicationContext
        for (spec in jobs.values) {
            if (isForeground) {
                spec.consecutiveBgTicks = 0
                // 回到前台立即恢复高精度协程节拍
                startCoroutineTicker(appContext, spec)
            }
        }
    }

    internal fun onChannelTriggered(context: Context, jobId: Int, fallbackIntervalMillis: Long, source: String) {
        val appContext = context.applicationContext
        val spec = jobs[jobId] ?: ScheduledJobSpec(
            jobId = jobId,
            requestedIntervalMillis = fallbackIntervalMillis.coerceAtLeast(5_000L)
        ).also { jobs.putIfAbsent(jobId, it) }

        val isForeground = AppLifecycleMonitor.isForeground()
        val config = KeepAliveLogger.getConfig() ?: KeepAliveConfig()
        val adaptive = KeepAliveLogger.getStrategy()?.enableAdaptiveThrottling ?: true
        val effectiveInterval = computeEffectiveIntervalMillis(
            requestedIntervalMillis = spec.requestedIntervalMillis,
            isForeground = isForeground,
            consecutiveBgTicks = spec.consecutiveBgTicks,
            config = config,
            adaptiveEnabled = adaptive
        )

        val nowElapsed = try {
            SystemClock.elapsedRealtime()
        } catch (_: Throwable) {
            System.currentTimeMillis()
        }

        if (!shouldDispatchTrigger(spec, effectiveInterval, nowElapsed)) {
            KeepAliveMetrics.recordDeduplicatedTrigger()
            return
        }

        if (!isForeground && adaptive) {
            spec.consecutiveBgTicks = (spec.consecutiveBgTicks + 1).coerceAtMost(20)
        } else if (isForeground) {
            spec.consecutiveBgTicks = 0
        }

        KeepAliveMetrics.recordPollingTrigger(source)
        KeepAliveLogger.dispatchPollingJob(jobId, effectiveInterval, source)

        // 链式续期系统级调度通道
        if (source != KeepAliveMetrics.SOURCE_COROUTINE) {
            scheduleSystemChannels(appContext, spec, effectiveInterval)
        }
    }

    private fun scheduleAllChannels(context: Context, spec: ScheduledJobSpec) {
        val config = KeepAliveLogger.getConfig() ?: KeepAliveConfig()
        val adaptive = KeepAliveLogger.getStrategy()?.enableAdaptiveThrottling ?: true
        val effectiveInterval = computeEffectiveIntervalMillis(
            requestedIntervalMillis = spec.requestedIntervalMillis,
            isForeground = AppLifecycleMonitor.isForeground(),
            consecutiveBgTicks = spec.consecutiveBgTicks,
            config = config,
            adaptiveEnabled = adaptive
        )
        startCoroutineTicker(context, spec)
        scheduleSystemChannels(context, spec, effectiveInterval)
    }

    private fun startCoroutineTicker(context: Context, spec: ScheduledJobSpec) {
        spec.coroutineJob?.cancel()
        spec.coroutineJob = scope.launch {
            while (isActive && jobs.containsKey(spec.jobId)) {
                val config = KeepAliveLogger.getConfig() ?: KeepAliveConfig()
                val adaptive = KeepAliveLogger.getStrategy()?.enableAdaptiveThrottling ?: true
                val waitMillis = computeEffectiveIntervalMillis(
                    requestedIntervalMillis = spec.requestedIntervalMillis,
                    isForeground = AppLifecycleMonitor.isForeground(),
                    consecutiveBgTicks = spec.consecutiveBgTicks,
                    config = config,
                    adaptiveEnabled = adaptive
                )
                delay(waitMillis)
                if (isActive && jobs.containsKey(spec.jobId)) {
                    onChannelTriggered(context, spec.jobId, spec.requestedIntervalMillis, KeepAliveMetrics.SOURCE_COROUTINE)
                }
            }
        }
    }

    private fun scheduleSystemChannels(context: Context, spec: ScheduledJobSpec, effectiveIntervalMillis: Long) {
        val strategy = KeepAliveLogger.getStrategy()
        if (strategy?.enableJobSchedulerWakeUp != false) {
            scheduleByJobService(context, spec.jobId, effectiveIntervalMillis)
        }
        if (strategy?.enableAlarmWakeUp != false) {
            scheduleByAlarm(context, spec.jobId, effectiveIntervalMillis)
        }
    }

    private fun scheduleByJobService(context: Context, jobId: Int, intervalMillis: Long) {
        KeepAliveEngine.instance.postIpcTask {
            try {
                val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                    ?: return@postIpcTask
                val builder = JobInfo.Builder(jobId, ComponentName(context, PollingJobService::class.java))
                    .setMinimumLatency(intervalMillis)
                    .setExtras(PersistableBundle().apply {
                        putLong(EXTRA_JOB_INTERVAL, intervalMillis)
                    })
                if (KeepAliveLogger.enablePollingJobDeadline()) {
                    builder.setOverrideDeadline(intervalMillis + MAX_DEADLINE_EXTRA_MILLIS)
                }
                jobScheduler.schedule(builder.build())
            } catch (t: Throwable) {
                KeepAliveMetrics.recordIpcError()
                KeepAliveLogger.e(TAG, t)
            }
        }
    }

    private fun stopJobServiceSchedule(context: Context, jobId: Int) {
        KeepAliveEngine.instance.postIpcTask {
            try {
                val jobScheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                jobScheduler?.cancel(jobId)
            } catch (t: Throwable) {
                KeepAliveMetrics.recordIpcError()
                KeepAliveLogger.e(TAG, t)
            }
        }
    }

    private fun scheduleByAlarm(context: Context, jobId: Int, intervalMillis: Long) {
        KeepAliveEngine.instance.postIpcTask {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@postIpcTask
                val pendingIntent = buildAlarmPendingIntent(context, jobId, intervalMillis)
                am.cancel(pendingIntent)

                val triggerAtMillis = SystemClock.elapsedRealtime() + intervalMillis
                val canExact = BatteryOptimizationHelper.canScheduleExactAlarms(context)
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && canExact -> {
                        am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                        // Android 12+/14+ 未授予精确闹钟权限时平滑降级为非精确 Doze 唤醒，杜绝 SecurityException
                        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                    else -> {
                        am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAtMillis, pendingIntent)
                    }
                }
            } catch (t: Throwable) {
                KeepAliveMetrics.recordIpcError()
                KeepAliveLogger.e(TAG, t)
            }
        }
    }

    private fun stopAlarmSchedule(context: Context, jobId: Int) {
        KeepAliveEngine.instance.postIpcTask {
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@postIpcTask
                am.cancel(buildAlarmPendingIntent(context, jobId, 0L))
            } catch (t: Throwable) {
                KeepAliveMetrics.recordIpcError()
                KeepAliveLogger.e(TAG, t)
            }
        }
    }

    private fun buildAlarmPendingIntent(context: Context, jobId: Int, intervalMillis: Long) =
        PendingIntentCompatHelper.getService(
            context,
            jobId,
            Intent(context, KeepAliveForegroundService::class.java).apply {
                action = KeepAliveForegroundService.ACTION_DO_ALARM_JOB
                putExtra(KeepAliveForegroundService.EXTRA_JOB_ID, jobId)
                putExtra(KeepAliveForegroundService.EXTRA_JOB_INTERVAL, intervalMillis)
            }
        )

    internal fun registerSpecForTest(jobId: Int, intervalMillis: Long) {
        jobs[jobId] = ScheduledJobSpec(jobId = jobId, requestedIntervalMillis = intervalMillis)
    }

    internal fun clearAllForTest() {
        val ids = jobs.keys.toList()
        for (id in ids) {
            jobs.remove(id)?.coroutineJob?.cancel()
        }
    }

    const val EXTRA_JOB_INTERVAL = "interval"
}
