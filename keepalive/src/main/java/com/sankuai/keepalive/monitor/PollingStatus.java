package com.sankuai.keepalive.monitor;

import com.sankuai.keepalive.bean.BaseBean;
import com.sankuai.keepalive.sp.StoreKey;

/**
 * Created by guangwei on 17/1/10.
 */
@StoreKey(key = "com.sankuai.keepalive.monitor.PollingStatus")
public class PollingStatus extends BaseBean<PollingStatus> {
    public int adjustCount;
    public int processKilledTimes;
    public int networkForbidTimes;
    public int networkOffTimes;
}
