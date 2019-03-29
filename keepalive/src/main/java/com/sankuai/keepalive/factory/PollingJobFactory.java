package com.sankuai.keepalive.factory;

import android.content.Intent;
import android.os.Bundle;

import com.sankuai.keepalive.polling.JobPendingIntentFactory;
import com.sankuai.keepalive.strategy.WMBKeepAliveManager;


/**
 * Created by shen on 17/5/9.
 */

public class PollingJobFactory implements JobPendingIntentFactory {
    @Override
    public Intent createPendingIntent(int jobId, Bundle extraData) {
        Intent intent = new Intent();
        intent.setAction(WMBKeepAliveManager.ACTION_POLLING_JOB);
        return intent;
    }
}