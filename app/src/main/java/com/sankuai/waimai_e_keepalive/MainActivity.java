package com.sankuai.waimai_e_keepalive;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.support.v4.app.NotificationCompat;
import android.support.v7.app.AppCompatActivity;
import android.util.Log;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.KeepAliveUtils;
import com.sankuai.meituan.keepalive.wrapper.IKeepAliveCallback;
import com.sankuai.meituan.keepalive.wrapper.IKeepAliveConfig;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;
import com.sankuai.meituan.keepalive.wrapper.WMBKeepAliveManager;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int REQUEST_GRANT_NOTIFICATION_PERMISSION = 300;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        final String appName = getPackageManager().getApplicationLabel(getApplicationInfo()).toString();
        WMBKeepAliveManager.init(this, new IKeepAliveConfig() {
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
        }, new IKeepAliveCallback() {
            @Override
            public void i(String tag, String log) {
                Log.i(tag, log);
            }

            @Override
            public void e(String tag, Throwable e) {
                Log.e(tag, e.getMessage());
            }

            @Override
            public void initSuccess() {
                //初始化完成后可以立即启动轮询，也可以不启动
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        WMBKeepAliveManager.start(getContext(), 0, 5000);
                        //启动2个轮询任务
                        WMBKeepAliveManager.start(getContext(), 1, 7000);
                    }
                }, 5000L);
            }

            @Override
            public void onPollingJob(int jobId, long intervalMillis) {
                i("onPollingJob", "jobId:" + jobId + " intervalMillis:" + intervalMillis);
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
        WMBKeepAliveManager.requestGrantNotificationPermission(this, REQUEST_GRANT_NOTIFICATION_PERMISSION);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_GRANT_NOTIFICATION_PERMISSION) {
            if (WMBKeepAliveManager.isAlreadyGrantNotificationPermission(this)) {
                Log.d(TAG , "获取到通知栏权限");
            }
        }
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
    
    public Context getContext() {
        return this;
    }
}
