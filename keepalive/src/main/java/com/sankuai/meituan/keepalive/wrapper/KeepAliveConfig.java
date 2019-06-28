package com.sankuai.meituan.keepalive.wrapper;

import android.content.Context;

import com.sankuai.meituan.keepalive.polling.JobServiceCompat;
import com.sankuai.meituan.keepalive.util.MtPollingSpConstant;
import com.sankuai.wme.sp.MtSPManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class KeepAliveConfig {
    public static void setHeartBeatInterval(Context context, int jobId, long intervalMillis) {
        JobServiceCompat.startScheduleJob(context, jobId, intervalMillis);
    }

    public static void setAppNotificationTitle(String name) {
        MtSPManager.getInstance().putString(MtPollingSpConstant.NOTIFICATION_TITLE, name);
    }

    public static String getAppNotificationTitle() {
        return MtSPManager.getInstance().getString(MtPollingSpConstant.NOTIFICATION_TITLE);
    }

    public static void setAppNotificationContent(String content) {
        MtSPManager.getInstance().putString(MtPollingSpConstant.NOTIFICATION_CONTENT, content);
    }

    public static String getAppNotificationContent() {
        return MtSPManager.getInstance().getString(MtPollingSpConstant.NOTIFICATION_CONTENT);
    }
}
