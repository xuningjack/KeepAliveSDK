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
import android.os.UserHandle;
import android.provider.Settings;
import android.support.annotation.NonNull;

import com.sankuai.keepalive.R;
import com.sankuai.wme.common.CommonConfig;
import com.sankuai.wme.utils.WMELog;

import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_CHANNEL_ID;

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
        WMELog.i(TAG, starter + " startForegroundWithId - SDK_INT:" + Build.VERSION.SDK_INT);
        if (service == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager manager = (NotificationManager) service.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannelHelper.createNotificationChannel(manager, channelId);

                Notification notification = buildNotification(service,channelId);
                //保护异常 notificationId = 0 替换FOREGROUND_SERVICE_NOTIFICATION_ID
                if (0 == notificationId) {
                    notificationId = FOREGROUND_SERVICE_NOTIFICATION_ID;
                }
                service.startForeground(notificationId, notification);
            } else {
            }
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
    public static void startForeground(final String starter, @NonNull Service service) {
        WMELog.i(TAG, starter + " startForeground - SDK_INT:" + Build.VERSION.SDK_INT);
        if (service == null) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager manager = (NotificationManager) service.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannelHelper.createNotificationChannel(manager, WM_NORMAL_NOTIFICATION_CHANNEL_ID);

                Notification notification = buildNotification(service);
                service.startForeground(FOREGROUND_SERVICE_NOTIFICATION_ID, notification);
                WMELog.i(TAG, starter + " service.startForeground call");
            } else {
                WMELog.i(TAG, starter + " service.startForeground not call");
            }
        } catch (Throwable e) {
            WMELog.catchException(e);
        }
    }

    @TargetApi(Build.VERSION_CODES.O)
    private static Notification buildNotification(@NonNull Service service) {
        return buildNotification(service,WM_NORMAL_NOTIFICATION_CHANNEL_ID);
    }

    @TargetApi(Build.VERSION_CODES.O)
    private static Notification buildNotification(@NonNull Service service,String channelId) {
        Intent runningIntent = new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        runningIntent.setData(Uri.fromParts("package",
                CommonConfig.getApplication().getPackageName(), null));
        PendingIntent pi = PendingIntent.getActivity(CommonConfig.getApplication(), 0, runningIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder builder = new Notification.Builder(service, channelId)
                .setContentTitle(CommonConfig.getApplication().getResources().getString(R.string.wm_notification_channel))
                .setContentText(CommonConfig.getApplication().getResources().getString(R.string.wm_notification_channel_content))
                .setSmallIcon(CommonConfig.getApplication().getApplicationInfo().icon)
                .setContentIntent(pi);
        return builder.build();
    }
}

