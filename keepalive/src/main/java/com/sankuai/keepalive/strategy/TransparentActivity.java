package com.sankuai.keepalive.strategy;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;

import com.sankuai.keepalive.base.CommonConfig;
import com.sankuai.keepalive.base.WMELog;
import com.sankuai.keepalive.util.NetworkUtil;
import com.sankuai.keepalive.util.PollingUtil;

import java.lang.ref.WeakReference;

/**
 * Created by shen on 17/3/7.
 */


public class TransparentActivity extends Activity {

    private static final String TAG = TransparentActivity.class.getSimpleName();

    private static final String EXTRA_POLLING_TYPE = "polling_type";
    private static final int MSG_CHECK = 0;

    private static class CheckHandler extends Handler {
        private WeakReference<TransparentActivity> mActivity;
        public int mRestTryTimes = 3;
        public int mPollingType;

        public CheckHandler(TransparentActivity activity) {
            mActivity = new WeakReference<TransparentActivity>(activity);
        }
        @Override
        public void handleMessage(Message msg) {
            TransparentActivity activity = mActivity.get();
            if (activity == null) {
                return;
            }

            if (msg.what == MSG_CHECK) {
                startCheck();
            }
        }

        private void startCheck() {
            WMELog.d(TAG, "startCheck");
            if ((mRestTryTimes--) > 0) {
                WMELog.d(TAG, "mRestTryTimes:" + mRestTryTimes);
                if (NetworkUtil.isConnected(CommonConfig.getContext())) {
                    onComplete(true);
                    return;
                }
                sendEmptyMessageDelayed(MSG_CHECK, 500);
            } else {
                onComplete(false);
            }
        }

        private void onComplete(boolean isConnected) {
            WMELog.d(TAG, "onComplete isConnected:" + isConnected + " mPollingType:" + mPollingType);
            PollingUtil.startPolling(null, CommonConfig.getContext(), mPollingType);
            if (mActivity != null && mActivity.get() != null) {
                mActivity.get().finish();
            }
        }
    }

    public static boolean startInvokeNetwork(Context context, int pollingType) {
        Intent intent = new Intent(context, TransparentActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra(EXTRA_POLLING_TYPE, pollingType);
        try {
            context.startActivity(intent);
            WMELog.d(TAG, "startInvokeNetwork");
            return true;
        } catch (Exception e) {
            if (CommonConfig.isDebug()) {
                throw e;
            }
            return false;
        }
    }

//    public static boolean needInvokeXiaoMi(Context context) {
//        return !TopAppUtil.isForeground()
//                && DeviceUtil.isXiaoMi()
//                && DeviceUtil.isScreenOn(context)
//                && !NetworkUtil.isConnected(context);
//    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CheckHandler handler = new CheckHandler(this);
        handler.mPollingType = getIntent().getIntExtra(EXTRA_POLLING_TYPE, PollingUtil.POLLING_TYPE_BACKGROUND);
        handler.sendEmptyMessage(MSG_CHECK);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

}

