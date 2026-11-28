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
 * LLM调用链路span明细行
 */
@Data
public class LlmTraceSpanResult extends BaseResult {

    /**
     * 链路追踪id
     */
    private String traceId;

    /**
     * span唯一id
     */
    private String spanId;

    /**
     * 父span id
     */
    private String parentSpanId;

    /**
     * span类型：1模型，2工具，3检索
     */
    private Integer spanType;

    /**
     * span类型名称
     */
    private String spanTypeName;

    /**
     * 调用场景编码
     */
    private String scene;

    /**
     * 调用场景名称
     */
    private String sceneName;

    /**
     * 模型id
     */
    private Long modelId;

    /**
     * 模型名称
     */
    private String modelName;

    /**
     * 工具名称
     */
    private String toolName;

    /**
     * 检索来源：kb知识库，kg知识图谱
     */
    private String retrieveSource;

    /**
     * 检索来源名称
     */
    private String retrieveSourceName;

    /**
     * 状态：1成功，-1失败
     */
    private Integer status;

    /**
     * 错误分类编码
     */
    private String errorType;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 是否经降级：0否，1是
     */
    private Integer fallbackFlag;

    /**
     * 输入token数
     */
    private Long inputTokens;

    /**
     * 输出token数
     */
    private Long outputTokens;

    /**
     * 耗时毫秒
     */
    private Long latencyMs;

    /**
     * span开始时间
     */
    private Timestamp startDt;
}
