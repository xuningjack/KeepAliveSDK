package com.jack.keepalive

import android.util.Log
import com.jack.keepalive.config.IKeepAliveCallback
import com.jack.keepalive.config.IKeepAliveConfig
import com.jack.keepalive.config.KeepAliveStrategy
import com.jack.keepalive.location.ILocationKeepAliveProvider

/**
 * SDK 内部日志与配置/回调安全访问桥接层。
 */
internal object KeepAliveLogger {

    private const val DEFAULT_TAG = "JackKeepAlive"

    fun i(message: String) = i(DEFAULT_TAG, message)

    fun i(tag: String, message: String) {
        val callback = KeepAliveEngine.instance.keepAliveCallback
        if (callback != null) {
            try {
                callback.onLogInfo(tag, message)
            } catch (_: Throwable) {
            }
        } else {
            try {
                Log.i(tag, message)
            } catch (_: Throwable) {
            }
        }
    }

    fun e(throwable: Throwable) = e(DEFAULT_TAG, throwable)

    fun e(tag: String, throwable: Throwable) {
        val callback = KeepAliveEngine.instance.keepAliveCallback
        if (callback != null) {
            try {
                callback.onLogError(tag, throwable)
            } catch (_: Throwable) {
            }
        } else {
            try {
                Log.e(tag, throwable.message ?: "KeepAlive error", throwable)
            } catch (_: Throwable) {
            }
        }
    }

    fun isReleaseMode(): Boolean = KeepAliveEngine.instance.keepAliveConfig?.isReleaseMode ?: true

    fun enablePollingJobDeadline(): Boolean =
        KeepAliveEngine.instance.keepAliveConfig?.enablePollingJobDeadline ?: true

    fun getAppNotificationTitle(): String =
        KeepAliveEngine.instance.keepAliveConfig?.notificationTitle ?: ""

    fun getAppNotificationContent(): String =
        KeepAliveEngine.instance.keepAliveConfig?.notificationContent ?: ""

    fun getConfig(): IKeepAliveConfig? = KeepAliveEngine.instance.keepAliveConfig

    fun getStrategy(): KeepAliveStrategy? = KeepAliveEngine.instance.keepAliveStrategy

    fun getCallback(): IKeepAliveCallback? = KeepAliveEngine.instance.keepAliveCallback

    fun getLocationProvider(): ILocationKeepAliveProvider? =
        KeepAliveEngine.instance.keepAliveStrategy?.locationProvider

    fun dispatchPollingJob(jobId: Int, intervalMillis: Long, triggerSource: String) {
        val callback = KeepAliveEngine.instance.keepAliveCallback ?: return
        try {
            callback.onPollingJob(jobId, intervalMillis, triggerSource)
        } catch (t: Throwable) {
            if (isReleaseMode()) {
                e(DEFAULT_TAG, t)
            } else {
                throw t
            }
        }
    }

    fun onForegroundServiceTimeout(fgsType: Int) {
        val callback = KeepAliveEngine.instance.keepAliveCallback ?: return
        try {
            callback.onForegroundServiceTimeout(fgsType)
        } catch (t: Throwable) {
            e(DEFAULT_TAG, t)
        }
    }
}
