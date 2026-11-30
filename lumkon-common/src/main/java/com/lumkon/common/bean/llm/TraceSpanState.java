package com.lumkon.common.bean.llm;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * 模型调用span的起始状态快照
 */
@Data
public class TraceSpanState {

    /**
     * 链路追踪id
     */
    private final String traceId;

    /**
     * span唯一id
     */
    private final String spanId;

    /**
     * 调用开始毫秒时间戳
     */
    private final long startMillis;

    /**
     * 租户id
     */
    private final Long tenantId;

    /**
     * 使用人id
     */
    private final Long userId;

    /**
     * 部门id
     */
    private final Long deptId;

    /**
     * 调用场景编码
     */
    private final String scene;
}
