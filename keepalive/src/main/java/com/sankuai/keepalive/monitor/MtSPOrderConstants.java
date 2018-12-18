package com.sankuai.keepalive.monitor;

/**
 * @author shen create on 2018/6/17.
 */

public class MtSPOrderConstants {
    public static final String KEY_HOST = "KEY_HOST";

    public static final String KEY_OLD_POI_ID = "KEY_OLD_POI_ID";
    public static final String KEY_OLD_POI_STATUS = "KEY_OLD_POI_STATUS";
    public static final String KEY_OLD_POI_REST_TYPE = "KEY_OLD_POI_REST_TYPE";

    public static final String KEY_HAS_SHOW_NO_WEIGHTED = "KEY_HAS_SHOW_NO_WEIGHTED";
    public static final String KEY_HAS_SHOW_WEIGHTED_OUT_OF_DATE_GUIDE_TIME = "KEY_HAS_SHOW_WEIGHTED_OUT_OF_DATE_GUIDE_TIME";

    // 铃音类型设置
    public static final String KEY_SOUND_TYPE_INDEX = "KEY_SOUND_TYPE_INDEX";

    //声音设置
    public static final String KEY_SOUND_INDEX_ORDER = "KEY_SOUND_INDEX_ORDER";
    public static final String KEY_SET_SOUND_MAX = "KEY_SET_SOUND_MAX";

    public static final String KEY_SHOW_SETTING_GUIDES = "KEY_SHOW_SETTING_GUIDES";
    public static final String KEY_SHOW_SETTING_GUIDES_TIMES = "KEY_SHOW_SETTING_GUIDES_TIMES";
    public static final String KEY_LAST_ALERT_POLLING_UNNORMAL_DIALOG_TIME = "key_last_alert_polling_unnormal_dialog_time";
    public static final String KEY_TIPLIST_INGOR_SHOW = "key_tiplist_ingor_show";

    //登陆
    public static final String KEY_CHECK_NEW_DEVICE_OPEN = "KEY_CHECK_NEW_DEVICE_OPEN";
    public static final String KEY_BIND_PHONE = "KEY_BIND_PHONE";

    public final static String PREF_EXPAND_SWITCH = "pref_expand_switch";

    //最后一次拒绝时间戳
    public final static String KEY_REJECT_REFUND_TIMESTAMP = "reject_refund_timestamp";

    //修改配送费价格,弹出dialog的msg文案(syncReasons接口获取)
    public final static String KEY_LOGISTICS_MODIFY_PROMPT = "logisticsModifyPrompt";

    public final static String KEY_PRE_ORDER_SETTING_TIME = "preOrderReminderList";



    //轮询时间记录
    public static final String KEY_POLLING_TIME = "key_polling_time";
    public static final String KEY_POLLING_SUCCESS_TIME = "key_polling_success_time";
    public static final String KEY_LOGIN_SUCCESS_TIME = "key_login_success_time";
    public static final String KEY_LOGOUT_BY_USER = "key_logout_by_user";
    public static final String KEY_LAST_WAKE_TIME = "last_wake_time";

    //H5 验签的webHost
    public final static String KEY_WEB_HOST = "webHost";

    //点评在线客服url
    public static final String KEY_DIAN_PING_SERVICE_URL = "key_dian_ping_service_url";
    /**
     * 招牌菜上限文案
     */
    public static final String KEY_SIGN_PRODUCT_TIP = "key_sign_product_tip";
    //点评在线客服入口开关
    public static final String KEY_SHOP_CENTER_SWITCH = "key_shop_center_switch";

    //同步订单的时间戳
    public static final String KEY_ORDER_SYNC_CTIME = "key_order_sync_ctime";
    public static final String KEY_ORDER_SYNC_UTIME = "key_order_sync_utime";
    public static final String KEY_ORDER_SYNC_DAYSEQ = "key_order_sync_dayseq";

    //可视化轮询记录
    public static final String KEY_LAST_POLLING_TIME = "last_polling_time";

    //菜品校验规则
    public static final String KEY_VALID_ARGS = "key_valid_args";

    /**
     * 需要显示拉单解决方案对话框
     */
    public static final String KEY_SHOW_SOLVE_POLLING = "key_show_show_solve_polling";
    public static final String KEY_SHOW_SOLVE_POLLING_TIMES = "key_show_show_solve_polling_times";
    public static final String KEY_LAST_SHOW_SOLVE_POLLING_TIME = "key_last_show_show_solve_polling_time";

    public static final String KEY_LAST_BRIGHT_DEVICE_NETWORK_RESULT = "key_last_bright_device_network_result";

    /**
     * 风控上报Host
     */
    public static final String KEY_BROOK_HOST = "key_brook_host";

    //隐私号运营商出问题，降级策略弹窗文案
    public static final String KEY_FORCE_REFRESH_ORDER_TIPS = "key_force_refresh_order_tips";

    /**
     * 气泡点击数据保存的pref文件，方便切换数据时清除
     */
    public static final String KEY_POP_FILE = "key_file_pop";

