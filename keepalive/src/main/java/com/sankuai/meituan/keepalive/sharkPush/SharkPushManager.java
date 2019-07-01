package com.sankuai.meituan.keepalive.sharkPush;

import android.content.Context;

import com.dianping.nvnetwork.NVGlobal;
import com.dianping.sharkpush.SharkPush;
import com.dianping.sharkpush.SharkPushRequest;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/5/31.
 */

public class SharkPushManager {
    private SharkPushManager(){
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
     * 初始化配置
     * @param context
     * @param appId    app在移动之家生成的应用ID
     * @param unionid  设备的唯一标识符，可通过unionId在cat监控查询端到端用户日志
     */
    public void initNVGlobal(Context context, int appId, final String unionid) {
        NVGlobal.init(context, appId, new NVGlobal.UnionidCallback() {
            @Override
            public String unionid() {
                return unionid;
            }
        });
    }


    /**
     * 初始化SharkPush SDK
     */
    public void initSharkPush() {
        SharkPush.init();
    }

    public int registerPush(String cmd, SharkPushRequest.PushCallback callback) {
        return SharkPush.registerPush(cmd, callback);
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
