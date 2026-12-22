package com.jack.keepalive.polling

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.jack.keepalive.KeepAliveEngine
import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.util.KeepAliveMetrics
import com.jack.keepalive.util.ServiceForegroundHelper

/**
 * 系统级进程唤醒守护 JobService（API 21+）。
 * 严格遵循 Android 12+/14+ 合规准则：
 * - 不在 JobService 内部调用 startForeground
 * - 唤醒后通过 ServiceForegroundHelper.startForegroundServiceSafely 检查前台豁免态，绝不触发 ForegroundServiceStartNotAllowedException
 */
class PollingWakeUpJobService : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        KeepAliveLogger.i(TAG, "onStartJob: wake up guard triggered")
        if (KeepAliveLogger.getStrategy()?.enableForegroundService == true) {
            val intent = Intent(this, KeepAliveForegroundService::class.java).apply {
                action = KeepAliveForegroundService.ACTION_KEEP_ALIVE_PING
            }
            ServiceForegroundHelper.startForegroundServiceSafely(TAG, this, intent)
        }
        try {
            val needsReschedule = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
            jobFinished(params, needsReschedule)
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    companion object {
        private const val TAG = "PollingWakeUpJobService"
        private const val WAKEUP_JOB_ID = 10200
        private const val DEFAULT_PERIODIC_MILLIS = 15 * 60 * 1_000L

        fun start(context: Context?) {
            val appContext = context?.applicationContext ?: return
            KeepAliveEngine.instance.postIpcTask {
                try {
                    val js = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                        ?: return@postIpcTask
                    js.cancel(WAKEUP_JOB_ID)
                    val builder = JobInfo.Builder(
                        WAKEUP_JOB_ID,
                        ComponentName(appContext, PollingWakeUpJobService::class.java)
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        builder.setMinimumLatency(DEFAULT_PERIODIC_MILLIS)
                        builder.setOverrideDeadline(DEFAULT_PERIODIC_MILLIS + 60_000L)
                        builder.setBackoffCriteria(
                            JobInfo.DEFAULT_INITIAL_BACKOFF_MILLIS,
                            JobInfo.BACKOFF_POLICY_EXPONENTIAL
                        )
                    } else {
                        builder.setPeriodic(DEFAULT_PERIODIC_MILLIS)
                    }
                    val result = js.schedule(builder.build())
                    if (result <= 0) {
                        KeepAliveLogger.i(TAG, "schedule PollingWakeUpJobService failed, code=$result")
                    }
                } catch (t: Throwable) {
                    KeepAliveMetrics.recordIpcError()
                    KeepAliveLogger.e(TAG, t)
                }
            }
        }

        fun stop(context: Context?) {
            val appContext = context?.applicationContext ?: return
            KeepAliveEngine.instance.postIpcTask {
                try {
                    val js = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                    js?.cancel(WAKEUP_JOB_ID)
                } catch (t: Throwable) {
                    KeepAliveMetrics.recordIpcError()
                    KeepAliveLogger.e(TAG, t)
                }
            }
        }
    }
}
