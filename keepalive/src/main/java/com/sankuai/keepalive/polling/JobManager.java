package com.sankuai.keepalive.polling;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.support.annotation.Nullable;
import android.util.SparseArray;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;
import com.sankuai.keepalive.strategy.WMBKeepAliveManager;

import java.util.HashSet;

/**
 * Created by guangwei on 16/9/18.
 */
public class JobManager {
    private static final String TAG = "JobManager";
    private static final HashSet<Integer> sJobIds = new HashSet<>();
    private static final SparseArray<JobPendingIntentFactory> sJobMap = new SparseArray<>();

    private static final int MAX_DELAY_TIME = 30000;

    /**
     * @param jobId
     * @param intervalMillis job调度的时间间隔
     */
    protected static void startScheduleJob(int jobId, long intervalMillis) {
        WMELog.i(TAG, "startScheduleJob id: " + jobId + ", interval: " + intervalMillis);

        if (jobId == -1) {
            if (CommonConfig.isDebug()) {
                throw new IllegalArgumentException("jobId illegal:" + jobId);
            }
            return;
        }
        realStopSchedule(jobId);

        realStartSchedule(jobId, intervalMillis);
    }

    protected static void stopScheduleAllJob() {
        assertPollingService();
        if (sJobIds == null || sJobIds.size() <= 0) return;

        for (Integer jobId : sJobIds) {
            realStopSchedule(jobId);
        }
    }

    private static void realStartSchedule(int jobId, long intervalMillis) {
        assertPollingService();
        sJobIds.add(jobId);
        WMELog.i(TAG, "realStartSchedule id:" + jobId + " interval:" + intervalMillis);
        Context ctx = CommonConfig.getContext();
        scheduleByAlarm(ctx, jobId, intervalMillis);
        scheduleByJobService(ctx, jobId, intervalMillis);
    }

    /**
     * 停止计划
     *
     * @param jobId
     */
    private static void realStopSchedule(int jobId) {
        assertPollingService();
        WMELog.i(TAG, "realStopSchedule id: " + jobId);

        stopJobServiceSchedule(jobId);

        stopAlarmSchedule(jobId);

        sJobIds.remove(jobId);
    }

    private static void stopJobServiceSchedule(int jobId) {
        WMELog.i(TAG, "stopJobServiceSchedule with id: " + jobId);

        Context ctx = CommonConfig.getApplication();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                JobScheduler jobScheduler = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                jobScheduler.cancel(jobId);

            } catch (Exception e) {
                if (CommonConfig.isDebug()) {
                    throw e;
                }
            }
        }
    }

    private static void stopAlarmSchedule(int jobId) {
        WMELog.i(TAG, "stopAlarmSchedule with id: " + jobId);

        Context ctx = CommonConfig.getApplication();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        try {
            am.cancel(getAlarmJobIntent(ctx, jobId, 0));
        } catch (Exception e) {
            //fix:Caused by: java.lang.SecurityException: get application info: Neither user 1010183 nor current process has android.permission.INTERACT_ACROSS_USERS.
            if (CommonConfig.isDebug()) {
                throw e;
            }
        }
    }

    private static void scheduleByJobService(Context ctx, int jobId, long intervalMillis) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            //部分手机app force stop后AlarmManager无法唤起而JobScheduler可以唤起,使用JobScheduler调度
            WMELog.i(TAG, "set jobSchedule id: " + jobId + ", interval: " + intervalMillis);
            try {
                JobInfo.Builder builder = new JobInfo.Builder(jobId, new ComponentName(CommonConfig.getContext(), JobService.class));
                builder.setMinimumLatency(intervalMillis);
                builder.setOverrideDeadline(intervalMillis + MAX_DELAY_TIME);
                PersistableBundle extraData = new PersistableBundle();
                extraData.putLong("interval", intervalMillis);
                builder.setExtras(extraData);

                JobScheduler jobScheduler = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                jobScheduler.schedule(builder.build());
            } catch (Exception e) {
                WMELog.i(TAG, "set jobSchedule err:" + e);
            }
        }
    }

    private static void scheduleByAlarm(Context ctx, int jobId, long intervalMillis) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = getAlarmJobIntent(ctx, jobId, intervalMillis);
        try {
            am.cancel(pendingIntent);
        } catch (Exception e) {
            if (CommonConfig.isDebug()) {
                throw e;
            }
        }


        WMELog.i(TAG, "setAlarm, interval: " + intervalMillis);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMillis, pendingIntent);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMillis, pendingIntent);
            } else {
                am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMillis, pendingIntent);
            }

        } catch (Exception e) {
            WMELog.catchException(e);
            //fix:Caused by: java.lang.SecurityException: get application info: Neither user 1010212 nor current process has android.permission.INTERACT_ACROSS_USERS.
            //fix:Caused by: java.lang.RuntimeException: android.os.DeadSystemException
            if (CommonConfig.isDebug()) {
                throw e;
            }
        }
    }

    public static PendingIntent getAlarmJobIntent(Context ctx, int jobId, long intervalMillis) {
        return getJobServicePendingIntent(ctx, jobId, intervalMillis, JobServiceCompat.ACTION_DO_ALARM_JOB);
    }

    public static Intent getScheduleJobIntent(Context ctx, int jobId, long intervalMillis) {
        return getJobServiceIntent(ctx, jobId, intervalMillis, JobServiceCompat.ACTION_SCHEDULE_JOB);
    }

    private static PendingIntent getJobServicePendingIntent(Context ctx, int jobId, long intervalMillis, String action) {
        Intent intent = getJobServiceIntent(ctx, jobId, intervalMillis, action);

        PendingIntent pendingIntent = PendingIntent.getService(ctx, jobId, intent, PendingIntent.FLAG_UPDATE_CURRENT);
        return pendingIntent;
    }

    private static Intent getJobServiceIntent(Context ctx, int jobId, long intervalMillis, String action) {
        Intent intent = new Intent(ctx, JobServiceCompat.class);
        intent.setAction(action);
        intent.putExtra(JobServiceCompat.EXTRA_JOB_ID, jobId);
        intent.putExtra(JobServiceCompat.EXTRA_JOB_INTERVAL, intervalMillis);

        return intent;
    }

    @Nullable
    protected static AbsJobWorker getJobWorker(int jobId, Bundle data) {
        assertPollingService();
        JobPendingIntentFactory jobPendingIntentFactory = sJobMap.get(jobId);
        if (jobPendingIntentFactory == null) {
            if (CommonConfig.isDebug()) {
                throw new IllegalArgumentException("can't startScheduleJob with unknown id:" + jobId);
            }
            return null;
        }

        return new CommonJobWorker(jobId, jobPendingIntentFactory.createPendingIntent(jobId, data));
    }

    protected static void registerJobWorker(int jobId, JobPendingIntentFactory pendingIntent) {
        assertPollingService();
        sJobMap.put(jobId, pendingIntent);
    }

    public static void assertPollingService() {
        if (CommonConfig.isDebug()) {
            assert WMBKeepAliveManager.getInstance().isPollingService();
        }
    }

}
