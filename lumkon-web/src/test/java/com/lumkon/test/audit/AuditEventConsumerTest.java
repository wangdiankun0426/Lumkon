package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.manage.audit.mq.AuditEventConsumer;
import com.lumkon.manage.audit.IAuditEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
 * 审计事件消费者落库与异常语义测试
 */
class AuditEventConsumerTest {

    private IAuditEventService auditEventService;
    private AuditEventConsumer consumer;

    @BeforeEach
    void setUp() {
        auditEventService = mock(IAuditEventService.class);
        consumer = new AuditEventConsumer();
        ReflectionTestUtils.setField(consumer, "auditEventService", auditEventService);
    }

    /**
     * 验证合法事件保存成功后正常返回并由监听容器确认消息
     */
    @Test
    void shouldAcceptValidEvent() {
        AuditEvent event = new AuditEvent();
        event.setEventId("event-1");
        event.setTenantId(103L);
        ResultData<Void> result = new ResultData<>();
        result.setCode(ResultData.OK);
        when(auditEventService.createEvent(any(AuditEvent.class))).thenReturn(result);
        String payload = JsonUtil.toString(event);
        assertDoesNotThrow(() -> consumer.handleAuditEvent(payload));
        verify(auditEventService).createEvent(any(AuditEvent.class));
    }

    /**
     * 验证非法JSON立即进入不重试拒绝分支且不会调用保存服务
     */
    @Test
    void shouldRejectMalformedPayload() {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.handleAuditEvent("not-json"));
        verifyNoInteractions(auditEventService);
    }

    /**
     * 验证数据库保存失败时抛出可重试异常交由监听工厂退避处理
     */
    @Test
    void shouldRetryWhenInsertFails() {
        AuditEvent event = new AuditEvent();
        event.setEventId("event-1");
        event.setTenantId(103L);
        ResultData<Void> result = new ResultData<>();
        result.setCode(508);
        when(auditEventService.createEvent(any(AuditEvent.class))).thenReturn(result);
        String payload = JsonUtil.toString(event);
        assertThrows(IllegalStateException.class, () -> consumer.handleAuditEvent(payload));
    }
}
