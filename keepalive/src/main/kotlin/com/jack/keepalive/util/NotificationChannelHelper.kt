package com.jack.keepalive.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.R

/**
 * Android 8.0+ (API 26+) 通知渠道管理助手。
 */
object NotificationChannelHelper {

    const val CHANNEL_ID_NORMAL = "jack_keepalive_channel_normal"
    const val CHANNEL_ID_POLL = "jack_keepalive_channel_poll"
    const val CHANNEL_ID_VIBRATE = "jack_keepalive_channel_vibrate"
    const val CHANNEL_ID_SOUND = "jack_keepalive_channel_sound"

    private val VIBRATE_PATTERN = longArrayOf(0L, 600L)

    fun createNotificationChannel(context: Context, channelId: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        createNotificationChannel(context, manager, channelId)
    }

    fun createNotificationChannel(
        context: Context,
        notificationManager: NotificationManager?,
        channelId: String
    ) {
        if (notificationManager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }
        try {
            if (notificationManager.getNotificationChannel(channelId) != null) {
                return
            }
            val appTitle = KeepAliveLogger.getAppNotificationTitle().ifEmpty {
                context.getString(R.string.jack_keepalive_sdk_name)
            }
            val channel = when (channelId) {
                CHANNEL_ID_POLL -> NotificationChannel(
                    CHANNEL_ID_POLL,
                    appTitle + context.getString(R.string.jack_notification_channel_poll),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                }

                CHANNEL_ID_SOUND -> NotificationChannel(
                    CHANNEL_ID_SOUND,
                    appTitle + context.getString(R.string.jack_notification_channel_sound),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    enableLights(true)
                    lightColor = Color.GREEN
                }

                CHANNEL_ID_VIBRATE -> NotificationChannel(
                    CHANNEL_ID_VIBRATE,
                    appTitle + context.getString(R.string.jack_notification_channel_vibrate),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    enableLights(true)
                    lightColor = Color.GREEN
                    enableVibration(true)
                    vibrationPattern = VIBRATE_PATTERN
                    setSound(null, null)
                }

                else -> NotificationChannel(
                    CHANNEL_ID_NORMAL,
                    appTitle + context.getString(R.string.jack_notification_channel_normal),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                }
            }
            notificationManager.createNotificationChannel(channel)
        } catch (t: Throwable) {
            KeepAliveLogger.e("NotificationChannelHelper", t)
        }
    }

    fun deleteNotificationChannel(manager: NotificationManager?, channelId: String) {
        if (manager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            manager.deleteNotificationChannel(channelId)
        } catch (t: Throwable) {
            KeepAliveLogger.e("NotificationChannelHelper", t)
        }
    }
}
