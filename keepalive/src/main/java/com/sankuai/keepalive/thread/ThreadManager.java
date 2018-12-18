package com.sankuai.keepalive.thread;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.MessageQueue;
import android.support.annotation.MainThread;
import android.support.annotation.Nullable;
import android.util.Log;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Created by shen on 17/4/7.
 * 线程管理类
 */

public class ThreadManager {
    private static final String TAG = "ThreadManager";
    private static volatile ThreadManager sInstance =  null;
    private ConcurrentHashMap<ThreadType, IExecutor> mExecutorsMap = new ConcurrentHashMap<>();
    private List<CustomFutureTask> mCurrentTaskList = new ArrayList<>();
    private List<CustomFutureTask> mCacheTaskList = new ArrayList<>();
    private MultiThreadExecutor mMultiThreadExecutor = null;

    private static class InnerThreadManager {
        private static ThreadManager sInstance =  new ThreadManager();
    }

    private ThreadManager() {
        init();
    }

    public static ThreadManager getInstance() {
        return InnerThreadManager.sInstance;
    }

    public static boolean isUIThread() {
        return Thread.currentThread().getId() == Looper.getMainLooper().getThread().getId();
    }

    private void init() {
        log("ThreadManager init");
        mExecutorsMap.put(ThreadType.UI, new HandlerExecutor(new Handler(Looper.getMainLooper())));

        mMultiThreadExecutor = new MultiThreadExecutor();

        new HandlerThread("db") {
            @Override
            protected void onLooperPrepared() {
                super.onLooperPrepared();
                Handler dbHandler = new Handler(super.getLooper());
                mExecutorsMap.put(ThreadType.DB, new HandlerExecutor(dbHandler));
                postCachedRunnable(ThreadType.DB);

            }
        }.start();

        new HandlerThread("sp") {
            @Override
            protected void onLooperPrepared() {
                super.onLooperPrepared();
                Handler spHandler = new Handler(super.getLooper());
                mExecutorsMap.put(ThreadType.SP, new HandlerExecutor(spHandler));
                postCachedRunnable(ThreadType.SP);

            }
        }.start();


        mExecutorsMap.put(ThreadType.IO, mMultiThreadExecutor);
        mExecutorsMap.put(ThreadType.BACKGROUND, mMultiThreadExecutor);
    }

    @Nullable
    public Handler getDbHandler() {
        if(null == mExecutorsMap) {
            return null;
        }
        IExecutor iExecutor = mExecutorsMap.get(ThreadType.DB);
        if(null != iExecutor && iExecutor instanceof HandlerExecutor) {
            return ((HandlerExecutor) iExecutor).getHandler();
        } else {
            return null;
        }
    }

    public void post(ThreadType threadType, Runnable runnable) {
        postDelay(threadType, runnable, 0L, null);
    }

    public void post(ThreadType threadType, Runnable runnable, String tag) {
        postDelay(threadType, runnable, 0L, tag);
    }

    public void postDelay(ThreadType threadType, Runnable runnable, long delay) {
        postDelay(threadType, runnable, delay, null);
    }

    public void postDelay(ThreadType threadType, Runnable runnable, long delay, String tag) {
        CustomFutureTask task = new CustomFutureTask(runnable, tag, threadType, delay);
        realPost(task);
    }

    /**
     * 利用主线程的空闲时间来执行任务，需要在主线程中调用，切记。
     */
    @MainThread
    public void delayInit(final Runnable runnable) {
        if(!isUIThread()) {
            throwExceptionIfNeed(new IllegalAccessException("delayInit action not in main thread!"));
            return;
        }
        Looper.myQueue().addIdleHandler(new MessageQueue.IdleHandler() {
            @Override
            public boolean queueIdle() {
                try {
                    runnable.run();
                } catch (Exception e) {
                    throwExceptionIfNeed(e);
                }
                return false;
            }
        });
    }

