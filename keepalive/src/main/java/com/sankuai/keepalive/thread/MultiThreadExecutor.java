package com.sankuai.keepalive.thread;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Created by shen on 17/8/7.
 */

public class MultiThreadExecutor implements IExecutor {
    private ScheduledThreadPoolExecutor mExecutor;
    private static final int DEFAULT_CORE_POOL_SIZE = Runtime.getRuntime().availableProcessors() * 2;

    public MultiThreadExecutor() {
        this(DEFAULT_CORE_POOL_SIZE);
    }

    public MultiThreadExecutor(int corePoolSize) {
        if (corePoolSize < 0) {
            corePoolSize = 0;
        }
        mExecutor = (ScheduledThreadPoolExecutor)Executors.newScheduledThreadPool(corePoolSize);
    }

    @Override
    public void execute(Runnable runnable) {
        schedule(runnable, 0L, TimeUnit.MILLISECONDS);
    }

    @Override
    public void schedule(Runnable runnable, long delay, TimeUnit timeUnit) {
        mExecutor.schedule(runnable, delay, timeUnit);

    }

    @Override
    public boolean isCurrentThread() {
        return false;
    }

    @Override
    public void cancelExecute(Runnable runnable) {
    }
}
