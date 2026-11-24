package com.spark.manage.audit;

import com.spark.common.audit.AuditDiffContext;
import com.spark.common.audit.AuditDiffUtil;
import com.spark.common.audit.AuditEventFactory;
import com.spark.common.audit.IAuditRecorder;
import com.spark.common.bean.audit.dto.AuditDiffSnapshot;
import com.spark.common.bean.audit.entity.AuditEvent;
import com.spark.common.enums.AuditCategoryEnum;
import com.spark.common.enums.AuditResultEnum;
import com.spark.common.enums.OperateTypeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 事务操作审计录制器
 */
@Component
public class AuditOperationRecorder {

    @Autowired
    private IAuditRecorder auditRecorder;

    /**
     * 在当前业务事务录制成功事件
     * @param operateType 操作类型
     * @param resourceId 资源标识
     * @return 是否录制成功
     */
    public boolean recordSuccess(OperateTypeEnum operateType, Long resourceId) {
        if (operateType == null || resourceId == null) {
            return false;
        }
        String action = operateType.name();
        AuditEvent event = AuditEventFactory.create(AuditCategoryEnum.OPERATE, action, AuditResultEnum.SUCCESS);
        if (event == null) {
            return false;
        }
        int separator = action.indexOf('_');
        String resourceType = separator > 0 ? action.substring(0, separator) : action;
        event.setResourceType(resourceType);
        String resourceIdText = String.valueOf(resourceId);
        event.setResourceId(resourceIdText);
        AuditDiffSnapshot snapshot = AuditDiffContext.snapshot();
        AuditDiffUtil.apply(event, snapshot);
        boolean recorded = auditRecorder.recordWithinTransaction(event);
        if (recorded) {
            String eventId = event.getEventId();
            AuditDiffContext.markRecorded(eventId);
        }
        return recorded;
    }
}
