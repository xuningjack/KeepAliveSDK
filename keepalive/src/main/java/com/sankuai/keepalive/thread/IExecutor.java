package com.sankuai.keepalive.thread;

import java.util.concurrent.TimeUnit;

/**
 * Created by shen on 17/8/7.
 */

public interface IExecutor {

    void execute(Runnable runnable);

    void schedule(Runnable runnable, long delay, TimeUnit timeUnit);

    boolean isCurrentThread();

    void cancelExecute(Runnable runnable);
}
