package com.sankuai.meituan.keepalive;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.util.TopAppUtil;
import com.sankuai.meituan.keepalive.wrapper.IKeepAliveCallback;
import com.sankuai.meituan.keepalive.wrapper.IKeepAliveConfig;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;

public class KeepAliveUtils {

    public static final String TAG = "KeepAliveUtils";

    public static void logI(String log) {
        IKeepAliveCallback keepAliveCallback = KeepAliveManager.getInstance().getKeepAliveCallback();
        if (keepAliveCallback != null) {
            keepAliveCallback.i(TAG, log);
        }
    }
    public static void logI(String tag, String log) {
        IKeepAliveCallback keepAliveCallback = KeepAliveManager.getInstance().getKeepAliveCallback();
        if (keepAliveCallback != null) {
            keepAliveCallback.i(tag, log);
        }
    }

    public static void logE(Throwable throwable) {
        logE(TAG, throwable);
    }

    public static void logE(String tag, Throwable throwable) {
        IKeepAliveCallback keepAliveCallback = KeepAliveManager.getInstance().getKeepAliveCallback();
        if (keepAliveCallback != null) {
            keepAliveCallback.e(tag, throwable);
        }
    }
    
    public static boolean isForeground() {
        return TopAppUtil.isForeground();
    }

    public static boolean isReleaseMode() {
        IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? true : keepAliveConfig.isReleaseMode();
    }

    public static boolean enablePollingJobDeadLineSwitch() {
        IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? true : keepAliveConfig.enablePollingJobDeadLineSwitch();
    }

    public static String getAppNotificationTitle() {
        IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? "" : keepAliveConfig.getNotificationTitle();
    }

    public static String getAppNotificationContent() {
        IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
        return keepAliveConfig == null ? "" : keepAliveConfig.getNotificationContent();
    }

    public static boolean isOnePixelKeepAliveEnable() {
        KeepAliveStrategy keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveStrategy();
        return keepAliveConfig == null ? false : keepAliveConfig.enableOnePixelKeepAlive();
    }

    public static boolean isWakeUpKeepAliveEnable() {
        KeepAliveStrategy keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveStrategy();
        return keepAliveConfig == null ? false : keepAliveConfig.enableWakeupKeepAlive();
    }

    public static boolean isLocationKeepAliveEnable() {
        KeepAliveStrategy keepAliveStrategy = KeepAliveManager.getInstance().getKeepAliveStrategy();
        return keepAliveStrategy == null ? false : keepAliveStrategy.enableLocationKeepAlive();
    }

    public static MasterLocator getMasterLocator() {
        KeepAliveStrategy keepAliveStrategy = KeepAliveManager.getInstance().getKeepAliveStrategy();
        return keepAliveStrategy == null ? null : keepAliveStrategy.getMasterLocator();
    }

    public static void onPollingJob(int jobId, long intervalMillis) {
        IKeepAliveCallback keepAliveCallback = KeepAliveManager.getInstance().getKeepAliveCallback();
        if (keepAliveCallback != null) {
            try {
                keepAliveCallback.onPollingJob(jobId, intervalMillis);
            } catch (Exception e) {
                if (isReleaseMode()) {
                    logE(e);
                } else {
                    throw e;
                }
            }
        }
    }
}