    /**
     * 阻塞式任务
     * @param threadType
     * @param runnable
     * @param delay
     * @param tag
     * @param waitTimeMills
     * @throws TimeoutException
     */
    public void postAndWait(ThreadType threadType, final Runnable runnable, long delay, String tag, long waitTimeMills) throws TimeoutException {
        SyncRunnable syncRunnable = ((SyncRunnable) (new SyncRunnable<Void, Void>() {

            @Override
            public Void doInBackground(Void param) {
                try {
                    runnable.run();
                } catch (Exception e) {
                    throwExceptionIfNeed(e);
                }
                return null;
            }

            @Override
            public void onCallback(Void result) {

            }
        }.postDelay(threadType, tag, delay)));
        if (waitTimeMills <= 0) {
            syncRunnable.get();
        } else {
            syncRunnable.get(waitTimeMills, TimeUnit.MILLISECONDS);
        }
    }

    private void realPost(CustomFutureTask task) {
        IExecutor executor = mExecutorsMap.get(task.getThreadType());
        if (executor != null) {
            if (task.getTag() != null) {
                synchronized (mCurrentTaskList) {
                    mCurrentTaskList.add(task);
                }
            }
            if (task.getDelay() == 0) {
                if (executor.isCurrentThread()) {
                    task.run();
                } else {
                    executor.execute(task);
                }
            } else {
                executor.schedule(task, task.getDelay(), TimeUnit.MILLISECONDS);
            }
        } else {
            synchronized (mCacheTaskList) {
                mCacheTaskList.add(0, task);
            }
        }
    }

    private void postCachedRunnable(ThreadType threadType) {
        log("ThreadManager postCachedRunnable threadType:" + threadType);
        synchronized (mCacheTaskList) {
            for (int i = mCacheTaskList.size() - 1; i >= 0; i--) {
                CustomFutureTask cacheTask = mCacheTaskList.get(i);
                if (cacheTask.getThreadType() == threadType) {
                    mCacheTaskList.remove(cacheTask);
                    realPost(cacheTask);
                }
            }
        }
    }

    public void destroy() {
        log("ThreadManager destroy");
        mExecutorsMap.clear();
    }

    public IExecutor getThreadExecutor(ThreadType threadType) {
        return mExecutorsMap.get(threadType);
    }

    public boolean cancel(String tag) {
        if (tag == null) {
            return false;
        }

        boolean success = false;
        synchronized (mCurrentTaskList) {
            for (int i = mCurrentTaskList.size() - 1; i >= 0; i--) {
                CustomFutureTask task = mCurrentTaskList.get(i);
                if (tag.equals(task.getTag())) {
                    mCurrentTaskList.remove(i);
                    success = task.cancel(false);//true表示会interrupt doInBackground线程

                    IExecutor executor = mExecutorsMap.get(task.getTag());
                    if (executor != null) {
                        executor.cancelExecute(task);
                    }
                }
            }

        }

        synchronized (mCacheTaskList) {
            for (int i = mCacheTaskList.size() - 1; i >= 0; i--) {
                CustomFutureTask cacheTask = mCacheTaskList.get(i);
                if (tag.equals(cacheTask.getTag())) {
                    mCacheTaskList.remove(i);
                    success = cacheTask.cancel(false);//true表示会interrupt doInBackground线程
                }
            }
        }
        return success;
    }

    protected void remove(CustomFutureTask futureTask) {
        synchronized (mCurrentTaskList) {
            mCurrentTaskList.remove(futureTask);
        }
    }

    public int getCurrentTaskCount() {
        synchronized (mCurrentTaskList) {
            return mCurrentTaskList.size();
        }
    }

    public int getCachedTaskCount() {
        synchronized (mCacheTaskList) {
            return mCacheTaskList.size();
        }
    }

    public enum ThreadType {
        UI, DB, IO, BACKGROUND,SP;
    }

    /**
     * 异步任务类
     *
     * @param <R>
     */
    public static abstract class AsyncRunnable<R, P> {

        protected String mTag;
        protected P mParam;
        private ThreadType mCurrentThreadType = ThreadType.IO;
        private CustomFutureTask<R> mRunnable = null;

        public AsyncRunnable() {
        }

        public AsyncRunnable(String tag) {
            mTag = tag;
        }

