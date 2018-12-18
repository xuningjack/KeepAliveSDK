package com.sankuai.keepalive.polling;

import android.app.PendingIntent;
import android.content.Context;
import android.os.Bundle;

import com.sankuai.keepalive.base.WMELog;


/**
 * Created by shen on 17/3/29.
 */

public class CommonJobWorker extends AbsJobWorker {
    private PendingIntent mPendingIntent;

    public CommonJobWorker(int jobId, PendingIntent pendingIntent) {
        super(jobId);
        this.mPendingIntent = pendingIntent;
    }

    @Override
    public void doJob(Context context, Bundle data) {
        WMELog.i("CommonJobWorker doJob,send intent:" + mPendingIntent);
        if (mPendingIntent != null) {
            try {
                mPendingIntent.send();
            } catch (PendingIntent.CanceledException e) {
                e.printStackTrace();
            }
        }
    }
}
