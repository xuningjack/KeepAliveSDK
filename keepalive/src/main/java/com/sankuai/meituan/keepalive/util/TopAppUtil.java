package com.sankuai.meituan.keepalive.util;

import android.app.Activity;
import android.app.Application;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.support.annotation.NonNull;

import java.lang.ref.WeakReference;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author yefeng
 * @date 11/25/14 4:49 PM
 */
public class TopAppUtil {

    private static WeakReference<Activity> sTopActivity = null;
    private static WeakReference<Activity> sStoppedActivity = null;
    private static CopyOnWriteArrayList<String> sWhiteList = new CopyOnWriteArrayList<>();

    private static CopyOnWriteArrayList<CustomActivityLifecycle> sLifeCycleList = new CopyOnWriteArrayList();
    static {
        sLifeCycleList.add(new TopAppActivityLifecycle());
    }

    public static void registerCustomActivityLifeCycle(@NonNull CustomActivityLifecycle lifecycle) {
        if (lifecycle == null) {
            return;
        }
        sLifeCycleList.add(lifecycle);
    }

    public static void unRegisterCustomActivityLifeCycle(@NonNull CustomActivityLifecycle lifecycle) {
        sLifeCycleList.remove(lifecycle);
    }

    public static void addWhiteList(String className) {
        sWhiteList.add(className);
    }


    public static Activity getTopActivity() {
        if (sTopActivity == null) {
            return null;
        }
        Activity activity = sTopActivity.get();
        if (activity != null && sWhiteList.contains(activity.getClass().getName())) {
            return null;
        }
        return activity;
    }

    public static Activity getRealTopActivity() {
        if (sTopActivity == null) {
            return null;
        }
        return sTopActivity.get();
    }

    public static Activity getStopedActivity() {
        if (sStoppedActivity == null) {
            return null;
        }
        return sStoppedActivity.get();
    }


    public static void registerActivityMonitor(final Application application) {
        Application.ActivityLifecycleCallbacks lifecycleCallbacks = new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivityCreated(activity, savedInstanceState);
                }
            }

            @Override
            public void onActivityStarted(Activity activity) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivityStarted(activity);
                }
            }

            @Override
            public void onActivityResumed(Activity activity) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivityResumed(activity);
                }
            }

            @Override
            public void onActivityPaused(Activity activity) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivityPaused(activity);
                }
            }

            @Override
            public void onActivityStopped(Activity activity) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivityStopped(activity);
                }
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivitySaveInstanceState(activity, outState);
                }
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                for (CustomActivityLifecycle lifecycle : sLifeCycleList) {
                    lifecycle.onActivityDestroyed(activity);
                }
            }
        };
        application.registerActivityLifecycleCallbacks(lifecycleCallbacks);
    }

    /**
     * 程序是否在前台运行
     *
     * @return
     */
    public static boolean isForeground() {
        Activity activity = getRealTopActivity();
        return activity != null && activity != getStopedActivity() && !sWhiteList.contains(activity.getClass().getName());
    }


    private static class TopAppActivityLifecycle extends CustomActivityLifecycle {

        @Override
        public void onActivityResumed(Activity activity) {
            sTopActivity = new WeakReference<Activity>(activity);
            if (getRealTopActivity() == getStopedActivity()) {
                sStoppedActivity = null;
            }
        }

        @Override
        public void onActivityStopped(Activity activity) {
            sStoppedActivity = new WeakReference<Activity>(activity);
        }

        @Override
        public void onActivityDestroyed(Activity activity) {
            sStoppedActivity = null;
            if (getRealTopActivity() == activity) {
                sTopActivity = null;
            }
        }
    }

    public static class CustomActivityLifecycle implements Application.ActivityLifecycleCallbacks {

        @Override
        public void onActivityCreated(Activity activity, Bundle savedInstanceState) {

        }

        @Override
        public void onActivityStarted(Activity activity) {

        }

        @Override
        public void onActivityResumed(Activity activity) {

        }

        @Override
        public void onActivityPaused(Activity activity) {

        }

        @Override
        public void onActivityStopped(Activity activity) {

        }

        @Override
        public void onActivitySaveInstanceState(Activity activity, Bundle outState) {

        }

        @Override
        public void onActivityDestroyed(Activity activity) {

        }
    }
}