        final String getTag() {
            return mTag;
        }

        public abstract R doInBackground(P param);

        public abstract void onCallback(R result);

        public ThreadType subscribeOn() {
            return ThreadType.UI;
        }

        final public P getExecuteArgument() {
            return mParam;
        }

        public AsyncRunnable<R, P> setExecuteArgument(P param) {
            mParam = param;
            return this;
        }

        public AsyncRunnable<R, P> post(ThreadType threadType) {
            return post(threadType, null);
        }

        public AsyncRunnable<R, P> post(ThreadType threadType, String tag) {
            postDelay(threadType, tag, 0L);
            return this;
        }

        public AsyncRunnable<R, P> postDelay(ThreadType threadType, String tag, long delay) {
            mCurrentThreadType = threadType;

            mRunnable = new CustomFutureTask(new Callable<R>() {
                @Override
                public R call() throws Exception {
                    final R result = doInBackground(getExecuteArgument());
                    if (mCurrentThreadType != subscribeOn()) {
                        ThreadManager.getInstance().post(subscribeOn(), new Runnable() {
                            @Override
                            public void run() {
                                onCallback(result);
                            }
                        });
                    } else {
                        onCallback(result);
                    }
                    return result;
                }

            }, tag, threadType, delay);
            ThreadManager.getInstance().realPost(mRunnable);
            return this;
        }

        protected FutureTask<R> getTask() {
            return mRunnable;
        }

    }

    public static abstract class SyncRunnable<R, P> extends AsyncRunnable<R, P> {
        @Override
        public void onCallback(R result) {

        }

        @Override
        public SyncRunnable<R, P> post(ThreadType threadType) {
            super.post(threadType);
            return this;
        }

        /**
         * 获取执行结果，阻塞当前线程直至doInBackground 执行完
         *
         * @return
         */
        public R get() {
            try {
                return getTask().get();
            } catch (InterruptedException e) {
                e.printStackTrace();
            } catch (ExecutionException e) {
                e.printStackTrace();
                throwExceptionIfNeed(e);
            }
            return null;
        }

        /**
         * 获取执行结果，阻塞当前线程 知道超时timeout
         *
         * @param timeout
         * @param unit
         * @return
         * @throws TimeoutException
         */
        public R get(long timeout, TimeUnit unit) throws TimeoutException {
            try {
                return getTask().get(timeout, unit);
            } catch (InterruptedException e) {
                e.printStackTrace();
            } catch (ExecutionException e) {
                e.printStackTrace();
                throwExceptionIfNeed(e);
            }
            return null;
        }

    }


    private static class CustomFutureTask<R> extends FutureTask {

        private String mTag;
        private ThreadType mThreadType;
        private long mDelay;

        public CustomFutureTask(final Runnable runnable, String tag, ThreadType threadType, long delay) {
            this(new Callable() {
                @Override
                public R call() throws Exception {
                    try {
                        runnable.run();
                    } catch (Exception e) {
                        throwExceptionIfNeed(e);
                    }
                    return null;
                }
            }, tag, threadType, delay);
        }

        public CustomFutureTask(final Callable callable, String tag, ThreadType threadType, long delay) {
            super(callable);
            mTag = tag;
            mThreadType = threadType;
            mDelay = delay;
        }


        @Override
        public void done() {
            ThreadManager.getInstance().remove(this);
        }

        public String getTag() {
            return mTag;
        }

        public ThreadType getThreadType() {
            return mThreadType;
        }

        public long getDelay() {
            return mDelay;
        }

    }

    public static void throwExceptionIfNeed(Exception e) {
        log(e.toString());
        if (isDebug()) {
            WMELog.catchException(e);
            System.exit(0);//因为外部catch Throwable了
        }
    }

    private static boolean sDebug = CommonConfig.isDebug();

    private static void setDebug(boolean debug) {
        sDebug = debug;
    }

    private static boolean isDebug() {
        return sDebug;
    }

    private static void log(String msg) {
        if (isDebug()) {
            Log.i(TAG, msg);
        }
    }
}
