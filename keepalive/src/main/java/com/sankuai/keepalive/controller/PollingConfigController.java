package com.sankuai.keepalive.controller;

import android.app.Notification;
import android.content.Context;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/13.
 */

public class PollingConfigController {

    public static PollingConfigController sInstance = null;

    private static final int DEFAULT_POLLING_TIME = 5;
    private int mLoopTime = DEFAULT_POLLING_TIME;

    private boolean mOnePixelStrategy = false;
    private Notification mNotification;

    private boolean mImmediately = false;

    private PollingConfigController() {

    }

    public static PollingConfigController getInstance() {
        if (sInstance == null) {
            synchronized (PollingConfigController.class) {
                if (sInstance == null) {
                    sInstance = new PollingConfigController();
                }
            }
        }
        return sInstance;
    }

    public void updateLoopTime(int updatedTime) {
        if (updatedTime <= 0) {
            return;
        }

        mLoopTime = updatedTime;
    }

    public int getLoopTimeSecond() {
        return mLoopTime;
    }

    public void setOnePixelStrategy(boolean onePixelStrategy) {
        mOnePixelStrategy = onePixelStrategy;
    }

    public boolean getOnePixelStrategy() {
        return mOnePixelStrategy;
    }

    public boolean isForeground() {
        return true;
    }

    public void setForegroundNotification(Notification notification) {
        mNotification = notification;
    }

    public Notification getForegroundNotification(Context context) {
        return mNotification;
    }

    public void setInitPollingImmediately(boolean immediately) {
        mImmediately = immediately;
    }

    public boolean getInitPollingImmediately() {
        return mImmediately;
    }
}
