package com.sankuai.meituan.keepalive.polling;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.support.annotation.Nullable;
import android.support.v4.content.Loader;

import com.meituan.android.common.locate.LoadConfig;
import com.meituan.android.common.locate.LocationLoaderFactory;
import com.meituan.android.common.locate.LocationLoaderFactoryImpl;
import com.meituan.android.common.locate.loader.LoadConfigImpl;
import com.sankuai.meituan.keepalive.KeepAliveManager;
import com.sankuai.meituan.keepalive.util.MtPollingSpConstant;
import com.sankuai.meituan.keepalive.util.NotificationChannelHelper;
import com.sankuai.meituan.keepalive.util.WMEServiceForegroundHelper;
import com.sankuai.meituan.keepalive.wrapper.KeepAliveStrategy;
import com.sankuai.meituan.meituanwaimaibusiness.util.TopAppUtil;
import com.sankuai.wme.common.CommonConfig;
import com.sankuai.wme.sp.MtSPManager;
import com.sankuai.wme.utils.WMELog;

import meituan.permission.PermissionHandler;

import static com.sankuai.meituan.keepalive.util.NotificationChannelHelper.NotificationConstant.WM_POLL_NOTIFICATION_CHANNEL_ID;
import static com.sankuai.meituan.keepalive.util.WMEServiceForegroundHelper.FOREGROUND_SERVICE_NOTIFICATION_ID;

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

    private Loader<Location> mLoader;

    private boolean mSwitchSchedulerGuard = false;
    private boolean mSwitchLocation = false;

    public static void start(Context context, String action, Bundle extras) {
        WMELog.i(TAG, "start action:" + action);
        Intent intent = new Intent(context, JobServiceCompat.class);
        intent.setAction(action);
        if (extras != null) {
            intent.putExtras(extras);
        }
        WMEServiceForegroundHelper.startService(TAG,context.getApplicationContext(), intent);
    }

    public static void registerJobWorker(Context context, int jobId, JobPollingIntentFactory pollingIntentFactory) {
        WMELog.i(TAG, "registerJobWorker jobId:" + jobId);
        if (KeepAliveManager.getInstance().isPollingService()) {
            JobManager.registerJobWorker(jobId, pollingIntentFactory);
        } else {
            Bundle extras = new Bundle();
            extras.putInt(EXTRA_JOB_ID, jobId);
            extras.putSerializable(EXTRA_JOB_INTENT_FACTORY, pollingIntentFactory);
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
            WMELog.i(TAG, "startScheduleJob:" + e.getMessage());
            if (CommonConfig.getIsDebugOrDevMode()) {
                throw e;
            }
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        startForeground();

        mSwitchSchedulerGuard = MtSPManager.getInstance().getInt(MtPollingSpConstant.KEY_POLLING_SCHEDULER_GUARD, 0) == 1;
        mSwitchLocation = MtSPManager.getInstance().getInt(MtPollingSpConstant.KEY_POLLING_LOCATOR, 0) == 1;

        if (mSwitchLocation && KeepAliveStrategy.getMasterLocator() != null) {
            LoadConfigImpl loadConfig = new LoadConfigImpl();
            loadConfig.set(LoadConfig.DELIVER_INTERVAL, "180000");//时间间隔为3分钟
            LocationLoaderFactory loaderFactory =
                    new LocationLoaderFactoryImpl(KeepAliveStrategy.getMasterLocator());
            mLoader = loaderFactory.createLocationLoader(CommonConfig.getContext(), LocationLoaderFactory.LoadStrategy.timer, loadConfig);
            mLoader.registerListener(0, new Loader.OnLoadCompleteListener<Location>() {
                @Override
                public void onLoadComplete(Loader<Location> loader, Location resultLocation) {
                    Bundle args = null;
                    if (resultLocation != null) {
                        //具体的业务逻辑
                        WMELog.i(TAG, "result on Location");
                    }
                }
            });
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (mSwitchSchedulerGuard) {
                PollingWakeUpJobService.start(this);
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        WMEServiceForegroundHelper.startForegroundWithId(TAG,this, FOREGROUND_SERVICE_NOTIFICATION_ID,WM_POLL_NOTIFICATION_CHANNEL_ID);

        if (mLoader != null && mSwitchLocation && KeepAliveStrategy.getMasterLocator() != null) {
            if (mLoader.isStarted()) {
                if (TopAppUtil.isForeground()) { //前台停止定位
                    mLoader.stopLoading();
                }
            } else {
                if (!TopAppUtil.isForeground()) { //后台停止定位
                    mLoader.startLoading();
                }
            }
        }
        String action = intent == null ? null : intent.getAction();
        WMELog.d(PermissionHandler.TAG, this.getClass().getSimpleName() + " onStartCommand ＋ action ＝ " + action);
        WMELog.i(TAG, "action:" + action);
        if (ACTION_STOP_ALL_JOB.equals(action)) {
            JobManager.stopScheduleAllJob();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                if (mSwitchSchedulerGuard) {
                    PollingWakeUpJobService.stop(CommonConfig.getApplication());
                }
            }
            WMELog.i(TAG, "alarm stop all job");
        } else if (ACTION_REGISTER_JOB.equals(action)) {
            int jobId = intent.getIntExtra(EXTRA_JOB_ID, -1);
            JobPollingIntentFactory jobIntentFactory = (JobPollingIntentFactory) intent.getSerializableExtra(EXTRA_JOB_INTENT_FACTORY);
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
                    NotificationChannelHelper.createNotificationChannel(WM_POLL_NOTIFICATION_CHANNEL_ID);
                    startForeground(FOREGROUND_SERVICE_NOTIFICATION_ID, notification);
                    WMELog.i(TAG, "ServiceForegroundHelper.startForeground");
                } else {
                    WMEServiceForegroundHelper.startForegroundWithId(TAG,this, FOREGROUND_SERVICE_NOTIFICATION_ID,WM_POLL_NOTIFICATION_CHANNEL_ID);
                    WMELog.i(TAG, "ServiceForegroundHelper.startForeground with no notification");
                }
            } else {
                WMEServiceForegroundHelper.startForegroundWithId(TAG,this, FOREGROUND_SERVICE_NOTIFICATION_ID,WM_POLL_NOTIFICATION_CHANNEL_ID);
                WMELog.i(TAG, "ServiceForegroundHelper.startForeground with no config");
            }
        } catch (Exception e) {
            WMELog.catchException(TAG, e);
        }
    }

    @Override
    public void onDestroy() {
        WMELog.i(TAG, "onDestroy: destroy JobServiceCompat");
        if (mSwitchLocation && mLoader != null && mLoader.isStarted()) {
            mLoader.stopLoading();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

}