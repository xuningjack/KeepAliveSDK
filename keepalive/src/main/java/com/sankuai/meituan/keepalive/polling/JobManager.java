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
import com.sankuai.wme.common.CommonConfig;
import com.sankuai.wme.sp.MtSPManager;
import com.sankuai.wme.thread.ThreadManager;
import com.sankuai.wme.utils.WMELog;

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
    protected static void startScheduleJob(int jobId, long intervalMillis) {
        WMELog.i(TAG, "startScheduleJob id: " + jobId + ", interval: " + intervalMillis);

        if (jobId == -1) {
            if (CommonConfig.getIsDebugOrDevMode()) {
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

    private static void stopJobServiceSchedule(final int jobId) {
        WMELog.i(TAG, "stopJobServiceSchedule with id: " + jobId);

        final Context ctx = CommonConfig.getApplication();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                ThreadManager.getInstance().post(ThreadManager.ThreadType.POLLING, new Runnable() {
                    @Override
                    public void run() {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            /*这个做的原因是为了解决跨进程anr，当system_server繁忙时会有这样的情况出现*/
                            JobScheduler jobScheduler = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                            jobScheduler.cancel(jobId);
                        }

                    }
                });
            } catch (Exception e) {
                if (CommonConfig.getIsDebugOrDevMode()) {
                    throw e;
                }
            }
        }
    }

    public static void stopPollingByJobId(int jobId) {
        stopAlarmSchedule(jobId);
        stopJobServiceSchedule(jobId);
    }

    private static void stopAlarmSchedule(int jobId) {
        WMELog.i(TAG, "stopAlarmSchedule with id: " + jobId);

        Context ctx = CommonConfig.getApplication();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        try {
            am.cancel(getAlarmJobIntent(ctx, jobId, 0));
        } catch (Exception e) {
            //fix:Caused by: java.lang.SecurityException: get application info: Neither user 1010183 nor current process has android.permission.INTERACT_ACROSS_USERS.
            if (CommonConfig.getIsDebugOrDevMode()) {
                throw e;
            }
        }
    }

    private static void scheduleByJobService(final Context ctx, final int jobId, long intervalMillis) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            //部分手机app force stop后AlarmManager无法唤起而JobScheduler可以唤起,使用JobScheduler调度
            WMELog.i(TAG, "set jobSchedule id: " + jobId + ", interval: " + intervalMillis);
            try {
                final JobInfo.Builder builder = new JobInfo.Builder(jobId, new ComponentName(CommonConfig.getContext(), JobService.class));
//                builder.setPeriodic(intervalMillis);
//                builder.setPersisted(true);
//                builder.setRequiresDeviceIdle(true);
                builder.setMinimumLatency(intervalMillis);
                if (MtSPManager.getInstance().getInt(POLLING_JOB_DEADLINE_SWITCH, 0) == 1) {
                    builder.setOverrideDeadline(intervalMillis + MAX_DELAY_TIME);
                }
                PersistableBundle extraData = new PersistableBundle();
                extraData.putLong("interval", intervalMillis);
                builder.setExtras(extraData);

                ThreadManager.getInstance().post(ThreadManager.ThreadType.POLLING, new Runnable() {
                    @Override
                    public void run() {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            /*这个做的原因是为了解决跨进程anr，当system_server繁忙时会有这样的情况出现*/
                            JobScheduler jobScheduler = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                            jobScheduler.schedule(builder.build());
                        }
                    }
                });

            } catch (Exception e) {
                WMELog.i(TAG, "set jobSchedule err:" + e);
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
            WMELog.catchException(TAG, e);
            if (CommonConfig.getIsDebugOrDevMode()) {
                throw e;
            }
        }

        if (pendingIntent == null) {
            return;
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
            if (CommonConfig.getIsDebugOrDevMode()) {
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
            if (CommonConfig.getIsDebugOrDevMode()) {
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
        if (CommonConfig.getIsDebugOrDevMode()) {
            assert KeepAliveManager.getInstance().isPollingService();
        }
    }

}
