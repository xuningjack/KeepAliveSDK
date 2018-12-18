package com.sankuai.keepalive.factory;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.monitor.IPolling;
import com.sankuai.keepalive.polling.JobPendingIntentFactory;


/**
 * Created by shen on 17/5/9.
 */

public class PollingJobFactory implements JobPendingIntentFactory {
    @Override
    public PendingIntent createPendingIntent(int jobId, Bundle extraData) {
        Context context = CommonConfig.getApplication();
        Intent intent = new Intent();
        intent.setAction(IPolling.ACTION_POLLING_JOB);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 100, intent, PendingIntent.FLAG_UPDATE_CURRENT);

        return pendingIntent;
    }
}