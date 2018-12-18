package com.sankuai.keepalive.strategy;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;

/**
 * Created by shen on 17/8/15.
 */

public class KeepAliveNotificationUtil {
    public static final String TAG = "KeepAliveNotificationUtil";
    public static final int REQUEST_GRANT_NOTIFICATION_PERMISSION = 300;

    public static void checkNeedStartPolling(String processName) {
        if (isEnableGrantNotification(processName)) {
            WMELog.d(TAG, "already EnableGrantNotification");
            KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
            if (keepAliveConfig != null) {
                keepAliveConfig.startPollingOnAppStart(processName);
            }
        }
    }

    /**
     * 检查是否需要引导弹窗
     *
     * @param activity
     */
    public static void checkGrantNotificationPermission(final Activity activity, CheckGrantNotificationListener listener, String processName) {
        if (activity == null) {
            return;
        }
        boolean isEnableGrantNotification = isEnableGrantNotification(processName);
        if (isEnableGrantNotification) {
            if (isGrantNotificationPermission(activity)) {
                //已经获取到权限
                WMELog.d(TAG, "already GrantNotificationPermission");
            } else {
                if (listener != null && listener.shouldShowGrantNotificationGuide()) {
                    enableNotificationListenerService(activity, true);
                    listener.onShowGrantNotificationGuide(new Runnable() {
                        @Override
                        public void run() {
                            try {
                                if (activity.isFinishing()) {
                                    return;
                                }
                                activity.startActivityForResult(new Intent(
                                        "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"), REQUEST_GRANT_NOTIFICATION_PERMISSION);
                            } catch (Exception e) {
                                WMELog.e(TAG, e);
                            }
                        }
                    });
                }
            }
        } else {
            //开关关闭，disable组件，设置会失效
            enableNotificationListenerService(activity, false);
        }
    }

    public interface CheckGrantNotificationListener {
        boolean shouldShowGrantNotificationGuide();

        void onShowGrantNotificationGuide(Runnable runnable);
    }

    public static void enableNotificationListenerService(Context context, boolean enable) {
        if (Build.VERSION.SDK_INT < 18) {
            return;
        }
        try {
            ComponentName componentName = new ComponentName(context, MyNotificationListenerService.class);
            PackageManager packageManager = context.getPackageManager();
            if (packageManager != null) {
                packageManager.setComponentEnabledSetting(componentName, enable ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        } catch (Exception e) {
        }
    }

    public static boolean isGrantNotificationPermission(Context context) {
        if (!KeepAliveNotificationUtil.isEnableGrantNotification(CommonConfig.getContext().getPackageName())) {
            WMELog.i("!KeepAliveNotificationUtil.isEnableGrantNotification()");
            return false;
        }
        String string = Settings.Secure.getString(context.getContentResolver(),
                "enabled_notification_listeners");

        if (TextUtils.isEmpty(string)) {
            WMELog.i("string = null");
        } else {
            WMELog.i(string);
        }

        if (string == null || !string.contains(MyNotificationListenerService.class.getName())) {
            return false;
        }
        return true;
    }

    /**
     * 开启获取通知权的云控开关
     *
     * @return
     */
    public static boolean isEnableGrantNotification(String processName) {
        if (Build.VERSION.SDK_INT >= 18) {
            KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
            if (keepAliveConfig != null) {
                return keepAliveConfig.isEnableGrantNotification(processName);
            }
        }
        return false;
    }
}
