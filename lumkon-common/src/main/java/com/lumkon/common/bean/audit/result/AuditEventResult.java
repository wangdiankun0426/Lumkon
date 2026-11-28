package com.lumkon.common.bean.audit.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件展示结果
 */
@Data
public class AuditEventResult extends BaseResult {

    /**
     * 事件唯一id
     */
    private String eventId;

    /**
     * 审计分类：AUTH认证，OPERATE操作
     */
    private String category;

    /**
     * 审计分类名称
     */
    private String categoryName;

    /**
     * 动作编码
     */
    private String action;

    /**
     * 动作名称
     */
    private String actionName;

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
     * 结果名称
     */
    private String resultName;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 变更前值
     */
    private Map<String, Object> beforeValue;

    /**
     * 变更后值
     */
    private Map<String, Object> afterValue;

    /**
     * 来源IP
     */
    private String sourceIp;

    /**
     * 链路追踪id
     */
    private String traceId;
}