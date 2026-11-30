package com.lumkon.common.constant;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/6/19 8:59
 */
public class MqQueueKey {

    /**
     * 业务交换机
     */
    public final static String LUMKON_EXCHANGE = "lumkon_exchange";

    /**
     * 系统消息队列
     */
    public final static String SYS_MSG = "sysMsg";

    /**
     * 系统消息路由
     */
    public final static String SYS_MSG_KEY = "sysMsg_key";

    /**
     * 审计事件队列
     */
    public final static String AUDIT_EVENT = "auditEvent";

    /**
     * 审计事件路由
     */
    public final static String AUDIT_EVENT_KEY = "auditEvent_key";

    /**
     * 死信交换机
     */
    public final static String LUMKON_DLX = "lumkonDlx";

    /**
     * 死信队列
     */
    public final static String LUMKON_DEAD = "lumkonDead";
}
