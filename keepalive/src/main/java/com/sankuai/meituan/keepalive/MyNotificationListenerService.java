package com.sankuai.meituan.keepalive;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import com.sankuai.meituan.keepalive.util.WMEServiceForegroundHelper;
import com.sankuai.wme.utils.WMELog;

import java.lang.reflect.Method;

/**
 * Created by shen on 17/8/3.
 */

@SuppressLint({"NewApi", "OverrideAbstract"})
public class MyNotificationListenerService extends NotificationListenerService {
    private static final String TAG = "ListenerService";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        WMEServiceForegroundHelper.startForeground(TAG,this);
        return super.onStartCommand(intent, flags, startId);
    }

    public void onCreate() {
        super.onCreate();
        /*因为@SuppressLint该服务之前lint一直没有扫描出来，调用startForeground不会再出现异常*/
        WMEServiceForegroundHelper.startForeground(TAG,this);
        clearMemory();
    }

    public void onListenerConnected() {
        WMELog.d(TAG, "onListenerConnected");
    }

    public void onNotificationPosted(StatusBarNotification sbn) {
        WMELog.d(TAG, "onNotificationPosted");
    }

    public void onNotificationRemoved(StatusBarNotification sbn) {
        WMELog.d(TAG, "onNotificationRemoved");
    }

    public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap) {
        WMELog.d(TAG, "onNotificationRemoved sbn");
    }

    public void onNotificationPosted(StatusBarNotification sbn, RankingMap rankingMap) {
        WMELog.d(TAG, "onNotificationPosted sbn");
    }

    private void clearMemory() {
        try {
            Class clazz = Class.forName("com.sankuai.meituan.meituanwaimaibusiness.base.AppApplication");
            Method method = clazz.getMethod("clearMemory");
            method.setAccessible(true);
            method.invoke(getApplication());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}