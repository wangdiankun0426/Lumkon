package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.entity.AuditEventOutbox;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.config.rabbitmq.MqProducer;
import com.lumkon.dao.audit.AuditEventOutboxDao;
import com.lumkon.manage.audit.impl.AuditOutboxServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
 * 审计发件箱服务测试
 */
class AuditOutboxServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-23T05:00:00Z");
    private AuditEventOutboxDao outboxDao;
    private MqProducer mqProducer;
    private AuditOutboxServiceImpl outboxService;

    @BeforeEach
    void setUp() {
        outboxDao = mock(AuditEventOutboxDao.class);
        mqProducer = mock(MqProducer.class);
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        outboxService = new AuditOutboxServiceImpl();
        ReflectionTestUtils.setField(outboxService, "auditEventOutboxDao", outboxDao);
        ReflectionTestUtils.setField(outboxService, "mqProducer", mqProducer);
        ReflectionTestUtils.setField(outboxService, "auditClock", clock);
    }

    /**
     * 验证抢占成功且Broker确认成功后标记已发布并累计一条成功记录
     */
    @Test
    void shouldMarkPublishedAfterConfirm() {
        AuditEventOutbox outbox = this.createOutbox();
        CorrelationData correlationData = new CorrelationData("event-1");
        CompletableFuture<CorrelationData.Confirm> future = correlationData.getFuture();
        future.complete(new CorrelationData.Confirm(true, null));
        when(outboxDao.queryClaimableList(NOW, 100)).thenReturn(List.of(outbox));
        when(outboxDao.claim(eq(1L), anyString(), eq(NOW.plusSeconds(60)), eq(NOW))).thenReturn(1);
        when(outboxDao.queryById(1L)).thenReturn(outbox);
        when(mqProducer.sendAuditEventMq("payload", "event-1")).thenReturn(correlationData);
        when(outboxDao.markPublished(eq(1L), anyString(), eq(NOW))).thenReturn(1);
        ResultData<Integer> result = outboxService.relayPendingEvents();
        assertEquals(1, result.getData());
        verify(outboxDao).markPublished(eq(1L), anyString(), eq(NOW));
    }

    /**
     * 验证Broker否定确认且已达最大重试次数时直接进入死亡状态
     */
    @Test
    void shouldMarkDeadAfterRetryLimit() {
        AuditEventOutbox outbox = this.createOutbox();
        outbox.setRetryCount(4);
        CorrelationData correlationData = new CorrelationData("event-1");
        CompletableFuture<CorrelationData.Confirm> future = correlationData.getFuture();
        future.complete(new CorrelationData.Confirm(false, "nack"));
        when(outboxDao.queryClaimableList(NOW, 100)).thenReturn(List.of(outbox));
        when(outboxDao.claim(eq(1L), anyString(), eq(NOW.plusSeconds(60)), eq(NOW))).thenReturn(1);
        when(outboxDao.queryById(1L)).thenReturn(outbox);
        when(mqProducer.sendAuditEventMq("payload", "event-1")).thenReturn(correlationData);
        ResultData<Integer> result = outboxService.relayPendingEvents();
        assertEquals(0, result.getData());
        verify(outboxDao).markDead(eq(1L), anyString(), eq(5), anyString());
        verify(outboxDao, never()).markRetry(anyLong(), anyString(), eq(5), eq(NOW), anyString());
    }

    /**
     * 验证其他节点已抢占记录时当前节点不再发布该消息
     */
    @Test
    void shouldSkipMessageWhenClaimConflict() {
        AuditEventOutbox outbox = this.createOutbox();
        when(outboxDao.queryClaimableList(NOW, 100)).thenReturn(List.of(outbox));
        when(outboxDao.claim(eq(1L), anyString(), eq(NOW.plusSeconds(60)), eq(NOW))).thenReturn(0);
        ResultData<Integer> result = outboxService.relayPendingEvents();
        assertEquals(0, result.getData());
        verifyNoInteractions(mqProducer);
    }

    /**
     * 验证Exchange确认成功但消息被退回时仍按发布失败处理而不会误标已发布
     */
    @Test
    void shouldTreatReturnedMessageAsFailure() {
        AuditEventOutbox outbox = this.createOutbox();
        outbox.setRetryCount(4);
        CorrelationData correlationData = new CorrelationData("event-1");
        CompletableFuture<CorrelationData.Confirm> future = correlationData.getFuture();
        future.complete(new CorrelationData.Confirm(true, null));
        ReturnedMessage returnedMessage = mock(ReturnedMessage.class);
        correlationData.setReturned(returnedMessage);
        when(outboxDao.queryClaimableList(NOW, 100)).thenReturn(List.of(outbox));
        when(outboxDao.claim(eq(1L), anyString(), eq(NOW.plusSeconds(60)), eq(NOW))).thenReturn(1);
        when(outboxDao.queryById(1L)).thenReturn(outbox);
        when(mqProducer.sendAuditEventMq("payload", "event-1")).thenReturn(correlationData);
        ResultData<Integer> result = outboxService.relayPendingEvents();
        assertEquals(0, result.getData());
        verify(outboxDao).markDead(eq(1L), anyString(), eq(5), anyString());
        verify(outboxDao, never()).markPublished(anyLong(), anyString(), eq(NOW));
    }

    /**
     * 构造零重试次数的待发布发件箱记录
     * @return 发件箱记录
     */
    private AuditEventOutbox createOutbox() {
        AuditEventOutbox outbox = new AuditEventOutbox();
        outbox.setId(1L);
        outbox.setEventId("event-1");
        outbox.setTenantId(103L);
        outbox.setPayload("payload");
        outbox.setRetryCount(0);
        return outbox;
    }
}
