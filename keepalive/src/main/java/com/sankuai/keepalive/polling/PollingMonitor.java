package com.sankuai.keepalive.polling;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;

import com.google.gson.Gson;
import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;
import com.sankuai.keepalive.bean.StateInfo;
import com.sankuai.keepalive.controller.PollingConfigController;
import com.sankuai.keepalive.monitor.MtSPOrderConstants;
import com.sankuai.keepalive.monitor.PollingStatus;
import com.sankuai.keepalive.monitor.WmePollingSeedCode;
import com.sankuai.keepalive.receiver.PowerConnectedReceiver;
import com.sankuai.keepalive.sp.MtSPManager;
import com.sankuai.keepalive.strategy.TransparentActivity;
import com.sankuai.keepalive.util.DeviceUtil;
import com.sankuai.keepalive.util.NetworkUtil;
import com.sankuai.keepalive.util.PollingUtil;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/17.
 */

public class PollingMonitor {
    private static final int UNNORMAL_THRESHOLD = 1500;
    private static final int ALARM_ALIGN_THRESHOLD = 10 * 1000;

    private static int sFailTimes = 0;

    public static long sLastFailedTime = 0;

    public static int sGetOrderFailedTimes = 0;

    public static final int MAX_BRIGHT_DEVICE_TIMES = 5;

    private static final String STATE_NORMAL = "normal";
    private static String sCurState = STATE_NORMAL;

    private static final String STATE_NETWORK_OFF = WmePollingSeedCode.ACTION_NETWORK_OFF;
    private static final String STATE_NETWORK_FORBIDDEN = WmePollingSeedCode.ACTION_NETWORK_FORBID;

    private static final String STATE_ALARM_ALIGNED = WmePollingSeedCode.ACTION_ALARM_ADJUST;
    private static final String STATE_KILLED = WmePollingSeedCode.ACTION_PROCESS_KILLED;
    private static final String STATE_POWER_OFF = WmePollingSeedCode.ACTION_POWER_OFF;

    public static void onPollingSuccess(int pollingType) {
        WMELog.i(PollingUtil.TAG, "Polling succeed, pollingType:" + pollingType); //轮询正常
        sCurState = STATE_NORMAL;

        sFailTimes = 0;
        MtSPManager.getInstance().putLong(MtSPOrderConstants.KEY_POLLING_SUCCESS_TIME, SystemClock.elapsedRealtime());
    }

    public static void onPollingStart(String tag, int pollingType) {
        WMELog.i(PollingUtil.TAG, "Polling start, pollingType:" + pollingType);
        //保存同步时间
        MtSPManager.getInstance().putLong(MtSPOrderConstants.KEY_LAST_WAKE_TIME, SystemClock.elapsedRealtime());
        updateAndGetState(tag);

        MtSPManager.getInstance().putLong(MtSPOrderConstants.KEY_POLLING_TIME, SystemClock.elapsedRealtime());
        MtSPManager.getInstance().putBoolean(MtSPOrderConstants.KEY_LOGOUT_BY_USER, false);

        //可视化轮询工具
        long currentTime = System.currentTimeMillis();
        MtSPManager.getInstance().putLong(MtSPOrderConstants.KEY_LAST_POLLING_TIME, currentTime);
    }

    public static void onPollingFail(String tag, String errorMsg, int pollingType) {
        WMELog.i(PollingUtil.TAG, "Polling request error, pollingType:" + pollingType + " sFailTimes:" + sFailTimes);
        if (pollingType == PollingUtil.POLLING_TYPE_BRIGHT) {
            saveBrightDeviceNetwork(false);
        } else {
            checkBrightDevice();
        }
    }

