package com.sankuai.meituan.keepalive.wrapper;

import android.content.Context;

import com.meituan.android.common.locate.MasterLocator;
import com.sankuai.meituan.keepalive.KeepAliveManager;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/22.
 */

public abstract class KeepAliveStrategy {
    /**
     * 动态关闭1像素保活
     * @param context
     * @param strategy
     */
    public void setOnePixelKeepAlive(Context context, boolean strategy) {
        KeepAliveManager.getInstance().setEnableKeepAliveActivity(context, strategy);
    }

    /**
     * 是否启动1像素保活
     * @return
     */
    public abstract boolean enableOnePixelKeepAlive();

    /**
     * 是否启动互拉保活
     * @return
     */
    public abstract boolean enableWakeupKeepAlive();

    public abstract boolean enableLocationKeepAlive();
    public abstract MasterLocator getMasterLocator();
}
