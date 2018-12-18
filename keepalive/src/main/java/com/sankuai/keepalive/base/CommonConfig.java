package com.sankuai.keepalive.base;

import android.app.Application;
import android.content.Context;

import com.sankuai.keepalive.BuildConfig;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/13.
 */

public class CommonConfig {
    private static Application sApp;

    public static void init(Application context) {
        sApp = context;
    }

    public static boolean isDebug() {
        return BuildConfig.DEBUG;
    }

    public static Application getApplication() {
        if (null == sApp) {
            throw new IllegalArgumentException("context cannot be null in getApplication method!!! check is init");
        }
        return sApp;
    }

    public static Context getContext() {
        return getApplication().getApplicationContext();
    }
}
