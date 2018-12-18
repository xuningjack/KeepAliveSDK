package com.sankuai.waimai_e_keepalive;

import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;

import com.sankuai.keepalive.KeepAliveSdkUtil;
import com.sankuai.keepalive.strategy.KeepAliveNotificationUtil;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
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
}
