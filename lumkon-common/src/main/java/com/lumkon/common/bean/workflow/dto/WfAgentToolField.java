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
 * 智能体工作流工具字段定义
 */
@Data
public class WfAgentToolField {

    /**
     * 字段编码
     */
    private String code;

    /**
     * 字段标题
     */
    private String label;

    /**
     * 字段类型
     */
    private String type;

    /**
     * 是否必填
     */
    private boolean required;

    /**
     * 字段说明
     */
    private String description;

    /**
     * 可选值列表
     */
    private List<String> optionValues;
}
