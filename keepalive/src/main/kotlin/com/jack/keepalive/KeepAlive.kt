package com.jack.keepalive

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.jack.keepalive.channel.ILongLinkClient
import com.jack.keepalive.channel.LongLinkChannelManager
import com.jack.keepalive.config.IKeepAliveCallback
import com.jack.keepalive.config.IKeepAliveConfig
import com.jack.keepalive.config.KeepAliveConfig
import com.jack.keepalive.config.KeepAliveStrategy
import com.jack.keepalive.polling.JobManager
import com.jack.keepalive.util.AppLifecycleMonitor
import com.jack.keepalive.util.BatteryOptimizationHelper
import com.jack.keepalive.util.KeepAliveMetrics

/**
 * Jack KeepAlive SDK 对外统一门面入口。
 * 全面兼容 Android 5.0 ~ Android 16 (API 21 ~ API 36) 主流原生设备。
 */
object KeepAlive {

    /**
     * 初始化 KeepAlive SDK（建议在 Application.onCreate 或首页入口调用）。
     */
    @JvmStatic
    @JvmOverloads
    fun init(
        context: Context,
        config: IKeepAliveConfig = KeepAliveConfig(),
        callback: IKeepAliveCallback = object : IKeepAliveCallback {},
        strategy: KeepAliveStrategy = KeepAliveStrategy()
    ) {
        KeepAliveEngine.instance.init(context, config, callback, strategy)
    }

    /**
     * 启动指定 ID 的多级自适应轮询任务。
     */
    @JvmStatic
    fun start(context: Context, jobId: Int, intervalMillis: Long) {
        JobManager.startScheduleJob(context, jobId, intervalMillis)
    }

    /**
     * 按任务 ID 停止单个轮询任务。
     */
    @JvmStatic
    fun stop(context: Context, jobId: Int) {
        JobManager.stopPollingByJobId(context, jobId)
    }

    /**
     * 停止全部轮询任务与唤醒守护作业。
     */
    @JvmStatic
    fun stop(context: Context) {
        stopAll(context)
    }

    /**
     * 停止全部轮询任务与唤醒守护作业。
     */
    @JvmStatic
    fun stopAll(context: Context) {
        JobManager.stopScheduleAllJob(context)
    }

    /**
     * 动态切换旧版系统（API < 29）1 像素保活策略；在 API 29+ 上自动保持合规关闭。
     */
    @JvmStatic
    fun setOnePixelKeepAliveOnLegacyOs(context: Context, enable: Boolean) {
        KeepAliveEngine.instance.setOnePixelKeepAliveOnLegacyOs(context, enable)
    }

    /**
     * 注入自主长连接客户端 SPI，联动前后台状态切换与心跳保活。
     */
    @JvmStatic
    fun registerLongLinkClient(client: ILongLinkClient) {
        LongLinkChannelManager.instance.attachClient(client)
    }

    /**
     * 获取长连接通道协同管理器。
     */
    @JvmStatic
    fun getLongLinkManager(): LongLinkChannelManager = LongLinkChannelManager.instance

    /**
     * 引导用户开启系统通知监听权限（可选增强能力）。
     */
    @JvmStatic
    fun requestNotificationListenerPermission(activity: Activity, requestCode: Int) {
        KeepAliveNotificationUtil.requestGrantNotificationListenerPermission(activity, requestCode)
    }

    /**
     * 查询通知监听权限是否已授予。
     */
    @JvmStatic
    fun isNotificationListenerGranted(context: Context): Boolean {
        return KeepAliveNotificationUtil.isNotificationListenerGranted(context)
    }

    /**
     * 查询当前应用是否已加入系统电池优化白名单。
     */
    @JvmStatic
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
    }

    /**
     * 查询 Android 13+ (API 33+) 通知发送权限状态。
     */
    @JvmStatic
    fun hasPostNotificationsPermission(context: Context): Boolean {
        return BatteryOptimizationHelper.hasPostNotificationsPermission(context)
    }

    /**
     * 查询 Android 12+ (API 31+) 精确闹钟权限状态。
     */
    @JvmStatic
    fun canScheduleExactAlarms(context: Context): Boolean {
        return BatteryOptimizationHelper.canScheduleExactAlarms(context)
    }

    /**
     * 创建合规的电池优化设置页跳转 Intent。
     */
    @JvmStatic
    fun createIgnoreBatteryOptimizationIntent(context: Context): Intent {
        return BatteryOptimizationHelper.createIgnoreBatteryOptimizationSettingsIntent(context)
    }

    /**
     * 当前应用是否处于前台。
     */
    @JvmStatic
    fun isAppForeground(): Boolean = AppLifecycleMonitor.isForeground()

    /**
     * 获取当前活跃轮询任务 ID 集合。
     */
    @JvmStatic
    fun getActiveJobIds(): Set<Int> = JobManager.getActiveJobIds()

    /**
     * 获取当前遥测监控指标快照。
     */
    @JvmStatic
    fun getMetricsSnapshot(): KeepAliveMetrics.MetricsSnapshot = KeepAliveMetrics.snapshot()

    @JvmStatic
    fun getConfig(): IKeepAliveConfig? = KeepAliveEngine.instance.keepAliveConfig

    @JvmStatic
    fun getStrategy(): KeepAliveStrategy? = KeepAliveEngine.instance.keepAliveStrategy

    @JvmStatic
    fun getCallback(): IKeepAliveCallback? = KeepAliveEngine.instance.keepAliveCallback

    /**
     * 销毁并释放全部调度任务与监听。
     */
    @JvmStatic
    fun destroy() {
        LongLinkChannelManager.instance.detachClient()
        KeepAliveEngine.instance.destroy()
    }
}
