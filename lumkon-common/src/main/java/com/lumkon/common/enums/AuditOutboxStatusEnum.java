package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计发件箱状态
 */
public enum AuditOutboxStatusEnum {
    /**
     * 待发布
     */
    NEW,
    /**
     * 已抢占
     */
    CLAIMED,
    /**
     * 已发布
     */
    PUBLISHED,
    /**
     * 死信
     */
    DEAD
}
