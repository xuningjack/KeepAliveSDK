package com.sankuai.meituan.keepalive.wrapper;

import android.app.Activity;
import android.content.Context;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.KeepAliveNotificationUtil;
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
    public static void init(Context context, String processName, int jobId, String action, IKeepAliveConfig config, ILogConfig logConfig, KeepAliveStrategy keepAliveStrategy) {
        KeepAliveManager.getInstance().init(context, processName, config,  logConfig, keepAliveStrategy);

        JobServiceCompat.registerJobWorker(context, jobId, new PollingJobFactory(action));
    }

    public static KeepAliveStrategy getKeepAliveStrategy() {
        return KeepAliveManager.getInstance().getKeepAliveStrategy();
    }

    public static IKeepAliveConfig getKeepAliveConfig() {
        return KeepAliveManager.getInstance().getKeepAliveConfig();
    }

    public static ILogConfig getLogConfig() {
        return KeepAliveManager.getInstance().getLogConfig();
    }

    /**
     * 启动某个任务，支持多进程
     * @param context
     * @param jobId
     * @param intervalMillis
     */
    public static void start(Context context, int jobId, long intervalMillis) {
        JobServiceCompat.startScheduleJob(context, jobId, intervalMillis);
    }

    /**
     * 停止所有任务，支持多进程
     * @param context
     */
    public static void stop(Context context) {
        JobServiceCompat.stopScheduleAllJob(context);
    }

    /**
     * 检查并获取通知栏权限，可在Activity任意时机调用
     * @param activity
     * @param listener
     * @param processName 当前所在进程
     */
    public static void checkGrantNotificationPermission(final Activity activity, KeepAliveNotificationUtil.CheckGrantNotificationListener listener, String processName) {
        KeepAliveNotificationUtil.checkGrantNotificationPermission(activity, listener, processName);
    }

    // TODO: syh 2019-07-15 支持停止单个任务
//    public static void stop(Context context, int jobId) {
//        
//    }
}
