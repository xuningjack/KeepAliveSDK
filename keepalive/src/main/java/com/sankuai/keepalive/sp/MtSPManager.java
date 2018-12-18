package com.sankuai.keepalive.sp;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.support.annotation.NonNull;
import android.text.TextUtils;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;
import com.sankuai.keepalive.bean.JsonBean;
import com.sankuai.keepalive.thread.ThreadManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Observer;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by shen on 17/6/1.
 */

public class MtSPManager extends SPManager {

    public static final String TAG = "MtSPManager";
    private static final String FILE_PREFIX_LIST = "list_";
    private static final String FILE_PREFIX_BEAN = "";
    public static final String KEY_BEAN_VALUE = "KEY_BEAN_VALUE";

    private static volatile MtSPManager sInstance;
    private String mFileName;

    private HashMap<String, Object> mJsonBeanCache = new HashMap<>();
    private ConcurrentHashMap<Class, String> mKeyMap = new ConcurrentHashMap<>();

    private MtSPManager() {
        super();
        mFileName = CommonConfig.getContext().getPackageName() + "_preferences";
    }

    public static MtSPManager getInstance() {
        if (sInstance == null) {
            synchronized (MtSPManager.class) {
                if (sInstance == null) {
                    sInstance = new MtSPManager();
                }
            }
        }
        return sInstance;
    }

    @Override
    public String getFileName() {
        return mFileName;
    }

    @Override
    public synchronized void init(Context context) {
        super.init(context);
        WMELog.d(TAG, "init context:" + context);
    }

    /**
     * suggest use {@link #saveJsonBean(String, JsonBean)}
     */
    @Deprecated
    public <T extends JsonBean> void saveJsonBean(@NonNull T value) {
        saveJsonBean(getKey(value.getClass()), value);
    }

    private Handler mHandler = new Handler(Looper.getMainLooper());

