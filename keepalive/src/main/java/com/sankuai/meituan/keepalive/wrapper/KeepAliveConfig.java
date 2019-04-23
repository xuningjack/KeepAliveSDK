package com.sankuai.meituan.keepalive.wrapper;

import android.content.Context;

import com.sankuai.meituan.keepalive.polling.JobServiceCompat;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class KeepAliveConfig {
    public static void setHeartBeatInterval(Context context, int jobId, long intervalMillis) {
        JobServiceCompat.startScheduleJob(context, jobId, intervalMillis);
    }
}
