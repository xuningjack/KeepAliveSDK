package com.sankuai.keepalive.strategy;

import android.app.Notification;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/3/28.
 */

public class KeepAliveStrategy {
    private boolean mOnePixelStrategy = false;
    private boolean mDaemonGuardStrategy = false;
    private Notification mNotification;


    public void enablePixelStrategy(boolean onPixelStrategy) {
        mOnePixelStrategy = onPixelStrategy;
    }

    public void enableDaemonGuardStrategy(boolean daemonGuardStrategy) {
        mDaemonGuardStrategy = daemonGuardStrategy;
    }


    public boolean isPixelStrategyEnable() {
        return mOnePixelStrategy;
    }

    public boolean isDaemonGuardStrategy() {
        return mDaemonGuardStrategy;
    }

    public void setForegroundNotification(Notification notification) {
        mNotification = notification;
    }

    public Notification getNotification() {
        return mNotification;
    }

    public static class Builder {
        private boolean mOnePixelStrategy = false;
        private boolean mDaemonGuardStrategy = false;
        private Notification mNotification;

        public Builder() {

        }

        public Builder setOnePixelStrategy(boolean onePixelStrategy) {
            mOnePixelStrategy = onePixelStrategy;
            return this;
        }

        public Builder setDaemonGuardStrategy(boolean daemonGuardStrategy) {
            mDaemonGuardStrategy = daemonGuardStrategy;
            return this;
        }

        public Builder setForegroundNotification(Notification notification) {
            mNotification = notification;
            return this;
        }

        public KeepAliveStrategy build() {
            KeepAliveStrategy keepAliveStrategy = new KeepAliveStrategy();
            keepAliveStrategy.setForegroundNotification(mNotification);
            keepAliveStrategy.enablePixelStrategy(mOnePixelStrategy);
            keepAliveStrategy.enableDaemonGuardStrategy(mDaemonGuardStrategy);
            return keepAliveStrategy;
        }
    }
}
