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

import com.sankuai.meituan.aspectj.annotation.PermissionPassedOrExit;
import com.sankuai.meituan.keepalive.util.MtPollingSpConstant;
import com.sankuai.meituan.meituanwaimaibusiness.util.ExitManager;
import com.sankuai.wme.common.CommonConfig;
import com.sankuai.wme.sp.MtSPManager;
import com.sankuai.wme.thread.ThreadManager;
import com.sankuai.wme.utils.WMELog;

import meituan.permission.PermissionHandler;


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
            WMELog.i("onReceive ACTION_EXIT_KEEP_ALIVE_ACTIVITY");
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
            WMELog.i(info);

            if (packageManager != null) {
                packageManager.setComponentEnabledSetting(componentName, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            }
            try {
                context.startActivity(intent);
                WMELog.i("start KeepAliveActivity success again");
            } catch (Exception e1) {
                WMELog.i("start KeepAliveActivity fail again");
            }
        }

    }

    public static ScreenBroadcastReceiver registerScreenBroadcastReceiver(Context context) {
        WMELog.i("registerScreenBroadcastReceiver");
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
        ExitManager.getInstance().addActivity(this);
        doCreate();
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

    @PermissionPassedOrExit
    public void doCreate(){

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ExitManager.getInstance().removeActivity(this);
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
            WMELog.i("onReceive :" + action);
            switch (action) {
                case Intent.ACTION_USER_PRESENT:
                case Intent.ACTION_SCREEN_ON:
                    //亮屏时finishActivity
                    try {
                        LocalBroadcastManager.getInstance(CommonConfig.getContext()).sendBroadcast(new Intent(FINISH_ACTION));
                    } catch (Exception e) {
                        WMELog.catchException(e);
                    }
                    break;
                case Intent.ACTION_SCREEN_OFF:
                    //黑屏时启动透明Activity保活
                    if (KeepAliveManager.getInstance().mEnableLockScreen) {
                        long lastStartLockActivityTimeStamp = MtSPManager.getInstance().getLong(MtPollingSpConstant.LAST_SCREEN_TIME_STAMP, 0l);
                        long currentTimeStamp = System.currentTimeMillis();
                        if (currentTimeStamp - lastStartLockActivityTimeStamp > MIN_START_LOCK_TIME_INTERVAL) { //锁屏时间大于5分钟，才启动锁屏页面
                            MtSPManager.getInstance().putLong(MtPollingSpConstant.LAST_SCREEN_TIME_STAMP, currentTimeStamp);
//                            PoiInfo poiInfo = PoiManager.getInstance().getPoiInfo();
//                            if (poiInfo != null && poiInfo.status == PoiInfoController.POI_STATUS_OPEN && AccountUserCenter.checkLogin()) {
                                ThreadManager.getInstance().postDelay(ThreadManager.ThreadType.UI, new Runnable() { //延迟1秒启动
                                    @Override
                                    public void run() {
                                        try {
                                            KeyguardManager km = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
                                            String text = km.inKeyguardRestrictedInputMode() ? "screen close" : "screen active";
                                            WMELog.i("KeepAliveActivity", "text: " + text);
                                            if (km.inKeyguardRestrictedInputMode()) { //当前为锁屏的状态
                                                WMELog.i("KeepAliveActivity", "onReceive:screen close ");
                                                //判断是否锁屏
                                                Intent lockIntent = new Intent(context, LockGuardMessageActivity.class);
                                                //在广播中启动Activity的context可能不是Activity对象，所以需要添加NEW_TASK的标志，否则启动时可能会报错。
                                                lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                                context.startActivity(lockIntent); //启动显示锁屏消息的activity
                                            }
                                        } catch (Exception e) {
                                            WMELog.catchException(e);
                                        }
                                    }
                                }, 1000);
                            }
                        }
//                    }
                    KeepAliveActivity.start(context);
                    break;
                default:
                    break;
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        PermissionHandler.onRequestPermissionsResult(requestCode, permissions, grantResults, this);
    }

    protected String getNetWorkTag() {
        return getClass().getName();
    }
}
