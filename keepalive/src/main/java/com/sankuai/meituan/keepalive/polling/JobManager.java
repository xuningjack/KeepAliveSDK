package com.sankuai.meituan.keepalive.polling;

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

import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.KeepAliveUtils;

import java.util.HashSet;

/**
 * Created by guangwei on 16/9/18.
 */
public class JobManager {
    private static final String TAG = "JobManager";
    private static final HashSet<Integer> sJobIds = new HashSet<>();
    private static final SparseArray<JobPollingIntentFactory> sJobMap = new SparseArray<>();

    /**
     * 轮询增加设置最大执行调度时间方案的开关
     */
    public static final String POLLING_JOB_DEADLINE_SWITCH = "polling_job_deadline_switch";

    private static final int MAX_DELAY_TIME = 30000;

    /**
     * @param jobId
     * @param intervalMillis job调度的时间间隔
     */
    protected static void startScheduleJob(Context context, int jobId, long intervalMillis) {
        KeepAliveUtils.logI(TAG, "startScheduleJob id: " + jobId + ", interval: " + intervalMillis);

        if (jobId == -1) {
            if (!KeepAliveUtils.isReleaseMode()) {
                throw new IllegalArgumentException("jobId illegal:" + jobId);
            }
            return;
        }
        realStopSchedule(context, jobId);

        realStartSchedule(context, jobId, intervalMillis);
    }

    protected static void stopScheduleAllJob(Context context) {
        assertPollingService();
        if (sJobIds == null || sJobIds.size() <= 0) return;

        for (Integer jobId : sJobIds) {
            realStopSchedule(context, jobId);
        }
    }

    private static void realStartSchedule(Context ctx, int jobId, long intervalMillis) {
        assertPollingService();
        sJobIds.add(jobId);
        KeepAliveUtils.logI(TAG, "realStartSchedule id:" + jobId + " interval:" + intervalMillis);
        scheduleByAlarm(ctx, jobId, intervalMillis);
        scheduleByJobService(ctx, jobId, intervalMillis);
    }

    /**
     * 停止计划
     *
     * @param jobId
     */
    private static void realStopSchedule(Context context, int jobId) {
        assertPollingService();
        KeepAliveUtils.logI(TAG, "realStopSchedule id: " + jobId);

        stopJobServiceSchedule(context, jobId);

        stopAlarmSchedule(context, jobId);

        sJobIds.remove(jobId);
    }

