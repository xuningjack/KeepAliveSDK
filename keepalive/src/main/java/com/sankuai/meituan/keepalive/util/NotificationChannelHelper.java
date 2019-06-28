package com.sankuai.meituan.keepalive.util;

import android.annotation.TargetApi;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;

import com.sankuai.keepalive.R;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveConfig;
import com.sankuai.wme.chainmonitor.ChainMonitorManager;
import com.sankuai.wme.chainmonitor.info.ChainCompleteReportInfo;
import com.sankuai.wme.common.CommonConfig;
import com.sankuai.wme.utils.WMELog;

import static android.os.Build.VERSION_CODES.O;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.VIBRATE;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_IMPORTANCE;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_IMPORTANCE;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_SOUND_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_SOUND_NOTIFICATION_IMPORTANCE;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_VIBRATE_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_VIBRATE_NOTIFICATION_IMPORTANCE;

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

        /**
         * 震动的channel，带提示灯，不带声音，低优先级，设置页可设置是否震动
         */
        String WM_VIBRATE_NOTIFICATION_CHANNEL_ID = "wm_notification_vibrate";
        int WM_VIBRATE_NOTIFICATION_IMPORTANCE = NotificationManager.IMPORTANCE_DEFAULT;
        long[] VIBRATE = {0, 1000};

        /**
         * 声音的channel，带提示灯，不带震动，默认优先级
         */
        String WM_SOUND_NOTIFICATION_CHANNEL_ID = "wm_notification_sound";
        int WM_SOUND_NOTIFICATION_IMPORTANCE = NotificationManager.IMPORTANCE_DEFAULT;
    }

    public static void deleteNotificationByChannel(NotificationManager manager, String channelId) {
        if (manager != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    manager.deleteNotificationChannel(channelId);
                }
            } catch (Exception e) {
                WMELog.catchException(e);
            }
        }
    }

    @TargetApi(O)
    public static void createNotificationChannel() {
        NotificationManager manager = (NotificationManager) CommonConfig.getApplication().getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel(manager, WM_NORMAL_NOTIFICATION_CHANNEL_ID);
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
                                    KeepAliveConfig.getAppNotificationTitle(),
                                    WM_POLL_NOTIFICATION_IMPORTANCE);
                            notificationChannel.setSound(null, null);
                            break;
                        case WM_SOUND_NOTIFICATION_CHANNEL_ID:
                            notificationChannel = new NotificationChannel(WM_SOUND_NOTIFICATION_CHANNEL_ID,
                                    KeepAliveConfig.getAppNotificationTitle() + CommonConfig.getApplication().getString(R.string.wm_notification_channel_sound),
                                    WM_SOUND_NOTIFICATION_IMPORTANCE);
                            notificationChannel.enableLights(true);
                            notificationChannel.setLightColor(Color.GREEN);
                            break;
                        case WM_VIBRATE_NOTIFICATION_CHANNEL_ID:
                            notificationChannel = new NotificationChannel(WM_VIBRATE_NOTIFICATION_CHANNEL_ID,
                                    KeepAliveConfig.getAppNotificationTitle() + CommonConfig.getApplication().getString(R.string.wm_notification_channel_vibrate),
                                    WM_VIBRATE_NOTIFICATION_IMPORTANCE);
                            notificationChannel.enableLights(true);
                            notificationChannel.setLightColor(Color.GREEN);
                            notificationChannel.enableVibration(true);
                            notificationChannel.setVibrationPattern(VIBRATE);
                            notificationChannel.setSound(null, null);
                            break;
                        case WM_NORMAL_NOTIFICATION_CHANNEL_ID:
                        default:
                            notificationChannel = new NotificationChannel(WM_NORMAL_NOTIFICATION_CHANNEL_ID,
                                    KeepAliveConfig.getAppNotificationTitle() + CommonConfig.getApplication().getString(R.string.wm_notification_channel_normal),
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

    public static void getChannelPriority(String channelId) {
        NotificationManager manager = (NotificationManager) CommonConfig.getApplication().getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (manager.getNotificationChannel(channelId) != null) {
                    NotificationChannel channel = manager.getNotificationChannel(channelId);
                    int priority = channel.getImportance();
                    if (priority != NotificationManager.IMPORTANCE_MIN && priority != NotificationManager.IMPORTANCE_LOW) {
                        ChainMonitorManager.reportNormal(new ChainCompleteReportInfo(CommonSnifferConstants.NOTIFICATION_CHANNEL,
                                CommonSnifferConstants.POLLING_NOTIFICATION_CHANNEL, CommonSnifferConstants.POLLING_CHANNEL_IMPORTANCE_NORMAL, String.valueOf(priority)));
                    } else {
                        ChainMonitorManager.reportException(new ChainCompleteReportInfo(CommonSnifferConstants.NOTIFICATION_CHANNEL,
                                CommonSnifferConstants.POLLING_NOTIFICATION_CHANNEL, CommonSnifferConstants.POLLING_CHANNEL_IMPORTANCE_UNNORMAL, String.valueOf(priority)));
                    }
                }
            }
        } catch (Exception e) {
            WMELog.catchException(e);
        }
    }
}

