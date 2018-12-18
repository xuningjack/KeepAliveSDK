package com.sankuai.keepalive.util;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;

/**
 * Created by heuristic on 15-1-27.
 */
public class DeviceUtil {

    public static final String TAG = "DeviceUtil";

    public static boolean isScreenOn(Context context) {
        if (context == null) {
            return false;
        }
        try {
            PowerManager powerManager = (PowerManager) context.getApplicationContext().getSystemService(Context.POWER_SERVICE);
            if (powerManager == null) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 20) {
                return powerManager.isInteractive();
            } else {
                return powerManager.isScreenOn();
            }
        } catch (Exception e) {

        }
        return false;
    }

}
