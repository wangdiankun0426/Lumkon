package com.lumkon.common.bean.audit.dto;

import lombok.Data;

import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计差异快照
 */
@Data
public class AuditDiffSnapshot {

    /**
     * 变更前值
     */
    private Map<String, Object> beforeValue;

    /**
     * 变更后值
     */
    private Map<String, Object> afterValue;

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 资源id
     */
    private String resourceId;

    /**
     * 资源名称
     */
    private String resourceName;

    /**
     * 事务内已记录的事件id
     */
    private String recordedEventId;
}