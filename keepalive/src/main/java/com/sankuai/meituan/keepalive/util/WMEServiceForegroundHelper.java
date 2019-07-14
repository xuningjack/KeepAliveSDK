package com.sankuai.meituan.keepalive.util;

/*该类是ServiceForegroundHelper的拷贝，讲其中的notification作为了参数，为商家端所使用*/

import android.annotation.TargetApi;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.MessageQueue;
import android.provider.Settings;
import android.support.annotation.NonNull;

import com.sankuai.meituan.keepalive.KeepAliveUtils;

import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_CHANNEL_ID;

/**
 * Created by liuxin on 18/5/16.
 */

public class WMEServiceForegroundHelper {
    public static final int FOREGROUND_SERVICE_NOTIFICATION_ID = -37201;
    private static final String TAG = "WMEServiceForegroundHelper";

    /**
     * 兼容Android8.0，使用该方法替代 {@link Context#startService(Intent)}
     * Android 8.0 不允许其创建后台服务的情况下使用startService()，否则抛出IllegalStateException。
     * https://developer.android.google.cn/about/versions/oreo/android-8.0-changes.html#back-all
     *
     * @param context
     * @param serviceIntent 启动service所需的Intent
     */
    public static void startService(final String starter, @NonNull final Context context, @NonNull final Intent serviceIntent) {
        KeepAliveUtils.logI(TAG, starter + " startService call - SDK_INT:" + Build.VERSION.SDK_INT);
        if (context == null || serviceIntent == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getMainLooper().myQueue().addIdleHandler(new MessageQueue.IdleHandler() {
                @Override
                public boolean queueIdle() {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        KeepAliveUtils.logI(TAG, starter + " context.startForegroundService call");
                        context.startForegroundService(serviceIntent);
                    }
                    return false;
                }
            });
        } else {
            KeepAliveUtils.logI(TAG, starter + " context.startService call");
            context.startService(serviceIntent);
        }
    }


    /**
     * Make this service run in the foreground
     * https://developer.android.google.cn/guide/components/activities/process-lifecycle.html
     *
     * @param service
     */
    public static void startForegroundWithId(final String starter, @NonNull Service service, int notificationId) {
        startForegroundWithId(starter,service,notificationId,WM_NORMAL_NOTIFICATION_CHANNEL_ID);
    }

    public static void startForegroundWithId(final String starter, @NonNull Service service, int notificationId,String channelId) {
        KeepAliveUtils.logI(TAG, starter + " startForegroundWithId - SDK_INT:" + Build.VERSION.SDK_INT);
        if (service == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager manager = (NotificationManager) service.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannelHelper.createNotificationChannel(service.getApplicationContext(), manager, channelId);

                Notification notification = buildNotification(service,channelId);
                //保护异常 notificationId = 0 替换FOREGROUND_SERVICE_NOTIFICATION_ID
                if (0 == notificationId) {
                    notificationId = FOREGROUND_SERVICE_NOTIFICATION_ID;
                }
                service.startForeground(notificationId, notification);
            } else {
            }
        } catch (Throwable e) {
            KeepAliveUtils.logE(e);
        }
    }

    /**
     * Make this service run in the foreground
     * https://developer.android.google.cn/guide/components/activities/process-lifecycle.html
     *
     * @param service
     */
    public static void startForeground(final String starter, @NonNull Service service) {
        KeepAliveUtils.logI(TAG, starter + " startForeground - SDK_INT:" + Build.VERSION.SDK_INT);
        if (service == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager manager = (NotificationManager) service.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannelHelper.createNotificationChannel(service.getApplicationContext(), manager, WM_NORMAL_NOTIFICATION_CHANNEL_ID);

                Notification notification = buildNotification(service);
                service.startForeground(FOREGROUND_SERVICE_NOTIFICATION_ID, notification);
                KeepAliveUtils.logI(TAG, starter + " service.startForeground call");
            } else {
                KeepAliveUtils.logI(TAG, starter + " service.startForeground not call");
            }
        } catch (Throwable e) {
            KeepAliveUtils.logE(e);
        }
    }

    @TargetApi(Build.VERSION_CODES.O)
    private static Notification buildNotification(@NonNull Service service) {
        return buildNotification(service,WM_NORMAL_NOTIFICATION_CHANNEL_ID);
    }

    @TargetApi(Build.VERSION_CODES.O)
    private static Notification buildNotification(@NonNull Service service,String channelId) {
        Context context  = service.getApplicationContext();
        Intent runningIntent = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        runningIntent.setData(Uri.fromParts("package",
                context.getPackageName(), null));
        PendingIntent pi = PendingIntent.getActivity(context, 0, runningIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder builder = new Notification.Builder(service, channelId)
                .setContentTitle(KeepAliveUtils.getAppNotificationTitle())
                .setContentText(KeepAliveUtils.getAppNotificationContent())
                .setSmallIcon(context.getApplicationInfo().icon)
                .setContentIntent(pi);
        return builder.build();
    }
}

