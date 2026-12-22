package com.jack.keepalive.channel

/**
 * 零闭源依赖的长连接通道 SPI 接口。
 * 宿主可接入 WebSocket、MQTT、gRPC 或自研 TCP 长连接客户端，由 SDK 统一协调前后台节流与心跳保活。
 */
interface ILongLinkClient {
    /**
     * 建立或重连长连接。
     */
    fun connect()

    /**
     * 主动断开长连接。
     */
    fun disconnect()

    /**
     * 应用前后台状态切换通知（前台活跃全速连接，后台进入省电/低频保活模式）。
     */
    fun onAppForegroundChanged(isForeground: Boolean)

    /**
     * 发送一次长连接保活心跳帧。
     *
     * @return true 表示发送成功
     */
    fun sendHeartbeat(): Boolean

    /**
     * 当前长连接是否已处于连接就绪态。
     */
    fun isConnected(): Boolean

    /**
     * 获取当前连接诊断信息。
     */
    fun getDiagnosisInfo(): String = if (isConnected()) "CONNECTED" else "DISCONNECTED"
}
