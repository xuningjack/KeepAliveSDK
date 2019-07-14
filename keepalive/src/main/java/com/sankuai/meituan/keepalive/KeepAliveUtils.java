package com.sankuai.meituan.keepalive;

import com.sankuai.meituan.keepalive.util.TopAppUtil;

public class KeepAliveUtils {

    public static final String TAG = "KeepAliveUtils";

    public static void logI(String log) {
        KeepAliveManager.ILogConfig logConfig = KeepAliveManager.getInstance().getLogConfig();
        if (logConfig != null) {
            logConfig.i(TAG, log);
        }
    }
    public static void logI(String tag, String log) {
        KeepAliveManager.ILogConfig logConfig = KeepAliveManager.getInstance().getLogConfig();
        if (logConfig != null) {
            logConfig.i(tag, log);
        }
    }

    public static void logE(Throwable throwable) {
        logE(TAG, throwable);
    }

    public static void logE(String tag, Throwable throwable) {
        KeepAliveManager.ILogConfig logConfig = KeepAliveManager.getInstance().getLogConfig();
        if (logConfig != null) {
            logConfig.e(tag, throwable);
        }
    }
    
    public static boolean isForeground() {
        return TopAppUtil.isForeground();
    }

    public static boolean isReleaseMode() {
        KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? true : keepAliveConfig.isReleaseMode();
    }

    public static boolean enablePollingJobDeadLineSwitch() {
        KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? true : keepAliveConfig.enablePollingJobDeadLineSwitch();
    }

    public static String getAppNotificationTitle() {
        KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? "" : keepAliveConfig.getNotificationTitle();
    }

    public static String getAppNotificationContent() {
        KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? "" : keepAliveConfig.getNotificationContent();
    }
}
