package com.sankuai.keepalive.monitor;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2018/12/13.
 */

public interface IPolling {

    int POLLING_TYPE_PUSH = 1;
    int POLLING_TYPE_BACKGROUND = 2;
    int POLLING_TYPE_REFRESH = 3;

    /**
     * 点亮设备后拉单
     */
    int POLLING_TYPE_BRIGHT = 4;

    int JOB_ID_POLLING = 1;

    String ACTION_POLLING_JOB = "com.sankuai.keepalive.ACTION_POLLING_JOB";

    enum Action {
        APP_START, START, SUCCESS, FAIL
    }
}
