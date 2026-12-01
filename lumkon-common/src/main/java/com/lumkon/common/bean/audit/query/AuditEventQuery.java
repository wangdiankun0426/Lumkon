package com.lumkon.common.bean.audit.query;

import com.lumkon.common.bean.base.BaseQuery;

import java.util.List;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件查询
 */
@Data
public class AuditEventQuery extends BaseQuery {

    /**
     * 事件开始时间
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant startTime;

    /**
     * 事件结束时间
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant endTime;

    /**
     * 动作编码
     */
    private String action;

    /**
     * 结果：SUCCESS成功，FAILURE失败，DENIED已拒绝
     */
    private String result;

    /**
     * 操作人id
     */
    private Long actorId;

    /**
     * 使用平台
     */
    private Integer loginPlatform;

    /**
     * 来源地区
     */
    private String ipRegion;

    /**
     * 来源IP
     */
    private String sourceIp;

    /**
     * 链路追踪id
     */
    private String traceId;


    /**
     * 命中动作集合，审计分类tab按操作类型枚举的审计分类派生
     */
    private List<String> actionIn;

    /**
     * 排除动作集合，操作审计tab排除认证动作
     */
    private List<String> actionNotIn;
}
