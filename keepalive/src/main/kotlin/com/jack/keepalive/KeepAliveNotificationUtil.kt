package com.jack.keepalive

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * 通知监听服务权限检测与系统设置引导工具。
 */
object KeepAliveNotificationUtil {

    private const val TAG = "KeepAliveNotificationUtil"

    fun requestGrantNotificationListenerPermission(activity: Activity?, requestCode: Int) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        if (isNotificationListenerGranted(activity)) {
            KeepAliveLogger.i(TAG, "notification listener permission already granted")
            return
        }
        enableNotificationListenerService(activity, true)
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            activity.startActivityForResult(intent, requestCode)
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
    }

    fun enableNotificationListenerService(context: Context, enable: Boolean) {
        try {
            val componentName = ComponentName(context.applicationContext, KeepAliveNotificationListenerService::class.java)
            val newState = if (enable) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            context.applicationContext.packageManager?.setComponentEnabledSetting(
                componentName,
                newState,
                PackageManager.DONT_KILL_APP
            )
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
    }

    fun isNotificationListenerGranted(context: Context): Boolean {
        return try {
            val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context.applicationContext)
            enabledPackages.contains(context.packageName)
        } catch (_: Throwable) {
            false
        }
    }
}
