package com.lumkon.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件结果
 */
@Getter
@AllArgsConstructor
public enum AuditResultEnum {
    SUCCESS(1, "成功"),
    FAILURE(2, "失败"),
    DENIED(3, "已拒绝");

    /**
     * 结果编码
     */
    private final Integer value;

    /**
     * 结果名称
     */
    private final String desc;

    /**
     * 按编码查询结果枚举
     * @param value 结果编码
     * @return 结果枚举，未匹配返回null
     */
    public static AuditResultEnum indexOf(Integer value) {
        for (AuditResultEnum item : values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return null;
    }
}