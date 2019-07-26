package com.sankuai.meituan.keepalive.polling;

import android.annotation.TargetApi;
import android.app.job.JobParameters;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;

import com.sankuai.meituan.keepalive.KeepAliveUtils;
import com.sankuai.meituan.keepalive.util.WMEServiceForegroundHelper;

import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_CHANNEL_ID;

/**
 * Created by guangwei on 16/9/18.
 */
@TargetApi(Build.VERSION_CODES.LOLLIPOP)
public class JobService extends android.app.job.JobService {

    private static final String TAG = "JobService";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        WMEServiceForegroundHelper.startForegroundWithId(TAG, this, 0, WM_NORMAL_NOTIFICATION_CHANNEL_ID);
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        WMEServiceForegroundHelper.startForegroundWithId(TAG, this, 0, WM_NORMAL_NOTIFICATION_CHANNEL_ID);
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        int jobId = params.getJobId();
        KeepAliveUtils.logI(TAG, this.getClass().getSimpleName() + " onStartJob");

        long intervalMillis = 0;
        PersistableBundle extraData = params.getExtras();
        if (extraData != null) {
            try {
                intervalMillis = extraData.getLong("interval", 0L);
            } catch (Throwable e) {
                KeepAliveUtils.logE("jobSchedule getLong err", e);
            }
        }
        KeepAliveUtils.logI("doJob by jobSchedule: " + jobId + " interval:" + intervalMillis);


        AbsJobWorker jobWorker = getJobWorker(jobId, null);
        if (jobWorker != null) {
            jobWorker.doJob(getApplicationContext(), null);
        }

        //需要循环的重新scheduleJob，用于重新执行alarm循环任务与jobService任务。这两者可能有一个挂掉了
        if (intervalMillis > 0) {
            JobManager.startScheduleJob(getApplicationContext(), jobId, intervalMillis);
        }

        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        KeepAliveUtils.logI("onStopJob, jobId: " + params.getJobId());

        return false;
    }

    private AbsJobWorker getJobWorker(int jobId, Bundle data) {
        AbsJobWorker jobWorker = JobManager.getJobWorker(jobId, data);
        if (jobWorker == null) {
            return null;
        }
        return jobWorker;
    }
}
