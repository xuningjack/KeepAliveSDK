package com.sankuai.keepalive.polling;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.support.v4.content.LocalBroadcastManager;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;


/**
 * Created by shen on 17/3/29.
 */

public class CommonJobWorker extends AbsJobWorker {
    private Intent mPollingIntent;

    public CommonJobWorker(int jobId, Intent pollingIntent) {
        super(jobId);
        this.mPollingIntent = pollingIntent;
    }

    @Override
    public void doJob(Context context, Bundle data) {
        WMELog.i("CommonJobWorker doJob,send intent:" + mPollingIntent);
        if (mPollingIntent != null) {
            try {
                LocalBroadcastManager.getInstance(CommonConfig.getContext()).sendBroadcast(mPollingIntent);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
