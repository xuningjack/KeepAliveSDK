package com.sankuai.meituan.keepalive.wrapper;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.util.MtPollingSpConstant;
import com.sankuai.wme.sp.MtSPManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public class KeepAliveStrategy {
    private static MasterLocator sMasterLocator;

    public static void setOnPixelStrategy(boolean strategy) {
        if (strategy) {
            MtSPManager.getInstance().putInt(MtPollingSpConstant.ONE_PIXEL_KEEPALIVE_SWITCH, 1);
        } else {
            MtSPManager.getInstance().putInt(MtPollingSpConstant.ONE_PIXEL_KEEPALIVE_SWITCH, 0);
        }
    }

    public static void setGuardStrategy(boolean strategy) {
        if (strategy) {
            MtSPManager.getInstance().putInt(MtPollingSpConstant.KEY_POLLING_SCHEDULER_GUARD, 1);
        } else {
            MtSPManager.getInstance().putInt(MtPollingSpConstant.KEY_POLLING_SCHEDULER_GUARD, 0);
        }
    }

    public static void setLocatorStrategy(boolean strategy) {
        if (strategy) {
            MtSPManager.getInstance().putInt(MtPollingSpConstant.KEY_POLLING_LOCATOR, 1);
        } else {
            MtSPManager.getInstance().putInt(MtPollingSpConstant.KEY_POLLING_LOCATOR, 0);
        }
    }

    public static void setMtLocator(MasterLocator masterLocator) {
        sMasterLocator = masterLocator;
    }

    public static MasterLocator getMasterLocator() {
        return sMasterLocator;
    }
}
