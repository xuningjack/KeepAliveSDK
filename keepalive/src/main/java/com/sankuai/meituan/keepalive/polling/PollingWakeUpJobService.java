package com.sankuai.meituan.keepalive.polling;

import android.annotation.TargetApi;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.sankuai.meituan.keepalive.KeepAliveUtils;
import com.sankuai.meituan.keepalive.util.WMEServiceForegroundHelper;

import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_NORMAL_NOTIFICATION_CHANNEL_ID;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/3/14.
 */
@TargetApi(Build.VERSION_CODES.LOLLIPOP)
public class PollingWakeUpJobService extends android.app.job.JobService {
    private static final String TAG = "PollingWakeUpJobService";

    private static final int JobId = 102;
    private static final long DefaultJobPeriodic = 2 * 60 * 1000;  //默认两分钟拉活一次

    public static void start(Context context) {
        if (context == null) {
            return;
        }
        try {
            JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            js.cancel(JobId);
            JobInfo.Builder builder = new JobInfo.Builder(JobId,
                    new ComponentName(context, PollingWakeUpJobService.class));
            long currentJobPeriodic = DefaultJobPeriodic;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setMinimumLatency(currentJobPeriodic); //执行的最小延迟时间
                builder.setOverrideDeadline(currentJobPeriodic);  //执行的最长延时时间
                builder.setBackoffCriteria(JobInfo.DEFAULT_INITIAL_BACKOFF_MILLIS, JobInfo.BACKOFF_POLICY_LINEAR);//线性重试方案
            } else {
                builder.setPeriodic(currentJobPeriodic);
            }

            if (js != null) {
                int errCode = JobScheduler.RESULT_FAILURE;
                if ((errCode = js.schedule(builder.build())) <= 0) {
                    KeepAliveUtils.logI(TAG, "schedule PollingWakeUpJobService failed, code: " + errCode);
                }
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WMEServiceForegroundHelper.startForegroundWithId(TAG, this, 0, WM_NORMAL_NOTIFICATION_CHANNEL_ID);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WMEServiceForegroundHelper.startForegroundWithId(TAG, this, 0, WM_NORMAL_NOTIFICATION_CHANNEL_ID);
        }
        return super.onStartCommand(intent, flags, startId);
    }

    public static void stop(Context context) {
        if (context == null) {
            return;
        }
        try {
            JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js != null) {
                js.cancel(JobId);
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        KeepAliveUtils.logI(TAG, "onStartJob for guard JobServiceCompat");
        Intent intent = new Intent(this, JobServiceCompat.class);
        try {
            WMEServiceForegroundHelper.startService(TAG, this, intent);
        } catch (Exception e) {
            KeepAliveUtils.logE(TAG, e);
        } finally {
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                jobFinished(params, true);
            } else {
                jobFinished(params, false);
            }
        } catch (Exception e) {
            KeepAliveUtils.logE(TAG, e);
        }

        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}

