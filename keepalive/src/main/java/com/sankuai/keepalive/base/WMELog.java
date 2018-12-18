package com.sankuai.keepalive.base;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.util.Log;

import com.dianping.networklog.Logan;
import com.sankuai.keepalive.BuildConfig;

import java.lang.reflect.InvocationTargetException;
import java.text.SimpleDateFormat;
import java.util.Calendar;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/13.
 * debug版本
 * e/i：写本地,log
 * d: 写本地,log
 * v: 不写本地，log
 *
 * release版本
 * e/i:写本地
 * d:none
 * v：none
 */

public class WMELog {
    public static final String TAG_REQUEST = "WaiMaiE_Request";

    private static final String LOG_TAG = "WaiMaiELog";

    private static final String DEFAULT_TAG = "WaiMaiE";

    private static final String LOG_E_STACK_ST = "\nStackTrace:\n";

    private static final int KWMELogMinElements = 5;

    private static final int KWMELogE = 0;
    private static final int KWMELogI = 2;
    private static final int KWMELogD = 3;
    private static final int WM_LOG_V = 4;

    /**
     * 写文件开关，防止Logan不稳定造成大面积崩溃
     */
    private static boolean sEnableWriteToFile = true;

    public static boolean isDebugMode() {
//        return BuildConfig.DEBUG;
        return true;
    }

    public static int printLog(String tag, int type, String msg, Object... args) {
        if (!isDebugMode() && (type == KWMELogD || type == WM_LOG_V)) {
            return -1;
        }

        if (msg != null) {
            if (args != null && args.length > 0) {
                msg = String.format(msg, args);
            }
            if (tag == null) {
                tag = LOG_TAG;
            }
            if (isDebugMode()) {
                if (type == KWMELogE) {
                    Log.e(tag, msg);
                } else if (type == KWMELogI) {
                    Log.i(tag, msg);
                } else if (type == KWMELogD) {
                    Log.d(tag, msg);
                } else if (type == WM_LOG_V){
                    Log.v(tag, msg);
                    return 0;
                }
            }
            writeToFile(type, tag + ":" + msg);
        }


        return 0;
    }

    public static int e(String tag, Throwable e) {
        return e(tag, getTraceFromException(e));
    }

    public static int e(String tag, String msg, Object... args) {
        return printLog(tag, KWMELogE, msg, args);
    }

    /**release 的情况下会使用点评的sdk打印log*/
    public static int i(String tag, String msg, Object... args) {
        return printLog(tag, KWMELogI, msg, args);
    }

    public static int d(String tag, String msg, Object... args) {
        return printLog(tag, KWMELogD, msg, args);
    }

    public static int v(String tag, String msg, Object... args) {
        return printLog(tag, WM_LOG_V, msg, args);
    }

    public static int e(Throwable e) {
        if (e instanceof InvocationTargetException) {
            e = ((InvocationTargetException) e).getTargetException();
        }
        return e(e == null ? null : e.getMessage());
    }

    public static int e(String msg) {
        return e(getTag(), msg);
    }

    /**release 的情况下会使用点评的sdk打印log*/
    public static int i(String msg) {
        return i(getTag(), msg);
    }

    public static int d(String msg) {
        return d(getTag(), msg);
    }

    public static int v(String message){
        return v(getTag(), message);
    }

    public static int catchException(Throwable e) {
        return catchException(getTag(), e);
    }

    public static int catchException(String tag, Throwable e) {
        if (e instanceof InvocationTargetException) {
            Throwable targetException = ((InvocationTargetException) e).getTargetException();
            if (targetException != null) {
                e = targetException;
            }
        }
        if (e == null) {
            return 0;
        }
        return printLog(tag, KWMELogE, "%s,%s,%s", e.toString(), LOG_E_STACK_ST, getTraceFromException(e));
    }

    public static String getTraceFromException(Throwable e) {
        String trace = "";
        if (e == null) {
            return trace;
        }
        StackTraceElement[] elements = e.getStackTrace();
        for (int i = 0; i < elements.length; i++) {
            trace = trace + elements[i].toString() + '\n';
        }
        return trace;
    }

    private static void writeToFile(int type, String log) {
        if (sEnableWriteToFile) {
            if (type == KWMELogE) {
                Logan.w(log, Logan.CRASH_LOG);
            } else {
                Logan.w(log, Logan.CODE_LOG);
            }
        }
    }

    /**
     * 主动上报，大部分问题需要查前一天的情况，因此上报2天的日志
     * @param uuid
     */
    public static void uploadLog(String uuid) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        long time = System.currentTimeMillis();
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(time);
        calendar.add(Calendar.DAY_OF_MONTH, -1);
        Logan.s(new String[]{sdf.format(calendar.getTimeInMillis()), sdf.format(time)}, uuid);
    }

    public static void enableWriteToFile(boolean enable) {
        sEnableWriteToFile = enable;
    }

    /**
     * 业务里面只增加进入方法体埋点
     * @param tag
     */
    public static void addEnterLog(@NonNull String tag) {
        i(tag, "come in");
    }

    /**
     * 业务里面只增加离开方法体埋点
     * @param tag
     */
    public static void addLeaveLog(@NonNull String tag) {
        i(tag, "come out");
    }


    private static String getTag() {
        return DEFAULT_TAG;
    }

    @NonNull
    public static String getExceptionDesc(@Nullable Throwable e) {
        if (e == null) {
            return "";
        }
        return "msg:" + e.toString() + " stackTrace:" + WMELog.getTraceFromException(e);
    }

}
