package com.jack.keepalive

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import androidx.annotation.Keep
import androidx.core.content.ContextCompat
import java.lang.ref.WeakReference

/**
 * 1 像素透明保活 Activity（仅面向 Android 9 及以下旧设备 API < 29 生效）。
 * 在 Android 10 (API 29) 及以上系统自动熔断禁用，遵守后台启动 Activity 限制；
 * 并移除已废弃的 LocalBroadcastManager，改为弱引用直接安全关闭。
 */
@Keep
class KeepAliveActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            finish()
            return
        }
        activeActivityRef = WeakReference(this)

        window?.apply {
            setGravity(Gravity.START or Gravity.TOP)
            val params = attributes
            params.x = 0
            params.y = 0
            params.width = 1
            params.height = 1
            attributes = params
        }
    }

    override fun onDestroy() {
        if (activeActivityRef?.get() === this) {
            activeActivityRef = null
        }
        super.onDestroy()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_DOWN) {
            finish()
        }
        return false
    }

    override fun finish() {
        if (isFinishing || isDestroyed) {
            return
        }
        super.finish()
    }

    class ScreenBroadcastReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val action = intent?.action ?: return
            KeepAliveLogger.i(TAG, "ScreenBroadcastReceiver onReceive: $action")
            when (action) {
                Intent.ACTION_USER_PRESENT,
                Intent.ACTION_SCREEN_ON -> finishActive()
                Intent.ACTION_SCREEN_OFF -> startIfAllowed(context)
            }
        }
    }

    companion object {
        private const val TAG = "KeepAliveActivity"
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        private var activeActivityRef: WeakReference<KeepAliveActivity>? = null

        fun startIfAllowed(context: Context?) {
            if (context == null) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                KeepAliveLogger.i(TAG, "skip 1px KeepAliveActivity on API ${Build.VERSION.SDK_INT} (BAL compliant)")
                return
            }
            val appContext = context.applicationContext
            val componentName = ComponentName(appContext.packageName, KeepAliveActivity::class.java.name)
            val intent = Intent().apply {
                component = componentName
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                appContext.startActivity(intent)
            } catch (e: Exception) {
                KeepAliveLogger.i(TAG, "start KeepAliveActivity failed: ${e.message}")
                try {
                    appContext.packageManager?.setComponentEnabledSetting(
                        componentName,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP
                    )
                    appContext.startActivity(intent)
                } catch (retryEx: Exception) {
                    KeepAliveLogger.e(TAG, retryEx)
                }
            }
        }

        fun finishActive() {
            mainHandler.post {
                try {
                    activeActivityRef?.get()?.finish()
                    activeActivityRef = null
                } catch (t: Throwable) {
                    KeepAliveLogger.e(TAG, t)
                }
            }
        }

        fun registerScreenBroadcastReceiver(context: Context): ScreenBroadcastReceiver? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                KeepAliveLogger.i(TAG, "skip screen receiver registration on API ${Build.VERSION.SDK_INT}")
                return null
            }
            val receiver = ScreenBroadcastReceiver()
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            return try {
                ContextCompat.registerReceiver(
                    context.applicationContext,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED
                )
                receiver
            } catch (t: Throwable) {
                KeepAliveLogger.e(TAG, t)
                null
            }
        }

        fun unregisterScreenBroadcastReceiver(context: Context, receiver: BroadcastReceiver?) {
            if (receiver == null) return
            try {
                context.applicationContext.unregisterReceiver(receiver)
            } catch (_: Throwable) {
            }
        }
    }
}
