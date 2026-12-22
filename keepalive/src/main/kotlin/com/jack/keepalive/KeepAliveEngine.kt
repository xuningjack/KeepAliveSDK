package com.jack.keepalive

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import com.jack.keepalive.config.IKeepAliveCallback
import com.jack.keepalive.config.IKeepAliveConfig
import com.jack.keepalive.config.KeepAliveStrategy
import com.jack.keepalive.polling.JobManager
import com.jack.keepalive.polling.KeepAliveForegroundService
import com.jack.keepalive.util.AppLifecycleMonitor
import com.jack.keepalive.util.KeepAliveMetrics
import com.jack.keepalive.util.ServiceForegroundHelper
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 保活 SDK 内部核心协调引擎。
 * 同步就绪 IPC 专用 HandlerThread（彻底修复原异步 onLooperPrepared 空指针竞态），
 * 并在应用回到前台时平滑补拉起挂起的前台服务意图。
 */
internal class KeepAliveEngine private constructor() {

    private val ipcThread = HandlerThread("jack-keepalive-ipc").apply { start() }
    private val ipcHandler = Handler(ipcThread.looper)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var keepAliveConfig: IKeepAliveConfig? = null
        private set

    @Volatile
    var keepAliveCallback: IKeepAliveCallback? = null
        private set

    @Volatile
    var keepAliveStrategy: KeepAliveStrategy? = null
        private set

    private val initialized = AtomicBoolean(false)

    @Volatile
    private var screenReceiver: KeepAliveActivity.ScreenBroadcastReceiver? = null

    private val lifecycleListener = object : AppLifecycleMonitor.LifecycleListener {
        override fun onAppForegroundChanged(isForeground: Boolean) {
            val ctx = appContext ?: return
            JobManager.onForegroundChanged(ctx, isForeground)
            if (isForeground &&
                ServiceForegroundHelper.hasPendingForegroundStart() &&
                keepAliveStrategy?.enableForegroundService == true
            ) {
                KeepAliveLogger.i(TAG, "app entered foreground: resuming deferred foreground service")
                val intent = Intent(ctx, KeepAliveForegroundService::class.java).apply {
                    action = KeepAliveForegroundService.ACTION_KEEP_ALIVE_PING
                }
                ServiceForegroundHelper.startForegroundServiceSafely(TAG, ctx, intent)
            }
        }
    }

    fun init(
        context: Context,
        config: IKeepAliveConfig,
        callback: IKeepAliveCallback,
        strategy: KeepAliveStrategy
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        keepAliveConfig = config
        keepAliveCallback = callback
        keepAliveStrategy = strategy

        KeepAliveMetrics.markInitialized()
        KeepAliveLogger.i(TAG, "KeepAliveEngine init (onePixelEffective=${strategy.isOnePixelEffectiveOnCurrentDevice()})")

        AppLifecycleMonitor.addWhiteList(KeepAliveActivity::class.java.name)
        (ctx as? Application)?.let { AppLifecycleMonitor.register(it) }
        AppLifecycleMonitor.registerListener(lifecycleListener)

        if (strategy.isOnePixelEffectiveOnCurrentDevice()) {
            screenReceiver = KeepAliveActivity.registerScreenBroadcastReceiver(ctx)
        }

        initialized.set(true)
        callback.onInitSuccess()
    }

    fun setOnePixelKeepAliveOnLegacyOs(context: Context, enable: Boolean) {
        val strategy = keepAliveStrategy ?: return
        strategy.enableOnePixelActivityOnLegacyOs = enable
        if (!initialized.get()) return

        val ctx = context.applicationContext
        val effective = strategy.isOnePixelEffectiveOnCurrentDevice()
        if (effective && screenReceiver == null) {
            screenReceiver = KeepAliveActivity.registerScreenBroadcastReceiver(ctx)
        } else if (!effective && screenReceiver != null) {
            KeepAliveActivity.finishActive()
            KeepAliveActivity.unregisterScreenBroadcastReceiver(ctx, screenReceiver)
            screenReceiver = null
        }
    }

    fun postIpcTask(runnable: Runnable) {
        try {
            ipcHandler.post(runnable)
        } catch (t: Throwable) {
            KeepAliveMetrics.recordIpcError()
            KeepAliveLogger.e(TAG, t)
        }
    }

    fun destroy() {
        KeepAliveLogger.i(TAG, "KeepAliveEngine destroy")
        val ctx = appContext
        if (ctx != null) {
            JobManager.stopScheduleAllJob(ctx)
            KeepAliveActivity.finishActive()
            KeepAliveActivity.unregisterScreenBroadcastReceiver(ctx, screenReceiver)
        }
        screenReceiver = null
        AppLifecycleMonitor.unregisterListener(lifecycleListener)
        ServiceForegroundHelper.clearPendingForegroundStart()
        initialized.set(false)
    }

    companion object {
        private const val TAG = "KeepAliveEngine"

        val instance: KeepAliveEngine by lazy { KeepAliveEngine() }
    }
}