    public static void updateAndGetState(String tag) {
        long lastPollingTime = MtSPManager.getInstance().getLong(MtSPOrderConstants.KEY_POLLING_TIME, 0l);
        int loopSecond = PollingConfigController.getInstance().getLoopTimeSecond();
        long curTime = SystemClock.elapsedRealtime();

        long timeSpace = curTime - lastPollingTime;

        if (curTime - lastPollingTime > 0 && curTime - lastPollingTime < UNNORMAL_THRESHOLD * loopSecond) {
            WMELog.i(PollingUtil.TAG, "schedule is normal"); //轮询调度正常
            reportPollingState(tag, STATE_NORMAL, timeSpace, null);

        } else {
            if (curTime - lastPollingTime < 0) {
                WMELog.i(PollingUtil.TAG, "schedule error, power off"); //轮询调度异常,手机关机
                sCurState = STATE_POWER_OFF;
                reportPollingState(tag, WmePollingSeedCode.ACTION_POWER_OFF, timeSpace, null);
            } else if (curTime - lastPollingTime < ALARM_ALIGN_THRESHOLD * loopSecond) {
                WMELog.i(PollingUtil.TAG, "schedule error, alarm is aligned"); //轮询调度异常,AlarmManager对齐
                sCurState = STATE_ALARM_ALIGNED;
                reportPollingState(tag, WmePollingSeedCode.ACTION_ALARM_ADJUST, timeSpace, null);
            } else {
                WMELog.i(PollingUtil.TAG, "schedule error, polling service was killed"); //轮询调度异常,进程被杀死
                sCurState = STATE_KILLED;
                reportPollingState(tag, WmePollingSeedCode.ACTION_PROCESS_KILLED, timeSpace, null);
            }
        }
        WMELog.i(PollingUtil.TAG, "updateAndGetState: " + sCurState);
    }


