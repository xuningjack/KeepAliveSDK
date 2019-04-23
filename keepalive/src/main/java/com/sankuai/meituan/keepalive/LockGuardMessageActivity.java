package com.sankuai.meituan.keepalive;

import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import com.sankuai.wme.baseui.activity.BaseActivity;
import com.sankuai.wme.common.R;
import com.sankuai.wme.utils.WMELog;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/3/13.
 */

public class LockGuardMessageActivity extends BaseActivity {

    private final static String TAG = "LockGuardMessageActivity";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.requestWindowFeature(Window.FEATURE_NO_TITLE);
        getSupportActionBar().hide();// 隐藏ActionBar
        WMELog.i(TAG, "onCreate:启动了消息内容的activity ");
        Window win = getWindow();
        win.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED //锁屏状态下显示
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON //保持屏幕长亮
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON); //打开屏幕


        setContentView(R.layout.activity_message);
        findViewById(R.id.ll_lock).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
