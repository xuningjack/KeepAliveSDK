package com.sankuai.waimai_e_keepalive;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.support.v4.app.NotificationCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;

import com.dianping.networklog.Logan;
import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.polling.JobServiceCompat;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveConfig;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;
import com.sankuai.meituan.keepalive.wrapper.WMBKeepAliveManager;
import com.sankuai.meituan.waimaib.account.user.AccountUserCenter;
import com.sankuai.wme.common.CommonConfig;
import com.sankuai.wme.constant.MtSPConstants;
import com.sankuai.wme.locator.MTLocator;
import com.sankuai.wme.sp.MtIPCSPManager;
import com.sankuai.wme.sp.MtSPManager;
import com.sankuai.wme.utils.NotificationUtil;
import com.sankuai.wme.utils.WMELog;

import static com.sankuai.wme.utils.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_CHANNEL_ID;

public class MainActivity extends AppCompatActivity {

    PollingBroadcastReceiver mPollingBroadcastReceiver;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        CommonConfig.init(getApplication(), 15, 0, "123", getPackageName());
        MtSPManager.getInstance().init(CommonConfig.getContext());
        Logan.init(CommonConfig.getContext(), CommonConfig.APPID);
//        MTLocator.getInstance().init(CommonConfig.getApplication());

        mPollingBroadcastReceiver = new PollingBroadcastReceiver();
        LocalBroadcastManager.getInstance(this).registerReceiver(mPollingBroadcastReceiver, new IntentFilter(IPolling.ACTION_POLLING_JOB));


        KeepAliveStrategy.setGuardStrategy(true);
        KeepAliveStrategy.setLocatorStrategy(true);
//        KeepAliveStrategy.setMtLocator(MTLocator.getInstance().getMasterLocator());
        KeepAliveStrategy.setOnPixelStrategy(true);

        KeepAliveConfig.setAppNotificationTitle("美团外卖商家");
        KeepAliveConfig.setAppNotificationContent("美团外卖商家版运行中");

        WMBKeepAliveManager.init(getPackageName(), IPolling.JOB_ID_POLLING, IPolling.ACTION_POLLING_JOB, new KeepAliveManager.IKeepAliveConfig() {
            @Override
            public Notification getForegroundNotification(Context context) {
                try {
                    NotificationCompat.Builder builder = NotificationUtil.getDefaultBuilder(context,WM_POLL_NOTIFICATION_CHANNEL_ID);
                    Notification notification = builder.setLargeIcon(null)
                            .setWhen(0)
                            .setContentTitle("美团外卖商家版运行中")
                            .setContentIntent(PendingIntent.getActivity(context, 1000, new Intent(context, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT))
                            .build();
                    return notification;
                } catch (Throwable e) {
                    //fix Caused by: java.lang.NullPointerException: Attempt to invoke interface method 'java.util.List android.os.IUserManager.getProfiles(int, boolean)' on a null object reference
                    //fix java.lang.NoSuchMethodError: No virtual method setRemoteInputHistory
                    if (CommonConfig.getIsDebugOrDevMode()) {
                        throw e;
                    }
                    WMELog.catchException(e);
                    return null;
                }
            }

            @Override
            public boolean isEnableGrantNotification(final String processName) {
                if (CommonConfig.getContext().getPackageName().equals(processName)) {
                    return true;
                } else {
                    return MtIPCSPManager.getInstance().getBoolean(MtSPConstants.KEY_NOTIFICATION_PERMISSION, false);
                }
            }

            @Override
            public void startPollingOnAppStart(final String processName) {
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        WMELog.i("startPollingOnAppStart processName:" + processName);
                        if (CommonConfig.getContext().getPackageName().equals(processName)) {
//                            if (AccountUserCenter.checkLogin()) {
                                WMELog.i("startPollingOnAppStart");
                                long intervalMillis = 5000;
                                JobServiceCompat.startScheduleJob(CommonConfig.getContext(), IPolling.JOB_ID_POLLING, intervalMillis);
//                            } else {
//                                WMELog.i("startPollingOnAppStart not login");
//                            }
                        } else {
                            if (AccountUserCenter.checkLoginByIPC()) {
                                long intervalMillis = 5000;
                                WMELog.i("startPollingOnAppStart startScheduleJob intervalMillis:" + intervalMillis + " processName:" + processName);
                                JobServiceCompat.startScheduleJob(CommonConfig.getContext(), IPolling.JOB_ID_POLLING, intervalMillis);
                            } else {
                                WMELog.i("startPollingOnAppStart not login processName:" + processName);
                            }
                        }
                    }
                }, 5000L);
            }

            @Override
            public String getPollingProcessName() {
                return CommonConfig.getContext().getPackageName();
            }
        });

    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(mPollingBroadcastReceiver);

    }
}
