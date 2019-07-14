package com.sankuai.meituan.keepalive.wrapper;

import android.content.Context;

import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.factory.PollingJobFactory;
import com.sankuai.meituan.keepalive.polling.JobServiceCompat;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class WMBKeepAliveManager {
    /**
     *  任意进程启动时都调用
     * @param processName
     */
    public static void init(Context context, String processName, int jobId, String action, KeepAliveManager.IKeepAliveConfig config, KeepAliveManager.ILogConfig logConfig) {
        KeepAliveManager.getInstance().init(context, processName, config,  logConfig);

        if (KeepAliveManager.getInstance().isPollingService()) {
            JobServiceCompat.registerJobWorker(context, jobId, new PollingJobFactory(action));
        }
    }

//    public static void setHeartBeatInterval(Context context, int jobId, long intervalMillis) {
//        JobServiceCompat.startScheduleJob(context, jobId, intervalMillis);
//    }
}
