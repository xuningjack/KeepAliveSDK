package com.sankuai.meituan.keepalive;

import android.app.Application;
import android.app.Notification;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import com.sankuai.meituan.keepalive.util.TopAppUtil;
import com.sankuai.meituan.keepalive.wrapper.IKeepAliveConfig;
import com.sankuai.meituan.keepalive.wrapper.ILogConfig;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;

/**
 * Created by shen on 17/3/24.
 * 所有进程初始化时都调用
 */

public class KeepAliveManager {
    public static final String TAG = "KeepAliveManager";

    private static KeepAliveManager sInstance = null;

    private Context mContext = null;
    //是否启用1像素保活
    private boolean mEnableKeepAliveActivity = false;


    private String mProcessName;
    private KeepAliveActivity.ScreenBroadcastReceiver mScreenBroadcastReceiver;
    private IKeepAliveConfig mKeepAliveConfig;
    private ILogConfig mLogConfig;
    private KeepAliveStrategy mKeepAliveStrategy;
    private boolean mInit = false;
    private Handler mPollingHandler;

    private KeepAliveManager() {
        new HandlerThread("polling") {
            @Override
            protected void onLooperPrepared() {
                super.onLooperPrepared();
                mPollingHandler = new Handler(getLooper());
            }
        }.start();
    }

    public static KeepAliveManager getInstance() {
        if (sInstance == null) {
            synchronized (KeepAliveManager.class) {
                if (sInstance == null) {
                    sInstance = new KeepAliveManager();
                }
            }
        }
        return sInstance;
    }

    public void init(Context context, String processName, IKeepAliveConfig keepAliveConfig, @NonNull ILogConfig logConfig, KeepAliveStrategy keepAliveStrategy) {
        mContext = context.getApplicationContext();
        mProcessName = processName;
        mKeepAliveConfig = keepAliveConfig;
        this.mLogConfig = logConfig;
        this.mKeepAliveStrategy = keepAliveStrategy;
        mLogConfig.i(TAG, "KeepAliveManager init");

        //1像素保活
        mEnableKeepAliveActivity = KeepAliveUtils.isOnePixelKeepAliveEnable();
        if (isPollingService()) {
            if (mEnableKeepAliveActivity) {
                mScreenBroadcastReceiver = KeepAliveActivity.registerScreenBroadcastReceiver(mContext);
            }
        }

        TopAppUtil.addWhiteList(KeepAliveActivity.class.getName());
        TopAppUtil.registerActivityMonitor((Application) context.getApplicationContext());

        mInit = true;
        KeepAliveNotificationUtil.startPollingOnAppStart(processName);
    }

    public void setEnableKeepAliveActivity(Context context, boolean enable) {
        mEnableKeepAliveActivity = enable;
        if (!mInit) {
            return;
        }
        if (enable && mScreenBroadcastReceiver != null) {
            return;
        } else if (!enable && mScreenBroadcastReceiver == null) {
            return;
        } else if (enable) {
            mScreenBroadcastReceiver = KeepAliveActivity.registerScreenBroadcastReceiver(mContext);
        } else {
            KeepAliveActivity.startFinish(context);
            KeepAliveActivity.safeUnRegisterBroadcastReceiver(mContext, mScreenBroadcastReceiver);
            mScreenBroadcastReceiver = null;
        }
    }

    public void onDestroy() {
        mLogConfig.i(TAG, "KeepAliveManager onDestroy");
        if (mScreenBroadcastReceiver != null) {
            KeepAliveActivity.safeUnRegisterBroadcastReceiver(mContext, mScreenBroadcastReceiver);
            mScreenBroadcastReceiver = null;
        }

        sInstance = null;
    }

    public IKeepAliveConfig getKeepAliveConfig() {
        return mKeepAliveConfig;
    }

    /**
     * 不确定是否初始化完成，@Nullable
     * @return
     */
    public @Nullable ILogConfig getLogConfig() {
        return mLogConfig;
    }

    public KeepAliveStrategy getKeepAliveStrategy() {
        return mKeepAliveStrategy;
    }

    public boolean isPollingService() {
        if (mContext != null && mKeepAliveConfig != null) {
            return (mKeepAliveConfig.getPollingProcessName()).equals(mProcessName);
        }

        return false;
    }

    public void postJob(Runnable runnable) {
        if (mPollingHandler != null) {
            mPollingHandler.post(runnable);
        } else if (!KeepAliveUtils.isReleaseMode()) {
            throw new RuntimeException("PollingHandler is null");
        } else {
            KeepAliveUtils.logE(TAG, new RuntimeException("PollingHandler is null"));
        }
    }

}
