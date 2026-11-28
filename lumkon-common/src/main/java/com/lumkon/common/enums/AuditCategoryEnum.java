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
 * 审计事件分类
 */
@Getter
@AllArgsConstructor
public enum AuditCategoryEnum {
    AUTH("认证审计"),
    OPERATE("操作审计");

    /**
     * 分类名称
     */
    private final String desc;
}
