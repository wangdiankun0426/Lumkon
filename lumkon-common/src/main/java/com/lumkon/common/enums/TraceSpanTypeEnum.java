package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * 链路追踪span类型枚举
 */
public enum TraceSpanTypeEnum {

    MODEL(1, "模型调用"),
    TOOL(2, "工具调用"),
    RETRIEVE(3, "知识检索"),
    ;

    private final Integer value;
    private final String desc;

    TraceSpanTypeEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public Integer getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 按类型值匹配枚举，未命中返回null
     * @param value 类型值
     * @return span类型枚举
     */
    public static TraceSpanTypeEnum indexOf(Integer value) {
        for (TraceSpanTypeEnum item : values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return null;
    }
}
