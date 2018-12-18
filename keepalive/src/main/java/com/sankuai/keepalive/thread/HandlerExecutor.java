package com.sankuai.keepalive.thread;

import android.os.Handler;
import android.support.annotation.NonNull;

import java.util.concurrent.TimeUnit;

/**
 * Created by shen on 17/8/7.
 */

public class HandlerExecutor implements IExecutor {
    private Handler mHandler;

    public HandlerExecutor(@NonNull Handler handler) {
        mHandler = handler;
    }

    @Override
    public void execute(Runnable runnable) {
        mHandler.post(runnable);
    }

    @Override
    public void schedule(Runnable runnable, long delay, TimeUnit timeUnit) {
        mHandler.postDelayed(runnable, timeUnit.toMillis(delay));
    }

    @Override
    public boolean isCurrentThread() {
        return Thread.currentThread().getId() == mHandler.getLooper().getThread().getId();
    }

    @Override
    public void cancelExecute(Runnable runnable) {
        mHandler.removeCallbacks(runnable);
    }

    public Handler getHandler() {
        return mHandler;
    }
}
