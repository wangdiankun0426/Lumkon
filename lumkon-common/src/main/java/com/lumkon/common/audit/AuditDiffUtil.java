package com.lumkon.common.audit;

import com.lumkon.common.bean.audit.dto.AuditDiffSnapshot;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计差异应用工具
 */
public final class AuditDiffUtil {

    private AuditDiffUtil() {
    }

    /**
     * 将白名单差异写入事件
     * @param event 审计事件
     * @param snapshot 差异快照
     */
    public static void apply(AuditEvent event, AuditDiffSnapshot snapshot) {
        if (event == null || snapshot == null) {
            return;
        }
        String resourceType = snapshot.getResourceType();
        if (StringUtil.isNotBlank(resourceType)) {
            event.setResourceType(resourceType);
        }
        String resourceId = snapshot.getResourceId();
        if (StringUtil.isNotBlank(resourceId)) {
            event.setResourceId(resourceId);
        }
        String resourceName = snapshot.getResourceName();
        if (StringUtil.isNotBlank(resourceName)) {
            event.setResourceName(resourceName);
        }
        Map<String, Object> before = snapshot.getBeforeValue();
        Map<String, Object> after = snapshot.getAfterValue();
        Map<String, Object> changedBefore = new LinkedHashMap<>();
        Map<String, Object> changedAfter = new LinkedHashMap<>();
        Set<String> fields = new LinkedHashSet<>();
        if (before != null) {
            fields.addAll(before.keySet());
        }
        if (after != null) {
            fields.addAll(after.keySet());
        }
        for (String field : fields) {
            Object beforeValue = before == null ? null : before.get(field);
            Object afterValue = after == null ? null : after.get(field);
            if (Objects.equals(beforeValue, afterValue)) {
                continue;
            }
            if (before != null) {
                changedBefore.put(field, beforeValue);
            }
            if (after != null) {
                changedAfter.put(field, afterValue);
            }
        }
        if (!changedBefore.isEmpty()) {
            String beforeJson = JsonUtil.toString(changedBefore);
            event.setBeforeValue(beforeJson);
        }
        if (!changedAfter.isEmpty()) {
            String afterJson = JsonUtil.toString(changedAfter);
            event.setAfterValue(afterJson);
        }
    }
}
