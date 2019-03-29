package com.sankuai.keepalive.strategy;

import android.app.Notification;

import com.sankuai.keepalive.monitor.MtSPOrderConstants;
import com.sankuai.keepalive.sp.MtSPManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/3/28.
 */

public class KeepAliveConfig {

    public void setHeartBeatInterval(long ms) {
        MtSPManager.getInstance().putLong(MtSPOrderConstants.HEART_BEAT_INTERVAL, ms);
    }

    /**
     * 获取轮询心跳时间间隔，默认1分钟
     * @return
     */
    public long getHeartBeatInterval() {
        return MtSPManager.getInstance().getLong(MtSPOrderConstants.HEART_BEAT_INTERVAL, 6000);
    }

    public static class Builder {
        private long mHeartBeatInterval;
        public Builder() {
        }

        public Builder setHeartBeatIntervalSecond(long ms) {
            mHeartBeatInterval = ms;
            return this;
        }

        public KeepAliveConfig build() {
            KeepAliveConfig keepAliveConfig = new KeepAliveConfig();
            if (mHeartBeatInterval > 0) {
                keepAliveConfig.setHeartBeatInterval(mHeartBeatInterval);
            }
            return keepAliveConfig;
        }
    }
}
