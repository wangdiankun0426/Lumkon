package com.lumkon.manage.audit;

import com.lumkon.config.audit.AuditDiffContext;
import com.lumkon.config.audit.AuditDiffUtil;
import com.lumkon.config.audit.AuditEventFactory;
import com.lumkon.config.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.dto.AuditDiffSnapshot;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.OperateTypeEnum;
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
