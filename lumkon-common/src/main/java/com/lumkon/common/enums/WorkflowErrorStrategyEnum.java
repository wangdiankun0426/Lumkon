package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 21:00:00
 * workFlow节点错误处理策略枚举
 */
public enum WorkflowErrorStrategyEnum {
    NONE("none", "终止"),
    DEFAULT_VALUE("defaultValue", "默认值"),
    FAIL_BRANCH("failBranch", "失败分支");

    private String value;

    private String desc;

    WorkflowErrorStrategyEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 根据策略值查找枚举
     *
     * @param value 策略值
     * @return 枚举，未命中返回终止
     */
    public static WorkflowErrorStrategyEnum indexOf(String value) {
        for (WorkflowErrorStrategyEnum item : WorkflowErrorStrategyEnum.values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return NONE;
    }

    public String getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }

}