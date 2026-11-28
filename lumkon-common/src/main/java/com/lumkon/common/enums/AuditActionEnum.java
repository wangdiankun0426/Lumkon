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
 * @since 2026-11-23 15:30:00
 * 审计系统动作
 */
@Getter
@AllArgsConstructor
public enum AuditActionEnum {
    LOGIN_SUCCESS(AuditCategoryEnum.AUTH, "auth.login.success", "登录成功"),
    LOGIN_FAILURE(AuditCategoryEnum.AUTH, "auth.login.failed", "登录失败"),
    LOGOUT(AuditCategoryEnum.AUTH, "auth.logout", "退出登录"),
    FORCE_LOGOUT(AuditCategoryEnum.AUTH, "auth.session.force_logout", "强制退出会话"),
    ACCESS_DENIED(AuditCategoryEnum.OPERATE, "security.access.denied", "访问被拒绝"),
    EXPORT_SUBMITTED(AuditCategoryEnum.OPERATE, "audit.export.submitted", "提交审计导出"),
    EXPORT_COMPLETED(AuditCategoryEnum.OPERATE, "audit.export.completed", "完成审计导出"),
    EXPORT_FAILED(AuditCategoryEnum.OPERATE, "audit.export.failed", "审计导出失败"),
    EXPORT_DOWNLOADED(AuditCategoryEnum.OPERATE, "audit.export.downloaded", "下载审计导出");

    /**
     * 所属分类
     */
    private final AuditCategoryEnum category;

    /**
     * 动作编码
     */
    private final String action;

    /**
     * 动作名称
     */
    private final String desc;

    /**
     * 查询系统动作描述
     * @param action 动作编码
     * @return 动作描述
     */
    public static String getDesc(String action) {
        if (action == null) {
            return null;
        }
        for (AuditActionEnum value : values()) {
            if (value.action.equals(action)) {
                return value.desc;
            }
        }
        return null;
    }
}
