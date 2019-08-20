package com.sankuai.meituan.keepalive.wrapper;

import android.app.Notification;
import android.content.Context;

public interface IKeepAliveConfig {
    Notification getForegroundNotification(Context context);

    boolean isReleaseMode();

    /**
     * 是否设置轮询最长延时时间5分钟天，一般返回true即可
     * @return
     */
    boolean enablePollingJobDeadLineSwitch();

    String getNotificationTitle();
    String getNotificationContent();
}
