package com.jack.keepalive.util

import java.util.concurrent.atomic.AtomicLong

/**
 * 线程安全的保活健康度与调度遥测指标中心。
 */
object KeepAliveMetrics {

    data class MetricsSnapshot(
        val initTimestampMillis: Long,
        val totalPollingTriggers: Long,
        val coroutineTriggers: Long,
        val jobSchedulerTriggers: Long,
        val alarmTriggers: Long,
        val deduplicatedTriggers: Long,
        val foregroundServiceStarts: Long,
        val foregroundServiceDeferred: Long,
        val foregroundServiceTimeouts: Long,
        val ipcErrorsIntercepted: Long
    )

    private val initTimestamp = AtomicLong(0L)
    private val totalPollingTriggers = AtomicLong(0L)
    private val coroutineTriggers = AtomicLong(0L)
    private val jobSchedulerTriggers = AtomicLong(0L)
    private val alarmTriggers = AtomicLong(0L)
    private val deduplicatedTriggers = AtomicLong(0L)
    private val foregroundServiceStarts = AtomicLong(0L)
    private val foregroundServiceDeferred = AtomicLong(0L)
    private val foregroundServiceTimeouts = AtomicLong(0L)
    private val ipcErrorsIntercepted = AtomicLong(0L)

    fun markInitialized(nowMillis: Long = System.currentTimeMillis()) {
        initTimestamp.compareAndSet(0L, nowMillis)
    }

    fun recordPollingTrigger(source: String) {
        totalPollingTriggers.incrementAndGet()
        when (source) {
            SOURCE_COROUTINE -> coroutineTriggers.incrementAndGet()
            SOURCE_JOB_SCHEDULER -> jobSchedulerTriggers.incrementAndGet()
            SOURCE_ALARM -> alarmTriggers.incrementAndGet()
        }
    }

    fun recordDeduplicatedTrigger() {
        deduplicatedTriggers.incrementAndGet()
    }

    fun recordFgsStart() {
        foregroundServiceStarts.incrementAndGet()
    }

    fun recordFgsDeferred() {
        foregroundServiceDeferred.incrementAndGet()
    }

    fun recordFgsTimeout() {
        foregroundServiceTimeouts.incrementAndGet()
    }

    fun recordIpcError() {
        ipcErrorsIntercepted.incrementAndGet()
    }

    fun snapshot(): MetricsSnapshot {
        return MetricsSnapshot(
            initTimestampMillis = initTimestamp.get(),
            totalPollingTriggers = totalPollingTriggers.get(),
            coroutineTriggers = coroutineTriggers.get(),
            jobSchedulerTriggers = jobSchedulerTriggers.get(),
            alarmTriggers = alarmTriggers.get(),
            deduplicatedTriggers = deduplicatedTriggers.get(),
            foregroundServiceStarts = foregroundServiceStarts.get(),
            foregroundServiceDeferred = foregroundServiceDeferred.get(),
            foregroundServiceTimeouts = foregroundServiceTimeouts.get(),
            ipcErrorsIntercepted = ipcErrorsIntercepted.get()
        )
    }

    fun reset() {
        initTimestamp.set(0L)
        totalPollingTriggers.set(0L)
        coroutineTriggers.set(0L)
        jobSchedulerTriggers.set(0L)
        alarmTriggers.set(0L)
        deduplicatedTriggers.set(0L)
        foregroundServiceStarts.set(0L)
        foregroundServiceDeferred.set(0L)
        foregroundServiceTimeouts.set(0L)
        ipcErrorsIntercepted.set(0L)
    }

    const val SOURCE_COROUTINE = "COROUTINE"
    const val SOURCE_JOB_SCHEDULER = "JOB_SCHEDULER"
    const val SOURCE_ALARM = "ALARM"
    const val SOURCE_FOREGROUND_SERVICE = "FOREGROUND_SERVICE"
}
