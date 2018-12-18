package com.sankuai.keepalive.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Created by shen on 17/4/11.
 */

public class PowerConnectedReceiver extends BroadcastReceiver {
    private static boolean sIsCharging = false;

    /**
     * 是否在充电，对连接USB安装应用的情况，可能不准
     * @return
     */
    public static boolean getIsCharging() {
        return sIsCharging;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        switch (intent.getAction()) {
            case Intent.ACTION_POWER_CONNECTED:
                sIsCharging = true;
                break;
            case Intent.ACTION_POWER_DISCONNECTED:
                sIsCharging = false;
                break;
            default:
                break;
        }
    }
}
