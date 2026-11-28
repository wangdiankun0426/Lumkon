package com.lumkon.common.bean.audit.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

import java.time.Instant;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件发件箱
 */
@Data
public class AuditEventOutbox extends BaseEntity {

    /**
     * 事件唯一id
     */
    private String eventId;

    /**
     * 事件消息JSON
     */
    private String payload;

    /**
     * 状态：NEW待发布，CLAIMED已抢占，PUBLISHED已发布，DEAD死信
     */
    private String status;

    /**
     * 抢占节点标识
     */
    private String claimOwner;

    /**
     * 抢占有效期截止时间
     */
    private Instant claimUntil;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 下次重试时间
     */
    private Instant nextRetryTime;

    /**
     * 最近一次失败原因
     */
    private String lastError;

    /**
     * 发布成功时间
     */
    private Instant publishedTime;
}