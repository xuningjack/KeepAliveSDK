package com.sankuai.keepalive.strategy;

import android.app.Application;
import android.content.Context;

import com.dianping.networklog.Logan;
import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.factory.PollingJobFactory;
import com.sankuai.keepalive.polling.JobServiceCompat;
import com.sankuai.keepalive.sp.MtSPManager;

/**
 * Created by shen on 17/3/24.
 * 所有进程初始化时都调用
 */

public class WMBKeepAliveManager {
    public static final String TAG = "WMBKeepAliveManager";

    int JOB_ID_POLLING = 1;

    public static final String ACTION_POLLING_JOB = "com.sankuai.keepalive.ACTION_POLLING_JOB";

    private static WMBKeepAliveManager sInstance = null;

    private Context mContext = null;
    private KeepAliveActivity.ScreenBroadcastReceiver mScreenBroadcastReceiver;

    private KeepAliveStrategy mKeepAliveStrategy;

    private KeepAliveConfig mKeepAliveConfig;

    public static int target;

    private WMBKeepAliveManager() {
    }

    public static WMBKeepAliveManager getInstance() {
        if (sInstance == null) {
            synchronized (WMBKeepAliveManager.class) {
                if (sInstance == null) {
                    sInstance = new WMBKeepAliveManager();
                }
            }
        }
        return sInstance;
    }

    public void init(Application application) {
        CommonConfig.init(application);
        MtSPManager.getInstance().init(CommonConfig.getContext());
        mContext = application.getApplicationContext();
        Logan.init(mContext);
        target = application.getApplicationInfo().targetSdkVersion;

        JobServiceCompat.registerJobWorker(CommonConfig.getContext(), JOB_ID_POLLING, new PollingJobFactory());
    }

    public void setKeepAliveStrategy(KeepAliveStrategy keepAliveStrategy) {
        mKeepAliveStrategy = keepAliveStrategy;
        if (mKeepAliveStrategy != null && mKeepAliveStrategy.isPixelStrategyEnable()) {
            mScreenBroadcastReceiver = KeepAliveActivity.registerScreenBroadcastReceiver(mContext);
        }
    }

    public void setKeepAliveConfig(KeepAliveConfig keepAliveConfig) {
        mKeepAliveConfig = keepAliveConfig;
    }

    public void setHeartBeatInterval(long ms) {
        if (mKeepAliveConfig != null) {
            mKeepAliveConfig.setHeartBeatInterval(ms);
            start();
        }
    }

    public KeepAliveConfig getKeepAliveConfig() {
        return mKeepAliveConfig;
    }

    public KeepAliveStrategy getKeepAliveStrategy() {
        return mKeepAliveStrategy;
    }

    public void start() {
        long intervalMillis = mKeepAliveConfig.getHeartBeatInterval();
        JobServiceCompat.startScheduleJob(CommonConfig.getContext(), JOB_ID_POLLING, intervalMillis);
    }

    public void stop() {
        if (mKeepAliveStrategy.isPixelStrategyEnable()) {
            KeepAliveActivity.safeUnRegisterBroadcastReceiver(mContext, mScreenBroadcastReceiver);
            mScreenBroadcastReceiver = null;
        }
        JobServiceCompat.stopScheduleAllJob(mContext);
        sInstance = null;
    }

    public boolean isPollingService() {
        return true;
    }

}
