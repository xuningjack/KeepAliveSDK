package com.jack.keepalive.util

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * 进程级前后台状态监听器。
 * 结合 Jetpack ProcessLifecycleOwner 与对称的 onActivityStarted/onActivityStopped 原子计数，
 * 彻底修复多 Activity 切换和前后台反复切换时的状态错乱问题。
 */
object AppLifecycleMonitor {

    interface LifecycleListener {
        fun onAppForegroundChanged(isForeground: Boolean)
    }

    private val registered = AtomicBoolean(false)
    private val startedCount = AtomicInteger(0)
    private val foregroundState = MutableStateFlow(false)
    private val whiteList = CopyOnWriteArraySet<String>()
    private val listeners = CopyOnWriteArrayList<LifecycleListener>()

    @Volatile
    private var topActivityRef: WeakReference<Activity>? = null

    val isForegroundFlow: StateFlow<Boolean> = foregroundState.asStateFlow()

    fun addWhiteList(className: String) {
        whiteList.add(className)
    }

    fun registerListener(listener: LifecycleListener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
    }

    fun unregisterListener(listener: LifecycleListener) {
        listeners.remove(listener)
    }

    fun isForeground(): Boolean = foregroundState.value

    fun getTopActivity(): Activity? {
        val activity = topActivityRef?.get() ?: return null
        return if (whiteList.contains(activity.javaClass.name)) null else activity
    }

    fun register(application: Application) {
        if (!registered.compareAndSet(false, true)) {
            return
        }

        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

            override fun onActivityStarted(activity: Activity) {
                if (whiteList.contains(activity.javaClass.name)) return
                topActivityRef = WeakReference(activity)
                val count = startedCount.incrementAndGet()
                if (count == 1) {
                    updateForeground(true)
                }
            }

            override fun onActivityResumed(activity: Activity) {
                if (!whiteList.contains(activity.javaClass.name)) {
                    topActivityRef = WeakReference(activity)
                }
            }

            override fun onActivityPaused(activity: Activity) {}

            override fun onActivityStopped(activity: Activity) {
                if (whiteList.contains(activity.javaClass.name)) return
                val count = startedCount.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
                if (count == 0) {
                    updateForeground(false)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

            override fun onActivityDestroyed(activity: Activity) {
                if (topActivityRef?.get() === activity) {
                    topActivityRef = null
                }
            }
        })

        // 兜底结合 ProcessLifecycleOwner 保证跨进程/无 Activity 启动场景的生命周期同步
        try {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    updateForeground(true)
                }

                override fun onStop(owner: LifecycleOwner) {
                    if (startedCount.get() == 0) {
                        updateForeground(false)
                    }
                }
            })
        } catch (_: Throwable) {
            // 单元测试或非主线程初始化时安全跳过 ProcessLifecycleOwner
        }
    }

    internal fun updateForeground(isForeground: Boolean) {
        val changed = foregroundState.value != isForeground
        if (changed) {
            foregroundState.value = isForeground
            for (listener in listeners) {
                try {
                    listener.onAppForegroundChanged(isForeground)
                } catch (_: Throwable) {
                }
            }
        }
    }

    internal fun resetForTest() {
        startedCount.set(0)
        foregroundState.value = false
        topActivityRef = null
        listeners.clear()
        registered.set(false)
    }
}
