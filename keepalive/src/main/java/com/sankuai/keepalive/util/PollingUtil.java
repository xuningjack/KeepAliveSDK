package com.sankuai.keepalive.util;

import android.content.Context;

import com.sankuai.keepalive.controller.PollingConfigController;
import com.sankuai.keepalive.monitor.IPolling;
import com.sankuai.keepalive.polling.JobServiceCompat;
import com.sankuai.keepalive.polling.PollingMonitor;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/13.
 */

public class PollingUtil {
    public static final String TAG = "PollingUtil";

    public static final int POLLING_TYPE_BACKGROUND = IPolling.POLLING_TYPE_BACKGROUND;
    public static final int POLLING_TYPE_REFRESH = IPolling.POLLING_TYPE_REFRESH;
    /**
     * 点亮设备后拉单
     */
    public static final int POLLING_TYPE_BRIGHT = IPolling.POLLING_TYPE_BRIGHT;

    public static void startPolling(String tag, Context context, int pollingType) {
        PollingMonitor.onPollingStart(tag, pollingType);
        long intervalMillis = PollingConfigController.getInstance().getLoopTimeSecond() * 1000;
        JobServiceCompat.startScheduleJob(context, IPolling.JOB_ID_POLLING, intervalMillis);
    }

    public static void stopPolling(Context context) {
        JobServiceCompat.stopScheduleAllJob(context);
    }
}
