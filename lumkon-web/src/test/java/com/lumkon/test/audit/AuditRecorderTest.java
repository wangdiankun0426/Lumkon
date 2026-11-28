package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.entity.AuditEventOutbox;
import com.lumkon.common.enums.AuditOutboxStatusEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.dao.audit.AuditEventOutboxDao;
import com.lumkon.manage.audit.impl.AuditRecorderImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件录制测试
 */
class AuditRecorderTest {

    private static final Instant NOW = Instant.parse("2026-11-23T05:00:00Z");
    private AuditEventOutboxDao auditEventOutboxDao;
    private AuditRecorderImpl auditRecorder;

    @BeforeEach
    void setUp() {
        auditEventOutboxDao = mock(AuditEventOutboxDao.class);
        Clock auditClock = Clock.fixed(NOW, ZoneOffset.UTC);
        auditRecorder = new AuditRecorderImpl();
        ReflectionTestUtils.setField(auditRecorder, "auditEventOutboxDao", auditEventOutboxDao);
        ReflectionTestUtils.setField(auditRecorder, "auditClock", auditClock);
    }

    /**
     * 验证有效事件写入发件箱时补齐UUID和发生时间且Instant可经JSON往返
     */
    @Test
    void shouldPrepareAndSerializeEvent() {
        when(auditEventOutboxDao.insertDB(any(AuditEventOutbox.class))).thenReturn(1);
        AuditEvent event = new AuditEvent();
        event.setTenantId(103L);
        event.setCategory("AUTH");
        event.setAction("auth.login.success");
        event.setResult(AuditResultEnum.SUCCESS.name());
        boolean saved = auditRecorder.record(event);
        ArgumentCaptor<AuditEventOutbox> captor = ArgumentCaptor.forClass(AuditEventOutbox.class);
        verify(auditEventOutboxDao).insertDB(captor.capture());
        AuditEventOutbox outbox = captor.getValue();
        String eventId = outbox.getEventId();
        String payload = outbox.getPayload();
        AuditEvent payloadEvent = JsonUtil.toObject(payload, AuditEvent.class);
        Instant eventTime = payloadEvent.getEventTime();
        assertTrue(saved);
        assertNotNull(eventId);
        assertEquals(NOW, eventTime);
        assertEquals(AuditOutboxStatusEnum.NEW.name(), outbox.getStatus());
    }

    /**
     * 验证缺少租户归属的事件直接拒绝且不会访问发件箱DAO
     */
    @Test
    void shouldRejectEventWithoutTenant() {
        AuditEvent event = new AuditEvent();
        event.setCategory("AUTH");
        event.setAction("auth.login.failed");
        event.setResult(AuditResultEnum.FAILURE.name());
        boolean saved = auditRecorder.record(event);
        assertFalse(saved);
        verifyNoInteractions(auditEventOutboxDao);
    }

    /**
     * 验证独立录制遇到数据库异常时返回失败并隔离业务调用方
     */
    @Test
    void shouldIsolateIndependentRecordFailure() {
        RuntimeException exception = new RuntimeException("database error");
        when(auditEventOutboxDao.insertDB(any(AuditEventOutbox.class))).thenThrow(exception);
        AuditEvent event = new AuditEvent();
        event.setTenantId(103L);
        event.setCategory("AUTH");
        event.setAction("auth.login.failed");
        event.setResult(AuditResultEnum.FAILURE.name());
        boolean saved = auditRecorder.record(event);
        assertFalse(saved);
    }

    /**
     * 验证事务内录制遇到数据库异常时异常继续向外传播以保证事务结果明确
     */
    @Test
    void shouldPropagateTransactionalRecordFailure() {
        RuntimeException exception = new RuntimeException("database error");
        when(auditEventOutboxDao.insertDB(any(AuditEventOutbox.class))).thenThrow(exception);
        AuditEvent event = new AuditEvent();
        event.setTenantId(103L);
        event.setCategory("OPERATE");
        event.setAction("ROLE_UPDATE");
        event.setResult(AuditResultEnum.SUCCESS.name());
        assertThrows(RuntimeException.class, () -> auditRecorder.recordWithinTransaction(event));
    }
}
