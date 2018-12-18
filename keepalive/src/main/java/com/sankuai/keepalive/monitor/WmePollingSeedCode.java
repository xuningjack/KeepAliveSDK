package com.sankuai.keepalive.monitor;

/**
 * Created by yee on 6/11/14.
 * <p>
 * <pre>
 * code定义：https://wiki.sankuai.com/pages/viewpage.action?pageId=87577300
 * 这个wiki目前来说不再继续维护下去了
 * -----------------------------------
 * 目前的wiki请参照：
 * https://wiki.sankuai.com/pages/viewpage.action?pageId=1137536664
 * </pre>
 *
 * @author qiuyue03
 */
public interface WmePollingSeedCode {

    String CODE_ERROR_POLLING = "70000009";
    String ACTION_VOLUME_OFF = "volume_off";
    String ACTION_NETWORK_OFF = "network_off";
    String ACTION_NETWORK_FORBID = "network_forbid";
    String ACTION_ACCOUNT_LOGOUT = "account_logout";
    String ACTION_ALARM_ADJUST = "alarm_adjust";
    String ACTION_PROCESS_KILLED = "process_killed";
    String ACTION_POWER_OFF = "power_off";
    String ACTION_NO_SETTING_GUIDES = "no_setting_guides";

    /**
     * 客户端异常
     */
    String CODE_APP_EXCEPTION = "60000005";
    String ACTION_APP_EXCEPTION = "exception";

    String CODE_INVOKE_NETWORK = "70000016";
    String ACTION_INVOKE_NETWORK = "invoke_network";

}
