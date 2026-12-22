package com.jack.keepalive.config

/**
 * 保活 SDK 运行时事件与日志回调接口。
 */
interface IKeepAliveCallback {
    fun onLogInfo(tag: String, message: String) {}

    fun onLogError(tag: String, throwable: Throwable) {}

    /**
     * SDK 初始化完成回调。
     */
    fun onInitSuccess() {}

    /**
     * 轮询任务触发回调。
     *
     * @param jobId 任务 ID
     * @param intervalMillis 当前生效调度间隔（毫秒）
     * @param triggerSource 触发通道来源（COROUTINE / JOB_SCHEDULER / ALARM / FOREGROUND_SERVICE）
     */
    fun onPollingJob(jobId: Int, intervalMillis: Long, triggerSource: String) {}

    /**
     * Android 14/15/16+ 前台服务达到系统配额（如 dataSync 6 小时限额）触发 onTimeout 时的平滑降级通知。
     */
    fun onForegroundServiceTimeout(fgsType: Int) {}
}
