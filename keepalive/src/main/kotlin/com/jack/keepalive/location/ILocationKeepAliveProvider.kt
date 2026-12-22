package com.jack.keepalive.location

import android.content.Context
import android.location.Location

/**
 * 零闭源依赖的定位保活 SPI 接口（替代原闭源第三方定位 SDK）。
 */
interface ILocationKeepAliveProvider {
    fun startLocationUpdates(context: Context, minIntervalMillis: Long, listener: (Location) -> Unit)

    fun stopLocationUpdates()

    fun isRunning(): Boolean
}