    private static void stopJobServiceSchedule(final Context ctx, final int jobId) {
        KeepAliveUtils.logI(TAG, "stopJobServiceSchedule with id: " + jobId);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                KeepAliveManager.getInstance().postJob(new Runnable() {
                    @Override
                    public void run() {
                        /*这个post的原因是为了解决跨进程anr，当system_server繁忙时会有这样的情况出现*/
                        safeCancelJob(ctx, jobId);
                    }
                });
            } catch (Exception e) {
                if (!KeepAliveUtils.isReleaseMode()) {
                    throw e;
                } else {
                    KeepAliveUtils.logE(TAG, e);
                }
            }
        }
    }

    private static void safeCancelJob(Context ctx, int jobId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                JobScheduler jobScheduler = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                jobScheduler.cancel(jobId);
            } catch (Exception e) {
                if (!KeepAliveUtils.isReleaseMode()) {
                    throw e;
                } else {
                    KeepAliveUtils.logE(TAG, e);
                }
            }
        }
    }

    public static void stopPollingByJobId(Context context, int jobId) {
        stopAlarmSchedule(context, jobId);
        stopJobServiceSchedule(context, jobId);
    }

    private static void stopAlarmSchedule(Context ctx, int jobId) {
        KeepAliveUtils.logI(TAG, "stopAlarmSchedule with id: " + jobId);

        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        try {
            am.cancel(getAlarmJobIntent(ctx, jobId, 0));
        } catch (Exception e) {
            //fix:Caused by: java.lang.SecurityException: get application info: Neither user 1010183 nor current process has android.permission.INTERACT_ACROSS_USERS.
            if (!KeepAliveUtils.isReleaseMode()) {
                throw e;
            }
        }
    }

    private static void scheduleByJobService(final Context ctx, final int jobId, long intervalMillis) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            //部分手机app force stop后AlarmManager无法唤起而JobScheduler可以唤起,使用JobScheduler调度
            KeepAliveUtils.logI(TAG, "set jobSchedule id: " + jobId + ", interval: " + intervalMillis);
            try {
                final JobInfo.Builder builder = new JobInfo.Builder(jobId, new ComponentName(ctx, JobService.class));
//                builder.setPeriodic(intervalMillis);
//                builder.setPersisted(true);
//                builder.setRequiresDeviceIdle(true);
                builder.setMinimumLatency(intervalMillis);
                if (KeepAliveUtils.enablePollingJobDeadLineSwitch()) {
                    builder.setOverrideDeadline(intervalMillis + MAX_DELAY_TIME);
                }
                PersistableBundle extraData = new PersistableBundle();
                extraData.putLong("interval", intervalMillis);
                builder.setExtras(extraData);

                KeepAliveManager.getInstance().postJob(new Runnable() {
                    @Override
                    public void run() {
                        /*这个post的原因是为了解决跨进程anr，当system_server繁忙时会有这样的情况出现*/
                        safeScheduleJob(ctx, builder.build());
                    }
                });

            } catch (Exception e) {
                if (!KeepAliveUtils.isReleaseMode()) {
                    throw e;
                } else {
                    KeepAliveUtils.logI(TAG, "set jobSchedule err:" + e);
                }
            }
        }
    }

    private static void safeScheduleJob(Context ctx, JobInfo jobInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                JobScheduler jobScheduler = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                jobScheduler.schedule(jobInfo);
            } catch (Exception e) {
                if (!KeepAliveUtils.isReleaseMode()) {
                    throw e;
                } else {
                    KeepAliveUtils.logE(TAG, e);
                }
            }
        }
    }

    private static void scheduleByAlarm(Context ctx, int jobId, long intervalMillis) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = null;
        try {
            pendingIntent = getAlarmJobIntent(ctx, jobId, intervalMillis);
            am.cancel(pendingIntent);
        } catch (Exception e) {
            KeepAliveUtils.logE(TAG, e);
            if (!KeepAliveUtils.isReleaseMode()) {
                throw e;
            }
        }

        if (pendingIntent == null) {
            return;
        }

        KeepAliveUtils.logI(TAG, "setAlarm, interval: " + intervalMillis);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMillis, pendingIntent);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMillis, pendingIntent);
            } else {
                am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + intervalMillis, pendingIntent);
            }

        } catch (Exception e) {
            KeepAliveUtils.logE(e);
            //fix:Caused by: java.lang.SecurityException: get application info: Neither user 1010212 nor current process has android.permission.INTERACT_ACROSS_USERS.
            //fix:Caused by: java.lang.RuntimeException: android.os.DeadSystemException
            if (!KeepAliveUtils.isReleaseMode()) {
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
        JobPollingIntentFactory jobPendingIntentFactory = sJobMap.get(jobId);
        if (jobPendingIntentFactory == null) {
            if (!KeepAliveUtils.isReleaseMode()) {
                throw new IllegalArgumentException("can't startScheduleJob with unknown id:" + jobId);
            }
            return null;
        }

        return new CommonJobWorker(jobId, jobPendingIntentFactory.createPendingIntent(jobId, data));
    }

    protected static void registerJobWorker(int jobId, JobPollingIntentFactory pendingIntent) {
        assertPollingService();
        sJobMap.put(jobId, pendingIntent);
    }

    public static void assertPollingService() {
        if (!KeepAliveUtils.isReleaseMode()) {
            assert KeepAliveManager.getInstance().isPollingService();
        }
    }

}
