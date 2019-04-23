package com.sankuai.meituan.keepalive.wrapper;

import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.factory.PollingJobFactory;
import com.sankuai.meituan.keepalive.polling.JobServiceCompat;
import com.sankuai.wme.common.CommonConfig;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class WMBKeepAliveManager {
    /**
     *  任意进程启动时都调用
     * @param processName
     */
    public static void init(String processName, int jobId, String action, KeepAliveManager.IKeepAliveConfig config) {
        KeepAliveManager.getInstance().init(CommonConfig.getContext(), config, processName);

        if (KeepAliveManager.getInstance().isPollingService()) {
            JobServiceCompat.registerJobWorker(CommonConfig.getContext(), jobId, new PollingJobFactory(action));
        }
    }
}
