package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 图谱社区报告状态枚举
 */
public enum KgCommunityStatusEnum {
    NOT_GENERATED(1, "未生成"),
    RUNNING(2, "生成中"),
    GENERATED(3, "已生成"),
    FAILED(-1, "失败"),
    ;

    private Integer value;

    private String desc;

    KgCommunityStatusEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    /**
     * 根据状态值查找枚举
     * @param value 状态值
     * @return 枚举
     */
    public static KgCommunityStatusEnum indexOf(Integer value) {
        for (KgCommunityStatusEnum item : KgCommunityStatusEnum.values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return NOT_GENERATED;
    }

    public Integer getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }
}