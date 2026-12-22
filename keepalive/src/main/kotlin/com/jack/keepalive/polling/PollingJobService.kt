package com.jack.keepalive.polling

import android.app.job.JobParameters
import android.app.job.JobService
import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.util.KeepAliveMetrics

/**
 * 系统 JobScheduler 轮询作业服务。
 * 严格遵守 Android 14+ 规范：系统绑定型 JobService 绝不调用 startForeground()。
 */
class PollingJobService : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        val jobId = params.jobId
        val intervalMillis = try {
            params.extras.getLong(JobManager.EXTRA_JOB_INTERVAL, 0L)
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
            0L
        }
        KeepAliveLogger.i(TAG, "onStartJob id=$jobId, interval=$intervalMillis")
        JobManager.onChannelTriggered(
            context = applicationContext,
            jobId = jobId,
            fallbackIntervalMillis = intervalMillis,
            source = KeepAliveMetrics.SOURCE_JOB_SCHEDULER
        )
        return false
    }

    override fun onStopJob(params: JobParameters): Boolean {
        KeepAliveLogger.i(TAG, "onStopJob id=${params.jobId}")
        return false
    }

    companion object {
        private const val TAG = "PollingJobService"
    }
}
