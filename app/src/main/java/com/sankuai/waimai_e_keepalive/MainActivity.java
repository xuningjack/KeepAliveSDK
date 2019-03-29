package com.sankuai.waimai_e_keepalive;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.support.v4.app.NotificationCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;

import com.sankuai.keepalive.strategy.KeepAliveConfig;
import com.sankuai.keepalive.strategy.KeepAliveStrategy;
import com.sankuai.keepalive.strategy.WMBKeepAliveManager;

public class MainActivity extends AppCompatActivity {

    PollingBroadcastReceiver mPollingBroadcastReceiver;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Intent intent = new Intent(this, MainActivity.class);
        Notification notification = getDefaultBuilder(this).setLargeIcon(null)
                .setWhen(0)
                .setContentTitle("美团外卖商家版保活demo运行中")
                .setContentIntent(PendingIntent.getActivity(this, 1000, intent, PendingIntent.FLAG_UPDATE_CURRENT))
                .build();

        WMBKeepAliveManager.getInstance().init(this.getApplication());
        WMBKeepAliveManager.getInstance().setKeepAliveConfig(new KeepAliveConfig.Builder().
                setHeartBeatIntervalSecond(5000).
                build());

        WMBKeepAliveManager.getInstance().setKeepAliveStrategy(new KeepAliveStrategy.Builder().
                setDaemonGuardStrategy(true).
                setOnePixelStrategy(true).
                setForegroundNotification(notification).build());

        WMBKeepAliveManager.getInstance().start();

        mPollingBroadcastReceiver = new PollingBroadcastReceiver();
        LocalBroadcastManager.getInstance(this).registerReceiver(mPollingBroadcastReceiver, new IntentFilter(WMBKeepAliveManager.ACTION_POLLING_JOB));

    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(mPollingBroadcastReceiver);

    }

    public NotificationCompat.Builder getDefaultBuilder(Context context) {
        Bitmap iconBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.ic_launcher);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context)
                .setDefaults(Notification.DEFAULT_LIGHTS)
                .setLargeIcon(iconBitmap)
                .setContentTitle("")
                .setContentText("")
                .setSmallIcon(context.getApplicationInfo().icon)
                .setAutoCancel(true)
                .setWhen(System.currentTimeMillis());
        return builder;
    }
}
