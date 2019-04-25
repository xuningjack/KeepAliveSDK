package com.sankuai.meituan.keepalive.util;

/**
 * 类描述：
 * 作者：Created by qiuyue03 on 2019/4/25.
 */

public final class CommonSnifferConstants {
    /**
     * 视频下载监控
     */

    public static final String MODULES_VIDEO_DOWNLOAD = "modules_video_download";



    public static final String TYPE_DOWNLOAD_FAILED = "TYPE_DOWNLOAD_FAIL";

    public static final String TYPE_DOWNLOAD_TIMEOUT = "TYPE_DOWNLOAD_TIMEOUT";

    public static final String TYPE_DOWNLOAD_SUCCESS = "TYPE_DOWNLOAD_SUCCESS";

    public static final String TYPE_UPLOAD_FAILED = "TYPE_UPLOAD_FAIL";

    public static final String TYPE_UPLOAD_FAILED_FILE_NOT_FOUND = "TYPE_UPLOAD_FAIL_NOT_FOUND";

    public static final String TYPE_UPLOAD_FAILED_NET_CODE_499 = "TYPE_UPLOAD_FAIL_NET_CODE_499";

    public static final String TYPE_UPLOAD_FAILED_NET_CODE_NOT_200 = "TYPE_UPLOAD_FAIL_NET_CODE_NOT_200";

    public static final String TYPE_UPLOAD_FAILED_EXCEPTION = "TYPE_UPLOAD_FAIL_EXCEPTION";

    /**
     * 视频上传监控
     */
    public static final String MODULES_VIDEO_UPLOAD = "modules_video_upload";

    public static final String TYPE_UPLOAD_SUCCESS = "TYPE_UPLOAD_SUCCESS";

    public static final String TYPE_DEFAULT = "default";//基础功能监控

    public static final String BUSINESS_ORDER = "business_order";

    public static final String ORDER_RING_WHILE_PHONE_MUTE = "order_ring_while_phone_mute";

    //静音时订单响铃，最大音量
    public static final String MAX_VOLUME_WHILE_ORDER_RING = "MAX_VOLUME_WHILE_ORDER_RING";

    //静音时订单响铃，保持静音
    public static final String STAY_MUTE_WHILE_ORDER_RING = "STAY_MUTE_WHILE_ORDER_RING";

    //静音时订单响铃，调最大音量出现异常
    public static final String MAX_VOLUME_EXCEPTION_WHILE_ORDER_RING = "MAX_VOLUME_EXCEPTION_WHILE_ORDER_RING";

    //静音时订单响铃，弹出询问对话框
    public static final String ASK_DIALOG_SHOW_WHILE_ORDER_RING = "ASK_DIALOG_SHOW_WHILE_ORDER_RING";

    /**
     * 轮询的notificationchannel监控
     *
     */
    public static final String NOTIFICATION_CHANNEL = "notification_channel";

    public static final String POLLING_NOTIFICATION_CHANNEL = "polling_channel";

    public static final String POLLING_CHANNEL_IMPORTANCE_NORMAL = "polling_channel_normal";

    public static final String POLLING_CHANNEL_IMPORTANCE_UNNORMAL = "polling_channel_unnormal";

}
