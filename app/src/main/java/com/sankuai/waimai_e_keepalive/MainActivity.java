package com.sankuai.waimai_e_keepalive;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.support.v4.app.NotificationCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;
import android.util.Log;

import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.polling.JobServiceCompat;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;
import com.sankuai.meituan.keepalive.wrapper.WMBKeepAliveManager;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    PollingBroadcastReceiver mPollingBroadcastReceiver;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

//        CommonConfig.init(getApplication(), 15, 0, "123", getPackageName());
//        Logan.init(getContext(), CommonConfig.APPID);
//        MTLocator.getInstance().init(CommonConfig.getApplication());

        mPollingBroadcastReceiver = new PollingBroadcastReceiver();
        LocalBroadcastManager.getInstance(this).registerReceiver(mPollingBroadcastReceiver, new IntentFilter(IPolling.ACTION_POLLING_JOB));


        KeepAliveStrategy.setGuardStrategy(true);
        KeepAliveStrategy.setLocatorStrategy(true);
//        KeepAliveStrategy.setMtLocator(MTLocator.getInstance().getMasterLocator());
        KeepAliveStrategy.setOnPixelStrategy(true);

        WMBKeepAliveManager.init(this, getPackageName(), IPolling.JOB_ID_POLLING, IPolling.ACTION_POLLING_JOB, new KeepAliveManager.IKeepAliveConfig() {
            @Override
            public Notification getForegroundNotification(Context context) {
                //自定义前台服务Notification样式
                try {
                    NotificationCompat.Builder builder = getDefaultBuilder(context, "POLLING");
                    Notification notification = builder.setLargeIcon(null)
                            .setWhen(0)
                            .setContentTitle("美团外卖商家版运行中")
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
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        Log.i(TAG, "startPollingOnAppStart processName:" + processName);
                        if (getContext().getPackageName().equals(processName)) {
//                            if (AccountUserCenter.checkLogin()) {
                            Log.i(TAG, "startPollingOnAppStart");
                            long intervalMillis = 5000;
                            JobServiceCompat.startScheduleJob(getContext(), IPolling.JOB_ID_POLLING, intervalMillis);
//                            } else {
//                                Log.i(TAG,"startPollingOnAppStart not login");
//                            }
                        }
                    }
                }, 5000L);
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
                return "美团外卖商家";
            }

            @Override
            public String getNotificationContent() {
                return "美团外卖商家版运行中";
            }
        }, new KeepAliveManager.ILogConfig() {
            @Override
            public void i(String tag, String log) {
                Log.i(tag, log);
            }

            @Override
            public void e(String tag, Throwable e) {
                Log.e(tag, e.getMessage());
            }
        });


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
    public void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(mPollingBroadcastReceiver);

    }
    
    public Context getContext() {
        return this;
    }
}
