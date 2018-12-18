package com.sankuai.keepalive.bean;


import com.sankuai.keepalive.sp.StoreKey;

/**
 * Created by guangwei on 16/12/7.
 */
@StoreKey(key = "com.sankuai.keepalive.bean.StateInfo")
public class StateInfo extends BaseBean<StateInfo> {
    public String stateAction;
    public boolean isForeground;
    public boolean isCharging;
    public boolean isIgnoringDoze;
    public boolean isScreenOn;
    public String networkType;
    public boolean isPowerSaveMode;
    public int wifiSleep;

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof StateInfo)) return false;
        StateInfo info = (StateInfo) o;
        return stateAction != null && stateAction.equals(info.stateAction)
                && isForeground == info.isForeground
                && isCharging == info.isCharging
                && isIgnoringDoze == info.isIgnoringDoze
                && isScreenOn == info.isScreenOn
                && networkType != null && networkType.equals(info.networkType)
                && wifiSleep == info.wifiSleep;
    }
}
