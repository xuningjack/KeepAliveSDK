package com.sankuai.meituan.keepalive;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;

import com.sankuai.meituan.keepalive.wrapper.IKeepAliveConfig;

/**
 * Created by shen on 17/8/15.
 */

public class KeepAliveNotificationUtil {
    public static final String TAG = "KeepAliveNotificationUtil";

    /**
     * 检查是否需要引导弹窗
     *
     * @param activity
     */
    public static void requestGrantNotificationPermission(final Activity activity, final int requestCode) {
        if (activity == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < 18) {
            return;
        }
        if (isGrantNotificationPermission(activity)) {
            //已经获取到权限
            KeepAliveUtils.logI(TAG, "already GrantNotificationPermission");
        } else {
            enableNotificationListenerService(activity, true);
            try {
                if (activity.isFinishing()) {
                    return;
                }
                activity.startActivityForResult(new Intent(
                        "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"), requestCode);
            } catch (Exception e) {
                KeepAliveUtils.logE(TAG, e);
            }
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
        if (Build.VERSION.SDK_INT < 18) {
            return false;
        }
        String string = Settings.Secure.getString(context.getContentResolver(),
                "enabled_notification_listeners");

        if (TextUtils.isEmpty(string)) {
            KeepAliveUtils.logI("string = null");
        } else {
            KeepAliveUtils.logI(string);
        }

        if (string == null || !string.contains(MyNotificationListenerService.class.getName())) {
            return false;
        }
        return true;
    }

}