    public <T extends JsonBean> void saveJsonBean(@NonNull String key, final T value) {
        final String fileName = getJsonBeanFileName(key);
        synchronized (mJsonBeanCache) {
            mJsonBeanCache.put(fileName, value);
        }
        if (value == null) {
            putString(fileName, KEY_BEAN_VALUE, null);
        } else {
            ThreadManager.getInstance().post(ThreadManager.ThreadType.SP, new Runnable() {
                @Override
                public void run() {
                    final String valueStr = value.toJSONString();
                    mHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            putString(fileName, KEY_BEAN_VALUE, valueStr);
                        }
                    });

                }
            });
        }
    }

    /**
     * suggest use {@link #getJsonBean(String, Class, JsonBean)}
     */
    @Deprecated
    public <T extends JsonBean> T getJsonBean(@NonNull Class<? extends JsonBean<T>> clazz) {
        return getJsonBean(clazz, null);
    }

    public <T extends JsonBean> T getJsonBean(@NonNull String key, @NonNull Class<? extends JsonBean<T>> clazz, T defValue) {
        String fileName = getJsonBeanFileName(key);
        synchronized (mJsonBeanCache) {
            Object jsonBean = mJsonBeanCache.get(fileName);
            if (jsonBean != null) {
                try {
                    return (T) jsonBean;
                } catch (Exception e) {
                    WMELog.e(TAG, e);
                }
            }
        }

        String jsonStr = getString(fileName, KEY_BEAN_VALUE, null);
        T bean = null;
        try {
            bean = (clazz.newInstance()).parseJSON(jsonStr);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (bean == null) {
            bean = defValue;
        }
        return bean;
    }

    /**
     * suggest use {@link #getJsonBean(String, Class, JsonBean)}
     */
    @Deprecated
    public <T extends JsonBean> T getJsonBean(@NonNull Class<? extends JsonBean<T>> clazz, T defValue) {
        return getJsonBean(getKey(clazz), clazz, defValue);
    }

    public void removeJsonBean(Class<? extends JsonBean> clazz) {
        String key = getKey(clazz);
        String fileName = getJsonBeanFileName(key);
        synchronized (mJsonBeanCache) {
            mJsonBeanCache.remove(fileName);
        }
        removeAll(fileName);
    }

    public String getJsonBeanListFileName(@NonNull String key) {
        return FILE_PREFIX_LIST + key;
    }

    public static String getJsonBeanFileName(@NonNull String key) {
        return FILE_PREFIX_BEAN + key;
    }

    public <T extends JsonBean> void saveJsonBeanList(@NonNull Class itemClass, List<T> values) {
        saveJsonBeanList(getKey(itemClass), values);
    }

    public <T extends JsonBean> void saveJsonBeanList(@NonNull String key, List<T> values) {
        if (values == null || values.size() < 1) {
            removeJsonBeanList(key);
            return;
        }

        String fileName = getJsonBeanListFileName(key);
        removeAll(fileName);//清除原有SP文件下数据列表,避免增加或减少列后，还有原来的数据

        synchronized (mJsonBeanCache) {
            mJsonBeanCache.put(fileName, values);
        }

        JsonBean itemObj;
        for (int i = 0; values != null && i < values.size(); i++) {
            itemObj = values.get(i);
            String jsonStr = itemObj.toJSONString();
            putString(fileName, KEY_BEAN_VALUE + i, jsonStr, false);
        }

        //TODO JsonBeanList暂时不支持IPC
        notifyPreferenceChanged(fileName, key, values, false);
    }

    @Deprecated
    public <T extends JsonBean> List<T> getJsonBeanList(Class<? extends JsonBean<T>> clazz) {
        return getJsonBeanList(getKey(clazz), clazz);
    }

    public <T extends JsonBean> List<T> getJsonBeanList(@NonNull String key, Class<? extends JsonBean<T>> clazz) {
        String fileName = getJsonBeanListFileName(key);
        synchronized (mJsonBeanCache) {
            Object object = mJsonBeanCache.get(fileName);
            if (object != null) {
                try {
                    return (List<T>) object;
                } catch (Exception e) {
                    WMELog.e(TAG, e);
                }
            }
        }

        List<T> beans = null;

        JsonBean<T> bean = null;
        beans = new ArrayList<>();
        try {
            bean = clazz.newInstance();
        } catch (InstantiationException e) {
            e.printStackTrace();
            if (CommonConfig.isDebug()) {
                throw new RuntimeException(e);
            }
        } catch (IllegalAccessException e) {
            e.printStackTrace();
            if (CommonConfig.isDebug()) {
                throw new RuntimeException(e);
            }
        }

        for (int i = 0; i < Integer.MAX_VALUE; i++) {
            String jsonStr = getString(fileName, KEY_BEAN_VALUE + i, null);
            if (!TextUtils.isEmpty(jsonStr)) {
                T item = bean.parseJSON(jsonStr);
                beans.add(item);
            } else {
                break;
            }
        }
        return beans;

    }

    public void removeJsonBeanList(@NonNull Class itemClass) {
        removeJsonBeanList(getKey(itemClass));
    }

    public void removeJsonBeanList(@NonNull String key) {
        String fileName = getJsonBeanListFileName(key);

        synchronized (mJsonBeanCache) {
            mJsonBeanCache.remove(fileName);
        }
        removeAll(fileName);
        notifyPreferenceChanged(fileName, key, null, false);
    }

    public void registerObserver(Class<? extends JsonBean> clazz, Observer observer) {
        String key = getKey(clazz);
        registerObserver(getJsonBeanFileName(key), KEY_BEAN_VALUE, observer);
    }

    public void registerJsonBeanListObserver(@NonNull String key, Observer observer) {
        registerObserver(getJsonBeanListFileName(key), key, observer);
    }

    public void unRegisterJsonBeanListObserver(@NonNull String key, Observer observer) {
        unRegisterObserver(getJsonBeanListFileName(key), key, observer);
    }

    public void unRegisterObserver(Class<? extends JsonBean> clazz, Observer observer) {
        String key = getKey(clazz);
        unRegisterObserver(getJsonBeanFileName(key), KEY_BEAN_VALUE, observer);
    }

    @Override
    protected void logD(String tag, String msg) {
        WMELog.d(tag, msg);
    }

    @Override
    protected void logE(String tag, String msg) {
        WMELog.e(tag, new Exception(msg));
    }

    public void clearCache() {
        if (mJsonBeanCache != null) {
            synchronized (mJsonBeanCache) {
                mJsonBeanCache.clear();
            }
        }

        if (mKeyMap != null) {
            mKeyMap.clear();
        }
    }

    private String getKey(Class<? extends JsonBean> jsonBeanClass) {
        String key = mKeyMap.get(jsonBeanClass);
        if (key != null) {
            return key;
        }
        StoreKey storeKeys = jsonBeanClass.getAnnotation(StoreKey.class);
        if (storeKeys != null) {
            key = storeKeys.key();
        } else {
            key = jsonBeanClass.getName();
        }
        mKeyMap.put(jsonBeanClass, key);
        return key;
    }
}
