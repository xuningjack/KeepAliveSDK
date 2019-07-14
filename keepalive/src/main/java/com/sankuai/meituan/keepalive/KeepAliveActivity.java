package com.sankuai.meituan.keepalive;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.support.annotation.Keep;
import android.support.annotation.NonNull;
import android.support.v4.content.LocalBroadcastManager;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Window;
import android.view.WindowManager;



/**
 * Created by shen on 17/3/24.
 * 1像素保活Activity
 */
@Keep
public class KeepAliveActivity extends Activity {

    private static final String FINISH_ACTION = "com.sankuai.meituan.ACTION_EXIT_KEEP_ALIVE_ACTIVITY";
    protected BroadcastReceiver mExitBroadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            KeepAliveUtils.logI("onReceive ACTION_EXIT_KEEP_ALIVE_ACTIVITY");
            KeepAliveActivity.this.finish();
        }
    };

    private final static long MIN_START_LOCK_TIME_INTERVAL = 5 * 60 * 1000;

    private LocalBroadcastManager mBroadcastManager;

    public static void start(Context context) {
        if (context == null) {
            return;
        }
        ComponentName componentName = new ComponentName(context.getPackageName(), KeepAliveActivity.class.getName());
        Intent intent = new Intent();
        intent.setComponent(componentName);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(intent);
        } catch (Exception e) {
            PackageManager packageManager = context.getPackageManager();

            int enableState = packageManager == null ? -1 : packageManager.getComponentEnabledSetting(componentName);
            String info = "start KeepAliveActivity error:" + e.toString() + " enableState:" + enableState + " pkg:" + context.getPackageName();
            KeepAliveUtils.logI(info);

            if (packageManager != null) {
                packageManager.setComponentEnabledSetting(componentName, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            }
            try {
                context.startActivity(intent);
                KeepAliveUtils.logI("start KeepAliveActivity success again");
            } catch (Exception e1) {
                KeepAliveUtils.logI("start KeepAliveActivity fail again");
            }
        }

    }

    public static ScreenBroadcastReceiver registerScreenBroadcastReceiver(Context context) {
        KeepAliveUtils.logI("registerScreenBroadcastReceiver");
        ScreenBroadcastReceiver screenBroadcastReceiver = new ScreenBroadcastReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(Intent.ACTION_SCREEN_OFF);
        intentFilter.addAction(Intent.ACTION_SCREEN_ON);
        intentFilter.addAction(Intent.ACTION_USER_PRESENT);

        safeRegisterBroadcastReceiver(context, screenBroadcastReceiver, intentFilter);

        return screenBroadcastReceiver;
    }

    public static void safeRegisterBroadcastReceiver(Context context, BroadcastReceiver broadcastReceiver, IntentFilter intentFilter) {
        try {
            context.getApplicationContext().registerReceiver(broadcastReceiver, intentFilter);
        } catch (Exception e) {
        }
    }

    public static void safeUnRegisterBroadcastReceiver(Context context, BroadcastReceiver broadcastReceiver) {
        try {
            context.getApplicationContext().unregisterReceiver(broadcastReceiver);
        } catch (Exception e) {
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setGravity(Gravity.LEFT | Gravity.TOP);
        WindowManager.LayoutParams params = window.getAttributes();
        params.x = 0;
        params.y = 0;
        params.height = 0;
        params.width = 0;
        window.setAttributes(params);

        try {
            mBroadcastManager = LocalBroadcastManager.getInstance(this);
            mBroadcastManager.registerReceiver(mExitBroadcastReceiver, new IntentFilter(FINISH_ACTION));
        } catch (Exception e) {
            finish();//退出广播注册失败则finish
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            mBroadcastManager.unregisterReceiver(mExitBroadcastReceiver);
        } catch (Exception e) {
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            finish();
        }
        return false;
    }

    public static class ScreenBroadcastReceiver extends BroadcastReceiver {

        @Override
        public void onReceive(final Context context, Intent intent) {
            String action = intent.getAction();
            KeepAliveUtils.logI("onReceive :" + action);
            switch (action) {
                case Intent.ACTION_USER_PRESENT:
                case Intent.ACTION_SCREEN_ON:
                    //亮屏时finishActivity
                    try {
                        LocalBroadcastManager.getInstance(context).sendBroadcast(new Intent(FINISH_ACTION));
                    } catch (Exception e) {
                        KeepAliveUtils.logE(e);
                    }
                    break;
                case Intent.ACTION_SCREEN_OFF:
                    //黑屏时启动透明Activity保活
                    KeepAliveActivity.start(context);
                    break;
                default:
                    break;
            }
        }
    }

//    @Override
//    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
//        PermissionHandler.onRequestPermissionsResult(requestCode, permissions, grantResults, this);
//    }

}
