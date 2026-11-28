package com.lumkon.common.bean.workflow.dto;

import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 智能体工作流工具定义
 */
@Data
public class WfAgentToolDefinition {

    /**
     * 工作流模板id
     */
    private Long templateId;

    /**
     * 工作流名称
     */
    private String name;

    /**
     * 工作流描述
     */
    private String description;

    /**
     * 是否绑定输入表单
     */
    private boolean formBound;

    /**
     * 输入字段列表
     */
    private List<WfAgentToolField> fields;
}
