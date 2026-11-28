package com.lumkon.manage.audit.impl;

import com.lumkon.common.bean.audit.entity.AuditEventOutbox;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.config.rabbitmq.MqProducer;
import com.lumkon.dao.audit.AuditEventOutboxDao;
import com.lumkon.manage.audit.IAuditOutboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计发件箱服务实现
 */
@Service
public class AuditOutboxServiceImpl implements IAuditOutboxService {

    private static final Logger logger = LoggerFactory.getLogger(AuditOutboxServiceImpl.class);
    /**
     * 已发布记录留存天数
     */
    private static final int PUBLISHED_RETENTION_DAYS = 1;

    /**
     * 过期清理单批条数
     */
    private static final int CLEAN_BATCH_SIZE = 1000;

    /**
     * 单轮投递批量条数
     */
    private static final int OUTBOX_BATCH_SIZE = 100;

    /**
     * 抢占有效期秒数
     */
    private static final int OUTBOX_CLAIM_SECONDS = 60;

    /**
     * 最大重试次数
     */
    private static final int OUTBOX_MAX_RETRIES = 5;
    @Autowired
    private AuditEventOutboxDao auditEventOutboxDao;
    @Autowired
    private MqProducer mqProducer;
    @Autowired
    private Clock auditClock;
    /**
     * 当前节点抢占标识
     */
    private final String nodeId = UUID.randomUUID().toString();

    /**
     * 发布待投递事件
     * @return 发布成功数量
     */
    @Override
    public ResultData<Integer> relayPendingEvents() {
        ResultData<Integer> result = new ResultData<>();
        int publishedCount = 0;
        result.setData(publishedCount);
        result.setCode(ResultData.OK);
        Instant now = Instant.now(auditClock);
        int batchSize = OUTBOX_BATCH_SIZE;
        List<AuditEventOutbox> outboxList = auditEventOutboxDao.queryClaimableList(now, batchSize);
        if (outboxList == null || outboxList.isEmpty()) {
            return result;
        }
        for (AuditEventOutbox candidate : outboxList) {
            boolean published = this.claimAndPublish(candidate);
            if (published) {
                publishedCount++;
            }
        }
        result.setData(publishedCount);
        return result;
    }

    /**
     * 清理已发布事件
     * @return 清理数量
     */
    @Override
    public ResultData<Integer> cleanPublishedEvents() {
        ResultData<Integer> result = new ResultData<>();
        Instant now = Instant.now(auditClock);
        Instant publishedBefore = now.minus(PUBLISHED_RETENTION_DAYS, ChronoUnit.DAYS);
        int count = auditEventOutboxDao.deletePublishedBefore(publishedBefore, CLEAN_BATCH_SIZE);
        result.setData(count);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 抢占待投递记录后发布，抢占冲突时跳过
     * @param candidate 候选发件箱记录
     * @return 是否发布成功
     */
    private boolean claimAndPublish(AuditEventOutbox candidate) {
        if (candidate == null || candidate.getId() == null) {
            return false;
        }
        Instant now = Instant.now(auditClock);
        int claimSeconds = OUTBOX_CLAIM_SECONDS;
        Instant claimUntil = now.plusSeconds(claimSeconds);
        Long id = candidate.getId();
        int claimed = auditEventOutboxDao.claim(id, nodeId, claimUntil, now);
        if (claimed < 1) {
            return false;
        }
        AuditEventOutbox outbox = auditEventOutboxDao.queryById(id);
        if (outbox == null) {
            return false;
        }
        return this.publish(outbox);
    }

    /**
     * 发送MQ并等待Confirm，否定确认或消息退回按失败处理
     * @param outbox 发件箱记录
     * @return 是否发布成功
     */
    private boolean publish(AuditEventOutbox outbox) {
        String eventId = outbox.getEventId();
        try {
            String payload = outbox.getPayload();
            CorrelationData correlationData = mqProducer.sendAuditEventMq(payload, eventId);
            if (correlationData == null) {
                this.markFailure(outbox, "publisher param invalid");
                return false;
            }
            CompletableFuture<CorrelationData.Confirm> future = correlationData.getFuture();
            CorrelationData.Confirm confirm = future.get(10, TimeUnit.SECONDS);
            if (confirm == null || !confirm.isAck()) {
                this.markFailure(outbox, "publisher confirm nack");
                return false;
            }
            ReturnedMessage returnedMessage = correlationData.getReturned();
            if (returnedMessage != null) {
                this.markFailure(outbox, "publisher message returned");
                return false;
            }
            Instant publishedTime = Instant.now(auditClock);
            Long id = outbox.getId();
            int count = auditEventOutboxDao.markPublished(id, nodeId, publishedTime);
            return count > 0;
        } catch (Exception exception) {
            String errorMessage = exception.getMessage();
            logger.error("audit event publish failed, eventId={}, errMsg={}", eventId, errorMessage, exception);
            this.markFailure(outbox, errorMessage);
            return false;
        }
    }

    /**
     * 记录失败并按重试次数退避，达到上限置为死信
     * @param outbox 发件箱记录
     * @param errorMessage 失败原因
     */
    private void markFailure(AuditEventOutbox outbox, String errorMessage) {
        Integer currentRetryCount = outbox.getRetryCount();
        int retryCount = currentRetryCount == null ? 1 : currentRetryCount + 1;
        String safeError = this.truncate(errorMessage, 512);
        Long id = outbox.getId();
        int maxRetries = OUTBOX_MAX_RETRIES;
        if (retryCount >= maxRetries) {
            auditEventOutboxDao.markDead(id, nodeId, retryCount, safeError);
            return;
        }
        long delaySeconds = Math.min(300L, retryCount * 10L);
        Instant nextRetryTime = Instant.now(auditClock).plusSeconds(delaySeconds);
        auditEventOutboxDao.markRetry(id, nodeId, retryCount, nextRetryTime, safeError);
    }

    /**
     * 截断超长文本
     * @param value 原文本
     * @param maxLength 最大长度
     * @return 截断后文本
     */
    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