    public static void reportPollingState(String tag, String action, long spaceTime, String errorMsg) {
        try {
            StateInfo info = new StateInfo();
            String stateInfo = getStateInfoAndSaveStatus(spaceTime, errorMsg, info);
            info.stateAction = action;

            Object oldInfoObj = MtSPManager.getInstance().getJsonBean(StateInfo.class, null);
            boolean infoChanged = false;
            if (oldInfoObj != null) {
                StateInfo oldInfo = (StateInfo) oldInfoObj;
                if (!oldInfo.equals(info)) {
                    infoChanged = true;
                }
            } else {
                infoChanged = true;
            }

            MtSPManager.getInstance().saveJsonBean(info);

            if (infoChanged && !STATE_NORMAL.equals(action)) {
                String infoJson = new Gson().toJson(stateInfo);
                WMELog.i(PollingUtil.TAG, "State info has changed, report the state info: " + infoJson);
            } else {
                WMELog.i(PollingUtil.TAG, "State info not changed, do nothing");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String getStateInfoAndSaveStatus(long timeSpace, String errorMsg, StateInfo stateInfo) {
        StringBuilder sb = new StringBuilder();

        try {
            boolean isForeground = stateInfo.isForeground = PollingConfigController.getInstance().isForeground();
            sb.append("isForeground=");
            sb.append(isForeground);
            if (!isForeground) {
                PollingStatus pollingStatus = MtSPManager.getInstance().getJsonBean(PollingStatus.class, new PollingStatus());
                if (STATE_ALARM_ALIGNED.equals(stateInfo.stateAction)) {
                    pollingStatus.adjustCount++;
                } else if (STATE_KILLED.equals(stateInfo.stateAction)) {
                    pollingStatus.processKilledTimes++;
                } else if (STATE_NETWORK_FORBIDDEN.equals(stateInfo.stateAction)) {
                    pollingStatus.networkForbidTimes++;
                } else if (STATE_NETWORK_OFF.equals(stateInfo.stateAction)) {
                    pollingStatus.networkOffTimes++;
                }
                MtSPManager.getInstance().saveJsonBean(pollingStatus);
            }

            PowerManager pm = (PowerManager) CommonConfig.getContext().getSystemService(Context.POWER_SERVICE);

            sb.append(", isCharging=");
            stateInfo.isCharging = PowerConnectedReceiver.getIsCharging();
            sb.append(stateInfo.isCharging);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

                String packageName = CommonConfig.getContext().getPackageName();
                sb.append(", isIgnoringDoze=");
                if (pm != null) {
                    stateInfo.isIgnoringDoze = pm.isIgnoringBatteryOptimizations(packageName);
                    sb.append(stateInfo.isIgnoringDoze);
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT_WATCH) {
                sb.append(", isScreenOn=");
                if (pm != null) {
                    stateInfo.isScreenOn = pm.isInteractive();
                }
            } else {
                sb.append(", isScreenOn=");
                if (pm != null) {
                    stateInfo.isScreenOn = pm.isScreenOn();
                }
            }
            sb.append(stateInfo.isScreenOn);

            sb.append(", networkType=");
            stateInfo.networkType = NetworkUtil.getNetWorkType(CommonConfig.getContext());
            sb.append(stateInfo.networkType);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                sb.append(", isPowerSaveMode=");
                if (pm != null) {
                    stateInfo.isPowerSaveMode = pm.isPowerSaveMode();
                    sb.append(stateInfo.isPowerSaveMode);
                }
            }

            int sleep = stateInfo.wifiSleep = Settings.System.getInt(CommonConfig.getContext().getContentResolver(),
                    Settings.System.WIFI_SLEEP_POLICY);
            sb.append(", wifiSleep=");
            sb.append(sleep);
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!TextUtils.isEmpty(errorMsg)) {
            sb.append(", errorInfo=");
            sb.append(errorMsg);
        }

        if (timeSpace > 0) {
            sb.append(", timeSpace=");
            sb.append(timeSpace/1000);
        }

        String info = sb.toString();
        WMELog.i(PollingUtil.TAG, "Get current state, state info: " + info);

        return info;
    }


    private static boolean isPollingNormal() {
        PollingStatus pollingStatus = MtSPManager.getInstance().getJsonBean(PollingStatus.class, new PollingStatus());
        return pollingStatus.adjustCount < 3 && pollingStatus.networkForbidTimes < 3
                && pollingStatus.processKilledTimes < 1;
    }

    /**
     * 保存点亮设备后能否获取到网络的结果
     *
     * @param success
     * @return
     */
    private static void saveBrightDeviceNetwork(boolean success) {
        String curDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        String splitChar = "_";
        MtSPManager.getInstance().putString(MtSPOrderConstants.KEY_LAST_BRIGHT_DEVICE_NETWORK_RESULT, curDate + splitChar + success);
    }

    /**
     * 拉单失败时是否要点亮屏幕
     * 营业时间，5次拉单失败，或者距离上次失败超过15分钟
     * @return
     */
    private static boolean checkBrightDevice() {
        long tmpLastFailedTime = sLastFailedTime;
        sLastFailedTime = System.currentTimeMillis();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return false;
        }
        if (!isTodayBrightDeviceNetworkResult()) {
            //今天点亮失败则不点亮
            WMELog.i("isTodayBrightDeviceNetworkResult failed");
            return false;
        }

        sGetOrderFailedTimes++;
        boolean isScreenOn = DeviceUtil.isScreenOn(CommonConfig.getApplication());
        boolean failedTimesEnough = sGetOrderFailedTimes >= MAX_BRIGHT_DEVICE_TIMES;
        boolean failedTimeoutEnough = (tmpLastFailedTime > 0 && System.currentTimeMillis() - tmpLastFailedTime > 15 * 60_000L);
        WMELog.i("checkBrightDevice sGetOrderFailedTimes:" + sGetOrderFailedTimes + " isScreenOn:" + isScreenOn + " failedTimesEnough:" + failedTimesEnough + " failedTimeoutEnough:" + failedTimeoutEnough);
        if (!isScreenOn && (failedTimesEnough || failedTimeoutEnough)) {
            sGetOrderFailedTimes = 0;
            invokeDeviceAndTakeBright();
            return true;
        }
        return false;
    }

    /**
     * 点亮设备后能否获取网络，默认：true
     *
     * @return
     */
    private static boolean isTodayBrightDeviceNetworkResult() {
        String lasInvokeDeviceNetworkResult = MtSPManager.getInstance().getString(MtSPOrderConstants.KEY_LAST_BRIGHT_DEVICE_NETWORK_RESULT, "");
        WMELog.d(PollingUtil.TAG, "isTodayBrightDeviceNetworkResult:" + lasInvokeDeviceNetworkResult);
        if (!TextUtils.isEmpty(lasInvokeDeviceNetworkResult)) {
            String curDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
            String splitChar = "_";
            int splitIndex = lasInvokeDeviceNetworkResult.indexOf(splitChar);
            String date = lasInvokeDeviceNetworkResult.substring(0, splitIndex);
            if (curDate.equals(date)) {
                return Boolean.parseBoolean(lasInvokeDeviceNetworkResult.substring(splitIndex + 1));
            }
        }
        return true;
    }

    private static void invokeDeviceAndTakeBright() {
        WMELog.i(PollingUtil.TAG, "invokeDeviceAndTakeBright");
        PowerManager powerManager = (PowerManager) CommonConfig.getApplication().getSystemService(Context.POWER_SERVICE);
        if (powerManager != null) {
            PowerManager.WakeLock wakelock = powerManager.newWakeLock(PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.SCREEN_DIM_WAKE_LOCK, "invokeDeviceAndTakeBright");
            if (!wakelock.isHeld()) {
                wakelock.acquire(5 * 60_000L);
            }
        }

        TransparentActivity.startInvokeNetwork(CommonConfig.getApplication(), PollingUtil.POLLING_TYPE_BRIGHT);
    }
}
