package com.lumkon.common.bean.workflow.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 智能体工作流运行请求
 */
@Data
public class WfAgentRunRequest {

    /**
     * 工作流模板id
     */
    private Long templateId;

    /**
     * 用户原始需求文本
     */
    private String inputText;

    /**
     * 结构化表单值
     */
    private Map<String, Object> values;

    /**
     * 来源用户消息id
     */
    private Long triggerId;

    /**
     * 幂等请求键
     */
    private String requestKey;

    /**
     * 父级工作流调用链
     */
    private List<Long> callChain;
}
