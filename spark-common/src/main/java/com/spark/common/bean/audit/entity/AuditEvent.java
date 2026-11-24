package com.spark.common.bean.audit.entity;

import com.spark.common.bean.base.BaseEntity;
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
 * 审计事件
 */
@Data
public class AuditEvent extends BaseEntity {

    /**
     * 事件唯一id
     */
    private String eventId;

    /**
     * 审计分类：AUTH认证，OPERATE操作
     */
    private String category;

    /**
     * 动作编码
     */
    private String action;

    /**
     * 事件发生时间
     */
    private Instant eventTime;

    /**
     * 耗时毫秒
     */
    private Long durationMs;

    /**
     * 操作人id
     */
    private Long actorId;

    /**
     * 操作人名称
     */
    private String actorName;

    /**
     * 登录尝试账号
     */
    private String attemptAccount;

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 资源id
     */
    private String resourceId;

    /**
     * 资源名称
     */
    private String resourceName;

    /**
     * 结果：SUCCESS成功，FAILURE失败，DENIED已拒绝
     */
    private String result;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 变更前值JSON
     */
    private String beforeValue;

    /**
     * 变更后值JSON
     */
    private String afterValue;

    /**
     * 来源IP
     */
    private String sourceIp;

    /**
     * 链路追踪id
     */
    private String traceId;
}