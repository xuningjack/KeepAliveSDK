package com.sankuai.waimai_e_keepalive;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.support.v4.app.NotificationCompat;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;

import com.sankuai.keepalive.KeepAliveSdkUtil;
import com.sankuai.keepalive.controller.PollingConfigController;
import com.sankuai.keepalive.strategy.KeepAliveNotificationUtil;

public class MainActivity extends AppCompatActivity {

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
        PollingConfigController.getInstance().setForegroundNotification(notification);
        PollingConfigController.getInstance().setOnePixelStrategy(true);
        PollingConfigController.getInstance().updateLoopTime(10);
        KeepAliveSdkUtil.init(this.getApplication(), this.getPackageName());

        KeepAliveNotificationUtil.checkGrantNotificationPermission(this, new KeepAliveNotificationUtil.CheckGrantNotificationListener() {

            @Override
            public boolean shouldShowGrantNotificationGuide() {
                return true;
            }

            @Override
            public void onShowGrantNotificationGuide(Runnable runnable) {
                runnable.run();
            }
        }, this.getPackageName());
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
