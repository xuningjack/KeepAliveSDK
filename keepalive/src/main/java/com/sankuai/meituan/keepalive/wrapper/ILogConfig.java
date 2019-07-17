package com.sankuai.meituan.keepalive.wrapper;

public interface ILogConfig {
    void i(String tag, String log);
    void e(String tag, Throwable e);
}
