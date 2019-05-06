package com.sankuai.meituan.keepalive;

import android.app.Notification;
import android.content.Context;

import com.dianping.base.push.pushservice.util.ROMUtils;
import com.sankuai.meituan.keepalive.util.MtPollingSpConstant;
import com.sankuai.wme.sp.MtSPManager;
import com.sankuai.wme.utils.WMELog;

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

    private KeepAliveManager() {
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

    public void init(Context context, IKeepAliveConfig keepAliveConfig, String processName) {
        WMELog.i(TAG, "KeepAliveManager init");
        mContext = context.getApplicationContext();
        mKeepAliveConfig = keepAliveConfig;
        mProcessName = processName;


        if (isPollingService()) {
            if (MtSPManager.getInstance().getInt(MtPollingSpConstant.ONE_PIXEL_KEEPALIVE_SWITCH, 0) == 1
                    && !ROMUtils.isHuawei()) {
                mEnableKeepAliveActivity = true;
            } else {
                mEnableKeepAliveActivity = false;
            }
            if (mEnableKeepAliveActivity) {
                mScreenBroadcastReceiver = KeepAliveActivity.registerScreenBroadcastReceiver(mContext);
            }
        }
        KeepAliveNotificationUtil.checkNeedStartPolling(processName);
    }

    public void onDestroy() {
        WMELog.i(TAG, "KeepAliveManager onDestroy");
        if (mScreenBroadcastReceiver != null) {
            KeepAliveActivity.safeUnRegisterBroadcastReceiver(mContext, mScreenBroadcastReceiver);
            mScreenBroadcastReceiver = null;
        }

        sInstance = null;
    }

    public IKeepAliveConfig getKeepAliveConfig() {
        return mKeepAliveConfig;
    }

    public boolean isPollingService() {
        if (mContext != null && mKeepAliveConfig != null) {
            return (mKeepAliveConfig.getPollingProcessName()).equals(mProcessName);
        }

        return false;
    }

    public interface IKeepAliveConfig {
        Notification getForegroundNotification(Context context);

        boolean isEnableGrantNotification(String processName);

        void startPollingOnAppStart(String processName);

        String getPollingProcessName();
    }

}
