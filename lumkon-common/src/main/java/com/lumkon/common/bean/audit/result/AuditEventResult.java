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
     * 使用平台
     */
    private Integer loginPlatform;

    /**
     * 使用平台名称
     */
    private String loginPlatformName;


    /**
     * 操作对象类型，对应 ObjectTypeEnum 编码
     */
    private Integer objectType;

    /**
     * 操作对象类型名称
     */
    private String objectTypeName;

    /**
     * 操作对象id
     */
    private Long objectId;


    /**
     * 结果：1成功，2失败，3已拒绝
     */
    private Integer result;

    /**
     * 结果名称
     */
    private String resultName;

    /**
     * 失败原因
     */
    private String failReason;



    /**
     * 来源IP
     */
    private String sourceIp;

    /**
     * 来源地区
     */
    private String ipRegion;

    /**
     * 链路追踪id
     */
    private String traceId;
}