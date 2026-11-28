package com.lumkon.test.audit;

import com.lumkon.common.audit.AuditDiffContext;
import com.lumkon.common.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.dto.AuditDiffSnapshot;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.manage.audit.AuditOperationRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 高风险事务审计录制测试
 */
class AuditOperationRecorderTest {

    private IAuditRecorder auditRecorder;
    private AuditOperationRecorder operationRecorder;

    @BeforeEach
    void setUp() {
        auditRecorder = mock(IAuditRecorder.class);
        operationRecorder = new AuditOperationRecorder();
        ReflectionTestUtils.setField(operationRecorder, "auditRecorder", auditRecorder);
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(201L);
        SessionHolder.initLocalSession(session);
        when(auditRecorder.recordWithinTransaction(any(AuditEvent.class))).thenAnswer(invocation -> {
            AuditEvent event = invocation.getArgument(0);
            event.setEventId("event-1");
            return true;
        });
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
        while (AuditDiffContext.snapshot() != null) {
            AuditDiffContext.pop();
        }
    }

    /**
     * 验证事务内成功事件只包含实际变化字段并记录资源与已录制标识
     */
    @Test
    void shouldRecordChangedFieldsWithinTransaction() {
        AuditDiffContext.push();
        AuditDiffContext.captureBefore(Map.of("name", "旧角色", "status", 1));
        AuditDiffContext.captureAfter(Map.of("name", "新角色", "status", 1));
        AuditDiffContext.captureResource("ROLE", "99", "新角色");
        boolean recorded = operationRecorder.recordSuccess(OperateTypeEnum.ROLE_UPDATE, 99L);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).recordWithinTransaction(captor.capture());
        AuditEvent event = captor.getValue();
        AuditDiffSnapshot snapshot = AuditDiffContext.pop();
        Map<String, Object> before = JsonUtil.toMap(event.getBeforeValue());
        Map<String, Object> after = JsonUtil.toMap(event.getAfterValue());
        assertTrue(recorded);
        assertEquals("旧角色", before.get("name"));
        assertEquals("新角色", after.get("name"));
        assertEquals(false, before.containsKey("status"));
        assertEquals("99", event.getResourceId());
        assertEquals("event-1", snapshot.getRecordedEventId());
    }

    /**
     * 验证嵌套操作各自压栈时内层快照弹出后不会覆盖外层角色差异
     */
    @Test
    void shouldIsolateNestedDiffSnapshots() {
        AuditDiffContext.push();
        AuditDiffContext.captureResource("ROLE", "99", "外层角色");
        AuditDiffContext.push();
        AuditDiffContext.captureResource("TENANT_USER", "201", "内层成员");
        AuditDiffSnapshot inner = AuditDiffContext.pop();
        AuditDiffSnapshot outer = AuditDiffContext.pop();
        assertEquals("TENANT_USER", inner.getResourceType());
        assertEquals("ROLE", outer.getResourceType());
    }
}
