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
    SUCCESS("成功"),
    FAILURE("失败"),
    DENIED("已拒绝");

    /**
     * 结果名称
     */
    private final String desc;
}
