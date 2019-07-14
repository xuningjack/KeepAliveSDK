package com.sankuai.waimai_e_keepalive;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.sankuai.meituan.keepalive.KeepAliveUtils;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/18.
 */

public class PollingBroadcastReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (IPolling.ACTION_POLLING_JOB.equals(intent.getAction())) {
            KeepAliveUtils.logI("PollingBroadcastReceiver", "onReceive ACTION_POLLING_JOB");
        }
    }
}
