package com.sankuai.meituan.keepalive.wrapper;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.KeepAliveManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class KeepAliveStrategy {
    private static MasterLocator sMasterLocator;

    protected static void setOnPixelStrategy(boolean strategy) {
        KeepAliveManager.getInstance().setEnableKeepAliveActivity(strategy);
    }

    private static boolean sPollingSchedulerGuard = false;
    public static boolean getPollingSchedulerGuard() {
        return sPollingSchedulerGuard;
    }
    protected static void setGuardStrategy(boolean enable) {
        sPollingSchedulerGuard = enable;
    }

    private static boolean sPollingLocator = false;
    public static boolean getPollingLocator() {
        return sPollingLocator;
    }
    protected static void setLocatorStrategy(boolean enable) {
        sPollingLocator = enable;
    }

    protected static void setMtLocator(MasterLocator masterLocator) {
        sMasterLocator = masterLocator;
    }

    public static MasterLocator getMasterLocator() {
        return sMasterLocator;
    }
}
