package com.sankuai.keepalive;

import android.app.Application;
import android.app.Notification;
import android.content.Context;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.controller.PollingConfigController;
import com.sankuai.keepalive.factory.PollingJobFactory;
import com.sankuai.keepalive.monitor.IPolling;
import com.sankuai.keepalive.polling.JobServiceCompat;
import com.sankuai.keepalive.strategy.KeepAliveManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/14.
 */

public class KeepAliveSdkUtil {
    public static void init(Application context, String processName) {
        CommonConfig.init(context);
        KeepAliveManager.getInstance().init(CommonConfig.getContext(), new KeepAliveManager.IKeepAliveConfig() {
            @Override
            public Notification getForegroundNotification(Context context) {
                return PollingConfigController.getInstance().getForegroundNotification(context);
            }

            @Override
            public boolean isEnableGrantNotification(String processName) {
                return CommonConfig.getContext().getPackageName().equals(processName);
            }

            @Override
            public void startPollingOnAppStart(String processName) {
                if (PollingConfigController.getInstance().getInitPollingImmediately()) {
                    long intervalMillis = PollingConfigController.getInstance().getLoopTimeSecond() * 1000;
                    JobServiceCompat.startScheduleJob(CommonConfig.getContext(), IPolling.JOB_ID_POLLING, intervalMillis);
                }
            }

            @Override
            public String getPollingProcessName() {
                return CommonConfig.getContext().getPackageName();
            }
        }, processName);

        if (KeepAliveManager.getInstance().isPollingService()) {
            JobServiceCompat.registerJobWorker(CommonConfig.getContext(), IPolling.JOB_ID_POLLING, new PollingJobFactory());
        }
    }
}
