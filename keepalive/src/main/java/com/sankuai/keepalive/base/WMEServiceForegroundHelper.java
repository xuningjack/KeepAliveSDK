package com.sankuai.keepalive.base;

import android.annotation.TargetApi;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.MessageQueue;
import android.support.annotation.NonNull;

import static android.os.Build.VERSION_CODES.O;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/13.
 */

public class WMEServiceForegroundHelper {
    private static final int FOREGROUND_SERVICE_NOTIFICATION_ID = -37201;
    private static final String TAG = "WMEServiceForegroundHelper";

    /**
     * 兼容Android8.0，使用该方法替代 {@link Context#startService(Intent)}
     * Android 8.0 不允许其创建后台服务的情况下使用startService()，否则抛出IllegalStateException。
     * https://developer.android.google.cn/about/versions/oreo/android-8.0-changes.html#back-all
     *
     * @param context
     * @param serviceIntent 启动service所需的Intent
     */
    public static void startService(final String starter,@NonNull final Context context, @NonNull final Intent serviceIntent) {
        WMELog.i(TAG, starter + " startService call - SDK_INT:" + Build.VERSION.SDK_INT);
        if (context == null || serviceIntent == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getMainLooper().myQueue().addIdleHandler(new MessageQueue.IdleHandler() {
                @Override
                public boolean queueIdle() {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WMELog.i(TAG, starter + " context.startForegroundService call");
                        context.startForegroundService(serviceIntent);
                    }
                    return false;
                }
            });
        } else {
            WMELog.i(TAG, starter + " context.startService call");
            context.startService(serviceIntent);
        }
    }

    private static final String WM_NOTIFICATION_CHANNEL_ID = "wm_business_id";
    private static final String WM_NOTIFICATION_CHANNEL_NAME = "wm_business_name";

    @TargetApi(O)
    private static void setupNotificationChannel(NotificationManager notificationManager) {
        if(null == notificationManager) {
            return;
        }
        if (notificationManager.getNotificationChannel(WM_NOTIFICATION_CHANNEL_ID) == null) {
            NotificationChannel notificationChannel =
                    new NotificationChannel(WM_NOTIFICATION_CHANNEL_ID,
                            WM_NOTIFICATION_CHANNEL_NAME,
                            NotificationManager.IMPORTANCE_DEFAULT);
            try {
                notificationManager.createNotificationChannel(notificationChannel);
            } catch (Exception e) {
                WMELog.catchException(e);
            }
        }
    }

    /**
     * Make this service run in the foreground
     * https://developer.android.google.cn/guide/components/activities/process-lifecycle.html
     *
     * @param service
     */
    public static void startForegroundWithId(final String starter,@NonNull Service service, int notificationId) {
        WMELog.i(TAG, starter + " startForegroundWithId - SDK_INT:" + Build.VERSION.SDK_INT);
        if (service == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager manager = (NotificationManager) service.getSystemService(Context.NOTIFICATION_SERVICE);
                setupNotificationChannel(manager);

                Notification notification = new Notification();
                Notification.Builder builder = new Notification.Builder(service, WM_NOTIFICATION_CHANNEL_ID)
                        .setContentTitle("")
                        .setContentText("");
                notification = builder.build();
                WMELog.i(TAG, starter + " service.startForeground call");
                service.startForeground(notificationId, notification);
            }
            WMELog.i(TAG, starter + " service.startForeground not call");
        } catch (Throwable e) {
            WMELog.catchException(e);
        }
    }

    /**
     * Make this service run in the foreground
     * https://developer.android.google.cn/guide/components/activities/process-lifecycle.html
     *
     * @param service
     */
    public static void startForeground(final String starter,@NonNull Service service) {
        WMELog.i(TAG, starter + " startForeground - SDK_INT:" + Build.VERSION.SDK_INT);
        if (service == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager manager = (NotificationManager) service.getSystemService(Context.NOTIFICATION_SERVICE);
                setupNotificationChannel(manager);

                Notification notification = new Notification();
                Notification.Builder builder = new Notification.Builder(service, WM_NOTIFICATION_CHANNEL_ID)
                        .setContentTitle("")
                        .setContentText("");
                notification = builder.build();
                WMELog.i(TAG, starter + " service.startForeground call");
                service.startForeground(FOREGROUND_SERVICE_NOTIFICATION_ID, notification);
            }
            WMELog.i(TAG, starter + " service.startForeground not call");
        } catch (Throwable e) {
            WMELog.catchException(e);
        }
    }
}
