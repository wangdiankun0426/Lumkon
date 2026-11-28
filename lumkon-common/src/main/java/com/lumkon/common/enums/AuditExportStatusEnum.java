package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出任务状态
 */
public enum AuditExportStatusEnum {
    /**
     * 待执行
     */
    PENDING,
    /**
     * 执行中
     */
    RUNNING,
    /**
     * 成功
     */
    SUCCESS,
    /**
     * 失败
     */
    FAILED,
    /**
     * 已过期
     */
    EXPIRED
}
