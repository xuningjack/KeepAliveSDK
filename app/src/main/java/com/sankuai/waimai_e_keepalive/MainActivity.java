package com.sankuai.waimai_e_keepalive;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.support.v4.app.NotificationCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.support.v7.app.AppCompatActivity;
import android.util.Log;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.KeepAliveNotificationUtil;
import com.sankuai.meituan.keepalive.KeepAliveUtils;
import com.sankuai.meituan.keepalive.wrapper.IKeepAliveConfig;
import com.sankuai.meituan.keepalive.wrapper.ILogConfig;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;
import com.sankuai.meituan.keepalive.wrapper.WMBKeepAliveManager;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    PollingBroadcastReceiver mPollingBroadcastReceiver;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mPollingBroadcastReceiver = new PollingBroadcastReceiver();
        LocalBroadcastManager.getInstance(this).registerReceiver(mPollingBroadcastReceiver, new IntentFilter(IPolling.ACTION_POLLING_JOB));


        final String appName = getPackageManager().getApplicationLabel(getApplicationInfo()).toString();
        WMBKeepAliveManager.init(this, getPackageName(), IPolling.JOB_ID_POLLING, IPolling.ACTION_POLLING_JOB, new IKeepAliveConfig() {
            @Override
            public Notification getForegroundNotification(Context context) {
                //自定义前台服务Notification样式
                try {
                    NotificationCompat.Builder builder = getDefaultBuilder(context, "POLLING");
                    Notification notification = builder.setLargeIcon(null)
                            .setWhen(0)
                            .setContentTitle(KeepAliveUtils.getAppNotificationTitle())
                            .setContentText(KeepAliveUtils.getAppNotificationContent())
                            .setContentIntent(PendingIntent.getActivity(context, 1000, new Intent(context, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT))
                            .build();
                    return notification;
                } catch (Throwable e) {
                    //fix Caused by: java.lang.NullPointerException: Attempt to invoke interface method 'java.util.List android.os.IUserManager.getProfiles(int, boolean)' on a null object reference
                    //fix java.lang.NoSuchMethodError: No virtual method setRemoteInputHistory
                    Log.e(TAG, e.getMessage());
                    return null;
                }
            }

            @Override
            public boolean isEnableGrantNotification(final String processName) {
                //是否允许获取通知栏权限，可以云控
                return true;
            }

            @Override
            public void startPollingOnAppStart(final String processName) {
                if (getContext().getPackageName().equals(processName)) {
                    //主进程启动时，延时5秒启动轮询，若想不初始化就启动，实现空方法即可
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            long intervalMillis = 5000;
                            WMBKeepAliveManager.start(getContext(), IPolling.JOB_ID_POLLING, intervalMillis);
                        }
                    }, 5000L);
                }
            }

            @Override
            public String getPollingProcessName() {
                return getContext().getPackageName();
            }

            @Override
            public boolean isReleaseMode() {
                return true;
            }

            @Override
            public boolean enablePollingJobDeadLineSwitch() {
                return true;
            }

            @Override
            public String getNotificationTitle() {
                return appName;
            }

            @Override
            public String getNotificationContent() {
                return appName + "运行中";
            }
        }, new ILogConfig() {
            @Override
            public void i(String tag, String log) {
                Log.i(tag, log);
            }

            @Override
            public void e(String tag, Throwable e) {
                Log.e(tag, e.getMessage());
            }
        }, new KeepAliveStrategy() {
            @Override
            public boolean enableOnePixelKeepAlive() {
                return true;
            }

            @Override
            public boolean enableWakeupKeepAlive() {
                return true;
            }

            @Override
            public boolean enableLocationKeepAlive() {
                //setLocatorStrategy和setMtLocator配套使用，必须保证getMasterLocator是唯一的(单实例)才可以开启
                return false;
            }

            @Override
            public MasterLocator getMasterLocator() {
                return null;
            }
        });

        //获取系统通知栏权限
        WMBKeepAliveManager.checkGrantNotificationPermission(this, new KeepAliveNotificationUtil.CheckGrantNotificationListener() {
            @Override
            public boolean shouldShowGrantNotificationGuide() {
                return true;
            }

            @Override
            public void onShowGrantNotificationGuide(Runnable runnable) {
                runnable.run();
            }
        }, getPackageName());
    }

    private static NotificationCompat.Builder getDefaultBuilder(Context context, String channelId) {
        Bitmap iconBitmap = BitmapFactory.decodeResource(context.getResources(), context.getApplicationInfo().icon);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setDefaults(Notification.DEFAULT_LIGHTS)
                .setLargeIcon(iconBitmap)
                .setContentTitle("")
                .setContentText("")
                .setSmallIcon(context.getApplicationInfo().icon)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis());
        return builder;
    }

    @Override
    protected void onPause() {
        super.onPause();
        //动态更改1像素保活策略
        KeepAliveStrategy keepAliveStrategy = WMBKeepAliveManager.getKeepAliveStrategy();
        if (keepAliveStrategy != null) {
            boolean enable = ((int) (Math.random() * 10)) > 5;
            Log.i(TAG, "setOnePixelKeepAlive:" + enable);
            keepAliveStrategy.setOnePixelKeepAlive(this, enable);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(mPollingBroadcastReceiver);
    }
    
    public Context getContext() {
        return this;
    }
}
