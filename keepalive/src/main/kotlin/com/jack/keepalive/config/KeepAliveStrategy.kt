package com.jack.keepalive.config

import android.os.Build
import com.jack.keepalive.location.ILocationKeepAliveProvider

/**
 * 保活分层策略配置。
 * 结合 Android API 版本自动裁剪不合规机制（如 API 29+ 自动熔断 1 像素后台 Activity）。
 */
data class KeepAliveStrategy(
    /**
     * 是否启用合规 dataSync 前台服务驻留。
     */
    val enableForegroundService: Boolean = true,

    /**
     * 是否启用系统级 JobScheduler 弹性调度与唤醒守护。
     */
    val enableJobSchedulerWakeUp: Boolean = true,

    /**
     * 是否启用 Doze 模式下合规 AlarmManager 唤醒补偿（API 31+ 自动检测精确闹钟权限并优雅降级）。
     */
    val enableAlarmWakeUp: Boolean = true,

    /**
     * 是否启用前后台自适应指数退避节流（Meta / ByteDance 能耗平衡策略）。
     */
    val enableAdaptiveThrottling: Boolean = true,

    /**
     * 仅在旧版系统（API < 29）允许开启 1 像素透明 Activity；
     * 在 Android 10 (API 29) 及以上系统会被强制自动熔断禁用，以确保后台启动合规。
     */
    @Volatile
    var enableOnePixelActivityOnLegacyOs: Boolean = false,

    /**
     * 是否启用可选的低功耗定位联动保活（需宿主显式授权定位权限）。
     */
    val enableLocationKeepAlive: Boolean = false,

    /**
     * 可插拔定位能力 SPI 提供者；为空且开启定位保活时可由宿主注入自定义实现或 SystemLocationProvider。
     */
    val locationProvider: ILocationKeepAliveProvider? = null
) {
    /**
     * 判断 1 像素保活策略在当前设备 API 下是否实际生效。
     */
    fun isOnePixelEffectiveOnCurrentDevice(sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return enableOnePixelActivityOnLegacyOs && sdkInt < Build.VERSION_CODES.Q
    }
}
