package com.lumkon.common.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件工厂
 */
public final class AuditEventFactory {

    private AuditEventFactory() {
    }

    /**
     * 创建请求线程审计事件
     * @param category 事件分类
     * @param action 事件动作
     * @param result 事件结果
     * @return 审计事件
     */
    public static AuditEvent create(AuditCategoryEnum category, String action, AuditResultEnum result) {
        if (category == null || StringUtil.isBlank(action) || result == null) {
            return null;
        }
        AuditEvent event = new AuditEvent();
        String categoryName = category.name();
        String resultName = result.name();
        event.setCategory(categoryName);
        event.setAction(action);
        event.setResult(resultName);
        Long tenantId = SessionHolder.getCurrentTenantId();
        event.setTenantId(tenantId);
        Long actorId = SessionHolder.getCurrentUserId();
        event.setActorId(actorId);
        String traceId = TraceLogUtil.getTrackId();
        event.setTraceId(traceId);
        String sourceIp = TraceLogUtil.getSourceIp();
        event.setSourceIp(sourceIp);
        return event;
    }
}
