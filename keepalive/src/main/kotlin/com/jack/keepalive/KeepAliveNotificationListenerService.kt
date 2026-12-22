package com.jack.keepalive

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * 可选的通知监听辅助服务（默认 android:enabled="false"，仅在宿主显式引导授权后启用）。
 * 严格遵循 Android 14+ 规范：系统绑定型 NotificationListenerService 不再违规调用 startForeground。
 */
class KeepAliveNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        KeepAliveLogger.i(TAG, "onListenerConnected")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        KeepAliveLogger.i(TAG, "onListenerDisconnected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        KeepAliveLogger.i(TAG, "onNotificationPosted: ${sbn?.packageName}")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        KeepAliveLogger.i(TAG, "onNotificationRemoved: ${sbn?.packageName}")
    }

    companion object {
        private const val TAG = "KeepAliveNotificationListener"
    }
}
