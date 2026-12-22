package com.jack.keepalive

import com.jack.keepalive.channel.ILongLinkClient
import com.jack.keepalive.channel.LongLinkChannelManager
import com.jack.keepalive.config.KeepAliveConfig
import com.jack.keepalive.config.KeepAliveStrategy
import com.jack.keepalive.polling.JobManager
import com.jack.keepalive.util.KeepAliveMetrics
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * KeepAliveSDK 核心数理模型、并发安全性、API 分层裁剪与长连接 SPI 单元测试。
 */
class KeepAliveArchitectureTest {

    @Before
    fun setUp() {
        KeepAliveMetrics.reset()
        JobManager.clearAllForTest()
        LongLinkChannelManager.instance.clearAllSubscriptions()
        LongLinkChannelManager.instance.detachClient()
    }

    @After
    fun tearDown() {
        JobManager.clearAllForTest()
        LongLinkChannelManager.instance.clearAllSubscriptions()
        LongLinkChannelManager.instance.detachClient()
    }

    @Test
    fun testAdaptiveBackoffIntervalModel() {
        val config = KeepAliveConfig(
            minForegroundIntervalMillis = 5_000L,
            minBackgroundIntervalMillis = 15_000L,
            backgroundBackoffMultiplier = 2.0,
            maxBackgroundIntervalMillis = 120_000L
        )

        // 前台：遵循 max(T_req, T_min_fg)，不退避
        assertEquals(
            5_000L,
            JobManager.computeEffectiveIntervalMillis(3_000L, isForeground = true, consecutiveBgTicks = 5, config = config)
        )
        assertEquals(
            8_000L,
            JobManager.computeEffectiveIntervalMillis(8_000L, isForeground = true, consecutiveBgTicks = 5, config = config)
        )

        // 后台：指数退避并严格收敛至上界 maxBackgroundIntervalMillis
        assertEquals(
            15_000L,
            JobManager.computeEffectiveIntervalMillis(5_000L, isForeground = false, consecutiveBgTicks = 0, config = config)
        )
        assertEquals(
            30_000L,
            JobManager.computeEffectiveIntervalMillis(5_000L, isForeground = false, consecutiveBgTicks = 1, config = config)
        )
        assertEquals(
            60_000L,
            JobManager.computeEffectiveIntervalMillis(5_000L, isForeground = false, consecutiveBgTicks = 2, config = config)
        )
        assertEquals(
            120_000L,
            JobManager.computeEffectiveIntervalMillis(5_000L, isForeground = false, consecutiveBgTicks = 10, config = config)
        )
    }

    @Test
    fun testDeduplicationWindowPreventsDuplicateMultiChannelFiring() {
        val spec = JobManager.ScheduledJobSpec(jobId = 1, requestedIntervalMillis = 10_000L)

        // 首次触发放行
        assertTrue(JobManager.shouldDispatchTrigger(spec, effectiveIntervalMillis = 10_000L, nowElapsedMillis = 1_000L))
        // 50% 窗口（5000ms）内二次触发被去重拦截
        assertFalse(JobManager.shouldDispatchTrigger(spec, effectiveIntervalMillis = 10_000L, nowElapsedMillis = 4_999L))
        // 超过 50% 窗口后正常放行
        assertTrue(JobManager.shouldDispatchTrigger(spec, effectiveIntervalMillis = 10_000L, nowElapsedMillis = 6_001L))
    }

    @Test
    fun testConcurrentJobRegistryAndSafeBatchClear() {
        for (id in 0 until 20) {
            JobManager.registerSpecForTest(id, 5_000L + id * 1_000L)
        }
        assertEquals(20, JobManager.getActiveJobIds().size)

        // 验证快照清理无 ConcurrentModificationException
        JobManager.clearAllForTest()
        assertTrue(JobManager.getActiveJobIds().isEmpty())
    }

    @Test
    fun testOsAwareOnePixelStrategyCircuitBreaker() {
        val strategy = KeepAliveStrategy(enableOnePixelActivityOnLegacyOs = true)
        // Android 9 (API 28) 允许按开关生效
        assertTrue(strategy.isOnePixelEffectiveOnCurrentDevice(sdkInt = 28))
        // Android 10 (API 29) 及 Android 16 (API 36) 强制自动熔断禁用
        assertFalse(strategy.isOnePixelEffectiveOnCurrentDevice(sdkInt = 29))
        assertFalse(strategy.isOnePixelEffectiveOnCurrentDevice(sdkInt = 36))
    }

    @Test
    fun testLongLinkChannelManagerSpiRouting() {
        var connected = false
        var heartbeatCount = 0
        val received = mutableListOf<String>()

        val fakeClient = object : ILongLinkClient {
            override fun connect() { connected = true }
            override fun disconnect() { connected = false }
            override fun onAppForegroundChanged(isForeground: Boolean) {}
            override fun sendHeartbeat(): Boolean {
                heartbeatCount++
                return connected
            }
            override fun isConnected(): Boolean = connected
        }

        val manager = LongLinkChannelManager.instance
        manager.attachClient(fakeClient)
        assertTrue(manager.isConnected())
        assertTrue(manager.sendHeartbeatIfConnected())
        assertEquals(1, heartbeatCount)

        val reqId = manager.registerPushHandler(listOf("order_sync", "ping")) { cmd, payload ->
            received.add("$cmd:${String(payload)}")
        }
        manager.dispatchCommand("order_sync", "ok".toByteArray())
        manager.dispatchCommand("ignored", "x".toByteArray())
        assertEquals(listOf("order_sync:ok"), received)

        manager.unregisterPushHandler(reqId)
        manager.dispatchCommand("ping", "2".toByteArray())
        assertEquals(1, received.size)
    }

    @Test
    fun testMetricsAtomicSnapshotConsistency() {
        KeepAliveMetrics.markInitialized(123456L)
        KeepAliveMetrics.recordPollingTrigger(KeepAliveMetrics.SOURCE_COROUTINE)
        KeepAliveMetrics.recordPollingTrigger(KeepAliveMetrics.SOURCE_JOB_SCHEDULER)
        KeepAliveMetrics.recordPollingTrigger(KeepAliveMetrics.SOURCE_ALARM)
        KeepAliveMetrics.recordDeduplicatedTrigger()
        KeepAliveMetrics.recordFgsStart()
        KeepAliveMetrics.recordFgsDeferred()
        KeepAliveMetrics.recordFgsTimeout()
        KeepAliveMetrics.recordIpcError()

        val snap = KeepAliveMetrics.snapshot()
        assertEquals(123456L, snap.initTimestampMillis)
        assertEquals(3L, snap.totalPollingTriggers)
        assertEquals(1L, snap.coroutineTriggers)
        assertEquals(1L, snap.jobSchedulerTriggers)
        assertEquals(1L, snap.alarmTriggers)
        assertEquals(1L, snap.deduplicatedTriggers)
        assertEquals(1L, snap.foregroundServiceStarts)
        assertEquals(1L, snap.foregroundServiceDeferred)
        assertEquals(1L, snap.foregroundServiceTimeouts)
        assertEquals(1L, snap.ipcErrorsIntercepted)
    }
}
