package com.sankuai.meituan.keepalive.wrapper;

import android.app.Notification;
import android.content.Context;

public interface IKeepAliveConfig {
    Notification getForegroundNotification(Context context);

    boolean isEnableGrantNotification(String processName);

    void startPollingOnAppStart(String processName);

    String getPollingProcessName();

    boolean isReleaseMode();

    boolean enablePollingJobDeadLineSwitch();

    String getNotificationTitle();
    String getNotificationContent();
}
