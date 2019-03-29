package com.sankuai.keepalive.base;

import android.annotation.TargetApi;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;


import static android.os.Build.VERSION_CODES.O;
import static com.sankuai.keepalive.base.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.keepalive.base.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_IMPORTANCE;
import static com.sankuai.keepalive.base.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.keepalive.base.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_IMPORTANCE;

/**
 * Created by jinhui on 2018/12/28.
 */

public class NotificationChannelHelper {

    /**
     * 呼吸灯：需要Default及以上优先级
     * 震动：需要Default及以上优先级
     * 声音：需要Default及以上优先级
     */
    public interface NotificationConstant {
        /**
         * 通用channel,普通业务，低优先级，无提示灯,无震动，无声音
         */
        String WM_NORMAL_NOTIFICATION_CHANNEL_ID = "wm_notification_normal";
        int WM_NORMAL_NOTIFICATION_IMPORTANCE = NotificationManager.IMPORTANCE_MIN;

        /**
         * 轮询或后台service，低优先级，也均无
         */
        String WM_POLL_NOTIFICATION_CHANNEL_ID = "wm_notification_poll";
        int WM_POLL_NOTIFICATION_IMPORTANCE = NotificationManager.IMPORTANCE_MIN;
    }

    @TargetApi(O)
    public static void createNotificationChannel(String channelId) {
        NotificationManager manager = (NotificationManager) CommonConfig.getApplication().getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel(manager, channelId);
    }

    public static void createNotificationChannel(NotificationManager notificationManager, String channelId) {
        if (null == notificationManager) {
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (notificationManager.getNotificationChannel(channelId) == null) {
                    NotificationChannel notificationChannel;
                    switch (channelId) {
                        case WM_POLL_NOTIFICATION_CHANNEL_ID:
                            notificationChannel = new NotificationChannel(WM_POLL_NOTIFICATION_CHANNEL_ID,
                                    "wm_keep_alive",
                                    WM_POLL_NOTIFICATION_IMPORTANCE);
                            notificationChannel.setSound(null, null);
                            break;
                        case WM_NORMAL_NOTIFICATION_CHANNEL_ID:
                        default:
                            notificationChannel = new NotificationChannel(WM_NORMAL_NOTIFICATION_CHANNEL_ID,
                                    "wm_keep_alive",
                                    WM_NORMAL_NOTIFICATION_IMPORTANCE);
                            notificationChannel.setSound(null, null);
                            break;
                    }
                    notificationManager.createNotificationChannel(notificationChannel);
                }
            }
        } catch (Exception e) {
            WMELog.catchException(e);
        }
    }

}

