package com.sankuai.meituan.keepalive.wrapper;

public interface IKeepAliveCallback {
    void i(String tag, String log);
    void e(String tag, Throwable e);

    /**
     * 初始化成功回调
     */
    void initSuccess();

    /**
     * 轮询回调
     * @param jobId
     * @param intervalMillis 轮询间隔
     */
    void onPollingJob(int jobId, long intervalMillis);
}