    //控制配送协议签署dialog的每天弹出一次
    public static final String KEY_LICENSE_SIGNED_SHOW_DATE = "key_license_signed_show_date";

    /**
     * 未读消息数目
     */
    public static final String KEY_UNREAD_MESSAGE_COUNT = "key_unread_message_count";
    //请求昨日进行中订单失败次数
    public static final String KEY_PAST_ORDER_FAIL_COUNT = "key_past_order_fail_count";


    public static final String KEY_LAST_FINGERPRINT_REPORT_DAY = "key_last_fingerprint_report_day";

    public static final String KEY_APP_START_COUNT = "key_app_start_count";

    public static final int MAX_SHOW_OPEN_GPRS_TIP_TIMES = 20;
    public static final String KEY_OPEN_GPRS_TIP_DISMISSED_BY_USER = "key_open_gprs_tip_dismissed_by_user";

    //可升级全城送混合送红点提示
    public static final String KEY_UPGRADE_DELIVERY_TIPS = "key_upgrade_delivery_tips";

    //获取通知栏权限云控开关
    public static final String KEY_NOTIFICATION_PERMISSION = "key_notification_permission";
    //获取通知栏权限每天仅弹一次
    public static final String KEY_GRANT_NOTIFICATION_GUIDE_SHOW_DATE = "key_grant_notification_guide_show_date";
    //当天急速退订单已读数
    public static final String KEY_ORDER_CANCEL = "key_order_cancel_count";
    public static final String KEY_ORDER_CANCEL_TIME = "key_order_cancel_count_time";
    //急速退运营文案拉取时间
    public static final String KEY_REFUND_IMG_UPDATE_TIME = "key_refund_img_update_time";
    //急速退文案列表
    public static final String KEY_REFUND_IMG_LIST = "key_refund_img_list";
    //自动接单红点显示
    public static final String KEY_AUTO_ACCEPT_ORDER_TIPS = "key_auto_accept_order_tips";
    //自动接单保持屏幕常亮
    public static final String KEY_AUTO_ACCEPT_ORDER_KEEP_SCREEN = "key_auto_accept_order_keep_screen";

    /**
     * 上次上报指纹时间，避免频繁上报
     */
    public static final String KEY_LAST_UPLOAD_TIME = "key_last_upload_time";
    public static final String KEY_LAST_UPLOAD_DEVICE_INFO_TIME = "key_last_upload_device_info_time";
    /**
     * 订单指纹上报相关最小时间间隔,单位秒
     */
    public static final String KEY_UPLOAD_GAP_TIME = "key_upload_gap_time";

    /**
     * 首次进入IM消息列表页，提示红点显示
     */
    public static final String KEY_IM_SETTING_GUIDE = "key_im_seting_guide";

    /**
     * 是否显示过IM引导弹窗
     */
    public static final String KEY_IM_GUIDE_DIALOG = "key_im_guide_dialog";

    /**
     * 是否显示过IM播放再次提醒铃声红点
     */
    public static final String KEY_IM_GUIDE_PLAY_NOTICE_SOUND = "key_im_guide_play_notice_sound";

    /**
     * 未回复警告弹窗检测时间戳
     */
    public static final String KEY_IM_UN_REPLY_ALERT_TIME_STAMP = "key_im_un_reply_alert_time_stamp";

    /**
     * 设备-POI维度，点击过备餐
     */
    public static final String KEY_CLICKED_PREPARE_FOOD = "key_clicked_prepare_food";
    /**
     * 门店设备维度，白名单下一个门店只会显示一次，商品管理中拍摄视频提示标显示
     */
    public static final String KEY_VIDEO_FOOD_TIP = "KEY_VIDEO_FOOD_TIP";
    /**
     * 门店设备维度，白名单下一个门店只会显示一次，商品编辑页拍摄视频宣传导图
     */
    public static final String KEY_VIDEO_PUBLICITY_EDITFOOD = "KEY_VIDEO_PUBLICITY_EDITFOOD";

    /**
     * 门店设备维度，白名单下一个门店只会显示一次，商品新建页拍摄视频宣传导图
     */
    public static final String KEY_VIDEO_PUBLICITY_NEWFOOD = "KEY_VIDEO_PUBLICITY_NEWFOOD";
    /**
     * 视频入口
     */
    public static final String VIDEO_OPEN_SWITCH = "VIDEO_OPEN_SWITCH";

    /**
     * 首次使用拍照录菜 设备维度
     */
    public static final String KEY_ADD_FOOD_PICTURE = "KEY_ADD_FOOD_PICTURE";

    /**
     * 上传视频渠道入口
     */
    public static final String VIDEO_UPLOAD_ENTRY = "video_upload_entry";

    /**
     * 编辑商品页的操作记录
     */
    public static final String EDIT_FOOD_PAGE_SAVE_ACTION = "edit_food_page_save_action";

    /**
     * 商品首页拉取商品分类是否需要loading
     */
    public static final String SHOW_CATEGORY_LOADING_SWITCH = "show_category_loading_switch";



}