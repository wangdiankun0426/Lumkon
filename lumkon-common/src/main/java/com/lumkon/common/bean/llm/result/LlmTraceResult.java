package com.lumkon.common.bean.llm.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路聚合行
 */
@Data
public class LlmTraceResult extends BaseResult {

    /**
     * 链路追踪id
     */
    private String traceId;

    /**
     * 租户id
     */
    private Long tenantId;

    /**
     * 使用人id
     */
    private Long userId;

    /**
     * 使用人名称
     */
    private String userName;

    /**
     * 链路开始时间
     */
    private Timestamp startDt;

    /**
     * span总数
     */
    private Long spanCount;

    /**
     * 模型调用数
     */
    private Long modelCount;

    /**
     * 工具调用数
     */
    private Long toolCount;

    /**
     * 知识检索数
     */
    private Long retrieveCount;

    /**
     * 失败span数
     */
    private Long errorCount;

    /**
     * 总耗时毫秒
     */
    private Long totalLatencyMs;

    /**
     * 输入token总数
     */
    private Long inputTokens;

    /**
     * 输出token总数
     */
    private Long outputTokens;

    /**
     * 场景编码集合
     */
    private String scenes;

    /**
     * 场景名称集合
     */
    private String sceneName;
}
