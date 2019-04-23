package com.sankuai.meituan.keepalive.polling;

import android.content.Context;
import android.os.Bundle;

/**
 * Created by shen on 17/3/17.
 */

public abstract class AbsJobWorker {
    private int mJobId;

    public int getJobId() {
        return mJobId;
    }

    public AbsJobWorker(int jobId) {
        this.mJobId = jobId;
    }

    private JobListener mJobListener;

    @Deprecated
    public void setJobListener(JobListener jobListener) {
        this.mJobListener = jobListener;
    }

    public JobListener getJobListener() {

        return mJobListener;
    }

    public abstract void doJob(Context context, Bundle data);

    public interface JobListener {
        void onJobFinished(Bundle params, boolean isSuccess);
    }
}
