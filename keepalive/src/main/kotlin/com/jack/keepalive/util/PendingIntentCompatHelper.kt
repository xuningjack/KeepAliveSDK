package com.jack.keepalive.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * 兼容 Android 12+ (API 31+) PendingIntent 不可变标志封装，避免 IllegalArgumentException。
 */
object PendingIntentCompatHelper {

    fun immutableUpdateCurrentFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
    }

    fun getActivity(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            immutableUpdateCurrentFlags()
        )
    }

    fun getService(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            immutableUpdateCurrentFlags()
        )
    }
}
