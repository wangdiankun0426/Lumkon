package com.lumkon.common.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件录制端口
 */
public interface IAuditRecorder {

    /**
     * 独立事务保存审计事件
     * @param event 审计事件
     * @return 是否保存成功
     */
    boolean record(AuditEvent event);

    /**
     * 在当前事务保存审计事件
     * @param event 审计事件
     * @return 是否保存成功
     */
    boolean recordWithinTransaction(AuditEvent event);
}
