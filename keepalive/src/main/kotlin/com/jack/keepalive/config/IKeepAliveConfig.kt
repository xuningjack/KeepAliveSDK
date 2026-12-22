package com.jack.keepalive.config

import android.app.Notification
import android.content.Context

/**
 * 保活 SDK 配置契约接口。
 */
interface IKeepAliveConfig {
    /**
     * 自定义前台服务通知样式；返回 null 时由 SDK 构建默认静默合规通知。
     */
    fun getForegroundNotification(context: Context): Notification? = null

    /**
     * 是否为生产发布模式（Release 模式下拦截非致命系统异常避免崩溃）。
     */
    val isReleaseMode: Boolean
        get() = true

    /**
     * 是否为 JobScheduler 设置最长覆盖截止时间（OverrideDeadline）。
     */
    val enablePollingJobDeadline: Boolean
        get() = true

    /**
     * 前台服务通知标题。
     */
    val notificationTitle: String

    /**
     * 前台服务通知正文。
     */
    val notificationContent: String

    /**
     * 前台最小轮询间隔（毫秒）。
     */
    val minForegroundIntervalMillis: Long
        get() = 5_000L

    /**
     * 后台最小轮询间隔（毫秒）。
     */
    val minBackgroundIntervalMillis: Long
        get() = 15_000L

    /**
     * 后台指数退避因子 beta（>= 1.0）。
     */
    val backgroundBackoffMultiplier: Double
        get() = 1.5

    /**
     * 后台指数退避最大间隔上界（毫秒，默认 15 分钟）。
     */
    val maxBackgroundIntervalMillis: Long
        get() = 15 * 60 * 1_000L
}

/**
 * 开箱即用的不可变配置实现。
 */
data class KeepAliveConfig(
    override val notificationTitle: String = "KeepAlive",
    override val notificationContent: String = "服务运行中",
    override val isReleaseMode: Boolean = true,
    override val enablePollingJobDeadline: Boolean = true,
    override val minForegroundIntervalMillis: Long = 5_000L,
    override val minBackgroundIntervalMillis: Long = 15_000L,
    override val backgroundBackoffMultiplier: Double = 1.5,
    override val maxBackgroundIntervalMillis: Long = 15 * 60 * 1_000L,
    private val foregroundNotificationProvider: ((Context) -> Notification?)? = null
) : IKeepAliveConfig {
    override fun getForegroundNotification(context: Context): Notification? {
        return foregroundNotificationProvider?.invoke(context)
    }
}
