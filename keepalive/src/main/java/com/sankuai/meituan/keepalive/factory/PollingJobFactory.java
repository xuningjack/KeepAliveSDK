package com.sankuai.meituan.keepalive.factory;

import android.content.Intent;
import android.os.Bundle;

import com.sankuai.meituan.keepalive.polling.JobPollingIntentFactory;


/**
 * Created by shen on 17/5/9.
 */

public class PollingJobFactory implements JobPollingIntentFactory {
    private String mAction;
    public PollingJobFactory(String action) {
        mAction = action;
    }

    @Override
    public Intent createPendingIntent(int jobId, Bundle extraData) {
        Intent intent = new Intent();
        intent.setAction(mAction);
        return intent;
    }
}