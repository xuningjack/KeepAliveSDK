package com.sankuai.meituan.keepalive.sharkPush;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;

import com.dianping.nvnetwork.NVGlobal;
import com.dianping.nvnetwork.Response;
import com.dianping.sharkpush.SharkPush;
import com.dianping.sharkpush.SharkPushRequest;
import com.sankuai.meituan.keepalive.util.TopAppUtil;

import java.util.List;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/5/31.
 */

public class SharkPushManager {
    private int activityStartCount = 0;

    private SharkPushManager() {
    }

    private static volatile SharkPushManager instance = null;

    public static SharkPushManager getInstance() {
        if (instance == null) {
            synchronized(SharkPushManager.class) {
                if (instance == null) {
                    instance = new SharkPushManager();
                }
            }
        }
        return instance;
    }

    /**
     * 初始化SharkPush SDK
     * 初始化配置
     * @param context
     * @param appId    app在移动之家生成的应用ID
     * @param unionid  设备的唯一标识符，可通过unionId在cat监控查询端到端用户日志
     * @param debugShark  sharkDebug环境
     * @param initSharkInSDK  是否在SDK内部初始化shark
     */
    public void initSharkPush(Context context, int appId, final String unionid, boolean debugShark, boolean initSharkInSDK) {
        if (initSharkInSDK) {
            NVGlobal.disableWns(true);
            NVGlobal.init(context, appId, new NVGlobal.UnionidCallback() {
                @Override
                public String unionid() {
                    return unionid;
                }
            });
            //这块这么调用的背景比较复杂，具体请参考wiki：https://km.sankuai.com/page/64864967
            if (!debugShark) {
                NVGlobal.setDebug(false);
            } else {
                NVGlobal.setDebug(true);
                NVGlobal.debugTunnelAddress("10.72.197.200", 8000);
                NVGlobal.setForceTunnel(Response.TUNNEL_HTTP);
            }
        }


        SharkPush.init();

        if (initSharkInSDK) {
            TopAppUtil.CustomActivityLifecycle customActivityLifecycle = new TopAppUtil.CustomActivityLifecycle() {
                @Override
                public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                    activityStartCount++;
                    if (activityStartCount == 1) {
                        NVGlobal.setBackgroundMode(false);
                    }

                }

                @Override
                public void onActivityStopped(Activity activity) {
                    activityStartCount--; //数值从1到0说明是从前台切到后台
                    if (activityStartCount == 0) {
                        NVGlobal.setBackgroundMode(true);
                    }

                }
            };
            TopAppUtil.registerCustomActivityLifeCycle(customActivityLifecycle);
        }
    }

    public int registerPush(String cmd, SharkPushRequest.PushCallback callback) {
        return SharkPush.registerPush(cmd, callback);
    }

    public int registerPush(List<String> cmdList, SharkPushRequest.PushCallback callback) {
        StringBuilder stringBuilder = new StringBuilder();
        for (String cmd : cmdList) {
            if (!TextUtils.isEmpty(cmd)) {
                if (stringBuilder.length() > 0) {
                    stringBuilder.append("|");
                }
                stringBuilder.append(cmd);
            }
        }
        return SharkPush.registerPush(stringBuilder.toString(), callback);
    }

    public void unRegisterPush(int requestId) {
        SharkPush.unRegisterPush(requestId);
    }

    /**
     * 当unionid改变时调用
     * @param newUnionid
     */
    public void updateUnionid(String newUnionid) {
        SharkPush.updateUnionid(newUnionid);
    }

    /**
     * Shark在setBackgroundMode(false);后才建立长连。前后台切换回调的逻辑不可省略。
     * @param mode
     */
    public void setBackgroundMode(boolean mode) {
        NVGlobal.setBackgroundMode(mode);
    }

    /**
     * 刷新网络配置(一般不需要手动触发)
     */
    public void refreshConfig() {
        NVGlobal.refreshConfig();
    }

    /**
     * 网络诊断（网络sdk会保存最近16条网络请求错误信息）
     * @return
     */
    public String diagnosisInfo() {
        return NVGlobal.diagnosisInfo();
    }

    /**
     * 开启多进程支持(支持子进程走长链通道)
     * @param support
     */
    public void setMultiProcessSupport(boolean support) {
        NVGlobal.setMultiProcessSupport(support);
    }

    /**
     * 设备的唯一标识符
     * @return
     */
    public String getUnionid() {
        return NVGlobal.unionid();
    }

}
