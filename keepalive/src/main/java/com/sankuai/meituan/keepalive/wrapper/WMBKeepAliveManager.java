package com.sankuai.meituan.keepalive.wrapper;

import android.app.Activity;
import android.content.Context;

import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.KeepAliveNotificationUtil;
import com.sankuai.meituan.keepalive.polling.JobManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class WMBKeepAliveManager {

    /**
     *  任意进程启动时都调用
     */
    public static void init(Context context, IKeepAliveConfig config, IKeepAliveCallback logConfig, KeepAliveStrategy keepAliveStrategy) {
        KeepAliveManager.getInstance().init(context, config,  logConfig, keepAliveStrategy);
    }

    public static KeepAliveStrategy getKeepAliveStrategy() {
        return KeepAliveManager.getInstance().getKeepAliveStrategy();
    }

    public static IKeepAliveConfig getKeepAliveConfig() {
        return KeepAliveManager.getInstance().getKeepAliveConfig();
    }

    public static IKeepAliveCallback getLogConfig() {
        return KeepAliveManager.getInstance().getKeepAliveCallback();
    }

    /**
     * 启动某个任务，支持多进程
     * @param context
     * @param jobId
     * @param intervalMillis
     */
    public static void start(Context context, int jobId, long intervalMillis) {
//        JobServiceCompat.startScheduleJob(context, jobId, intervalMillis);
        JobManager.startScheduleJob(context, jobId, intervalMillis);
    }

    /**
     * 停止所有任务，支持多进程
     * @param context
     */
    public static void stop(Context context) {
        JobManager.stopScheduleAllJob(context);
    }

    /**
     * 检查并获取通知栏权限，可在Activity任意时机调用
     * @param activity
     * @param requestCode startActivityForResult code
     */
    public static void requestGrantNotificationPermission(final Activity activity, int requestCode) {
        KeepAliveNotificationUtil.requestGrantNotificationPermission(activity, requestCode);
    }

    public static boolean isAlreadyGrantNotificationPermission(Context context) {
        return KeepAliveNotificationUtil.isGrantNotificationPermission(context);
    }

    /**
     * 根据任务id停止轮询
     * @param context
     * @param jobId
     */
    public static void stop(Context context, int jobId) {
        JobManager.stopPollingByJobId(context, jobId);
    }
}
