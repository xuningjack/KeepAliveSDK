package com.sankuai.keepalive.polling;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.support.annotation.Nullable;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;
import com.sankuai.keepalive.base.WMEServiceForegroundHelper;
import com.sankuai.keepalive.strategy.KeepAliveManager;

/**
 * Created by guangwei on 16/9/19.
 * 保活服务工作原理:http://wiki.sankuai.com/pages/viewpage.action?pageId=822124530
 */
public class JobServiceCompat extends Service {
    public static final String TAG = JobServiceCompat.class.getSimpleName();

    public static final String ACTION_STOP_ALL_JOB = "com.sankuai.meituan.ACTION_STOP_ALL_JOB";
    public static final String ACTION_REGISTER_JOB = "com.sankuai.meituan.ACTION_REGISTER_JOB";
    public static final String ACTION_SCHEDULE_JOB = "com.sankuai.meituan.ACTION_SCHEDULE_JOB";
    public static final String ACTION_DO_ALARM_JOB = "com.sankuai.meituan.ACTION_DO_ALARM_JOB";

    public static final String EXTRA_JOB_ID = "job_id";
    public static final String EXTRA_JOB_INTENT_FACTORY = "job_intent_factory";
    public static final String EXTRA_JOB_INTERVAL = "job_intent_interval";

    public static void start(Context context, String action, Bundle extras) {
        WMELog.i(TAG, "start action:" + action);
        Intent intent = new Intent(context, JobServiceCompat.class);
        intent.setAction(action);
        if (extras != null) {
            intent.putExtras(extras);
        }
        WMEServiceForegroundHelper.startService(TAG,context.getApplicationContext(), intent);
    }

    public static void registerJobWorker(Context context, int jobId, JobPendingIntentFactory pendingIntentFactory) {
        WMELog.i(TAG, "registerJobWorker jobId:" + jobId);
        if (KeepAliveManager.getInstance().isPollingService()) {
            JobManager.registerJobWorker(jobId, pendingIntentFactory);
        } else {
            Bundle extras = new Bundle();
            extras.putInt(EXTRA_JOB_ID, jobId);
            extras.putSerializable(EXTRA_JOB_INTENT_FACTORY, pendingIntentFactory);
            start(context, ACTION_REGISTER_JOB, extras);
        }
    }

    public static void stopScheduleAllJob(Context context) {
        start(context, ACTION_STOP_ALL_JOB, null);
    }

    public static void startScheduleJob(Context context, int jobId, long intervalMillis) {
        if (context == null) {
            WMELog.i(TAG, "startScheduleJob jobId:" + jobId + " context is null");
            return;
        }
        Intent serviceIntent = JobManager.getScheduleJobIntent(context, jobId, intervalMillis);
        try {
            WMEServiceForegroundHelper.startService(TAG, context, serviceIntent);
            WMELog.i(TAG, "startScheduleJob startService jobId:" + jobId + " interval:" + intervalMillis);
        } catch (Exception e) {
            WMELog.e(TAG, "startScheduleJob:" + e.getMessage());
            if (CommonConfig.isDebug()) {
                throw e;
            }
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        startForeground();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        WMEServiceForegroundHelper.startForegroundWithId(TAG,this, 1000);

        String action = intent == null ? null : intent.getAction();
        WMELog.d(TAG, this.getClass().getSimpleName() + " onStartCommand ＋ action ＝ " + action);
        WMELog.i(TAG, "action:" + action);
        if (ACTION_STOP_ALL_JOB.equals(action)) {
            JobManager.stopScheduleAllJob();
            WMELog.i(TAG, "alarm stop all job");
        } else if (ACTION_REGISTER_JOB.equals(action)) {
            int jobId = intent.getIntExtra(EXTRA_JOB_ID, -1);
            JobPendingIntentFactory jobIntentFactory = (JobPendingIntentFactory) intent.getSerializableExtra(EXTRA_JOB_INTENT_FACTORY);
            JobManager.registerJobWorker(jobId, jobIntentFactory);
            WMELog.i(TAG, "alarm registerJob");
        } else if (ACTION_SCHEDULE_JOB.equals(action)) {
            int jobId = intent.getIntExtra(EXTRA_JOB_ID, -1);
            long jobInterval = intent.getLongExtra(EXTRA_JOB_INTERVAL, -1L);
            WMELog.i(TAG, "alarm schedule job,interval:" + jobInterval);
            JobManager.startScheduleJob(jobId, jobInterval);
        } else if (ACTION_DO_ALARM_JOB.equals(action)) {
            int jobId = intent.getIntExtra(EXTRA_JOB_ID, -1);
            long intervalMillis = intent.getLongExtra(EXTRA_JOB_INTERVAL, -1L);

            AbsJobWorker jobWorker = JobManager.getJobWorker(jobId, null);

            WMELog.i(TAG, "do job by alarm,interval:" + intervalMillis);
            if (jobWorker != null) {
                jobWorker.doJob(getApplicationContext(), null);
            }

            //需要循环的重新scheduleJob，用于重新执行alarm循环任务与jobService任务。这两者可能有一个挂掉了
            if (intervalMillis > 0) {
                JobManager.startScheduleJob(jobId, intervalMillis);
            }
        }
        return super.onStartCommand(intent, flags, startId);
    }

    private void startForeground() {
        try {
            KeepAliveManager.IKeepAliveConfig keepAliveConfig = KeepAliveManager.getInstance().getKeepAliveConfig();
            if (keepAliveConfig != null) {
                Notification notification = keepAliveConfig.getForegroundNotification(getApplicationContext());
                if (notification != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WMEServiceForegroundHelper.startForeground(TAG, this);
                    } else {
                        startForeground(1000, notification);
                    }
                    WMELog.i(TAG, "ServiceForegroundHelper.startForeground");
                } else {
                    WMEServiceForegroundHelper.startForegroundWithId(TAG,this, 1000);
                    WMELog.i(TAG, "ServiceForegroundHelper.startForeground with no notification");
                }
            } else {
                WMEServiceForegroundHelper.startForegroundWithId(TAG,this, 1000);
                WMELog.i(TAG, "ServiceForegroundHelper.startForeground with no config");
            }
        } catch (Exception e) {
            WMELog.catchException(TAG, e);
        }
    }

}
