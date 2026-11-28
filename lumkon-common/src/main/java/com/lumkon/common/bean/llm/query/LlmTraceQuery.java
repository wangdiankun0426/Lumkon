package com.lumkon.common.bean.llm.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路查询参数
 */
@Data
public class LlmTraceQuery extends BaseQuery {

    /**
     * 链路追踪id
     */
    private String traceId;

    /**
     * 调用场景编码
     */
    private String scene;

    /**
     * 使用人id
     */
    private Long userId;

    /**
     * 状态：1成功，-1失败
     */
    private Integer status;

    /**
     * 起始时间
     */
    private String startTime;

    /**
     * 结束时间
     */
    private String endTime;
}
