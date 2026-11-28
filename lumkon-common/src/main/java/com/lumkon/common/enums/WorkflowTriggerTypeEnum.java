package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 工作流实例触发类型枚举
 */
public enum WorkflowTriggerTypeEnum {
    /**
     * 表单入口
     */
    FORM(1, "表单"),
    /**
     * 智能体入口
     */
    AGENT(2, "智能体"),
    /**
     * 迭代节点入口
     */
    ITERATION(3, "迭代节点"),
    ;

    /**
     * 类型值
     */
    private final Integer value;
    /**
     * 类型描述
     */
    private final String desc;

    WorkflowTriggerTypeEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public Integer getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }
}
