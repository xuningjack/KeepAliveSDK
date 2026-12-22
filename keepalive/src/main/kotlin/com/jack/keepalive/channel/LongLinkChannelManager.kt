package com.jack.keepalive.channel

import com.jack.keepalive.KeepAliveLogger
import com.jack.keepalive.util.AppLifecycleMonitor
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * 自主版权的通用长连接前后台协同管理器（替代原闭源第三方推送管理器）。
 * 特性：
 * - 通过 ILongLinkClient SPI 与具体传输协议完全解耦
 * - 基于 AppLifecycleMonitor 自动同步前后台模式
 * - 线程安全的指令路由订阅/退订表
 */
class LongLinkChannelManager private constructor() {

    fun interface PushCommandCallback {
        fun onCommandReceived(command: String, payload: ByteArray)
    }

    private data class Subscription(
        val id: Int,
        val commands: Set<String>,
        val callback: PushCommandCallback
    )

    @Volatile
    private var client: ILongLinkClient? = null

    private val lifecycleAttached = AtomicBoolean(false)
    private val nextRequestId = AtomicInteger(1)
    private val subscriptions = ConcurrentHashMap<Int, Subscription>()

    private val lifecycleListener = object : AppLifecycleMonitor.LifecycleListener {
        override fun onAppForegroundChanged(isForeground: Boolean) {
            KeepAliveLogger.i(TAG, "onAppForegroundChanged: isForeground=$isForeground")
            try {
                client?.onAppForegroundChanged(isForeground)
            } catch (t: Throwable) {
                KeepAliveLogger.e(TAG, t)
            }
        }
    }

    fun attachClient(longLinkClient: ILongLinkClient) {
        this.client = longLinkClient
        if (lifecycleAttached.compareAndSet(false, true)) {
            AppLifecycleMonitor.registerListener(lifecycleListener)
        }
        try {
            longLinkClient.connect()
            longLinkClient.onAppForegroundChanged(AppLifecycleMonitor.isForeground())
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        }
    }

    fun detachClient() {
        try {
            client?.disconnect()
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
        } finally {
            client = null
        }
    }

    fun registerPushHandler(command: String, callback: PushCommandCallback): Int {
        return registerPushHandler(listOf(command), callback)
    }

    fun registerPushHandler(commands: List<String>, callback: PushCommandCallback): Int {
        val validCommands = commands.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val requestId = nextRequestId.getAndIncrement()
        subscriptions[requestId] = Subscription(requestId, validCommands, callback)
        return requestId
    }

    fun unregisterPushHandler(requestId: Int) {
        subscriptions.remove(requestId)
    }

    fun dispatchCommand(command: String, payload: ByteArray) {
        for (subscription in subscriptions.values) {
            if (subscription.commands.contains(command)) {
                try {
                    subscription.callback.onCommandReceived(command, payload)
                } catch (t: Throwable) {
                    KeepAliveLogger.e(TAG, t)
                }
            }
        }
    }

    fun sendHeartbeatIfConnected(): Boolean {
        val currentClient = client ?: return false
        return try {
            if (!currentClient.isConnected()) {
                currentClient.connect()
            }
            currentClient.sendHeartbeat()
        } catch (t: Throwable) {
            KeepAliveLogger.e(TAG, t)
            false
        }
    }

    fun isConnected(): Boolean = try {
        client?.isConnected() == true
    } catch (_: Throwable) {
        false
    }

    fun getDiagnosisInfo(): String = try {
        client?.getDiagnosisInfo() ?: "NO_CLIENT_ATTACHED"
    } catch (t: Throwable) {
        "ERROR: ${t.message}"
    }

    fun clearAllSubscriptions() {
        subscriptions.clear()
    }

    companion object {
        private const val TAG = "LongLinkChannelManager"

        @JvmStatic
        val instance: LongLinkChannelManager by lazy { LongLinkChannelManager() }
    }
}
