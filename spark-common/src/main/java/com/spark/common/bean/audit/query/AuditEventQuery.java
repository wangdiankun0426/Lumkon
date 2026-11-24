package com.spark.common.bean.audit.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.spark.common.bean.base.BaseQuery;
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
     * 操作人名称
     */
    private String actorName;

    /**
     * 登录尝试账号
     */
    private String attemptAccount;

    /**
     * 资源名称
     */
    private String resourceName;

    /**
     * 来源IP
     */
    private String sourceIp;

    /**
     * 链路追踪id
     */
    private String traceId;

    /**
     * 审计分类，服务端按入口设置不接收前端传值
     */
    @JsonIgnore
    private String category;
}