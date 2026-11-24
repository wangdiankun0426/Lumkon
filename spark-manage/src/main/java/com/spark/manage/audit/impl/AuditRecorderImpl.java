package com.spark.manage.audit.impl;

import com.spark.common.audit.IAuditRecorder;
import com.spark.common.bean.audit.entity.AuditEvent;
import com.spark.common.bean.audit.entity.AuditEventOutbox;
import com.spark.common.enums.AuditOutboxStatusEnum;
import com.spark.common.enums.AuditResultEnum;
import com.spark.common.utils.JsonUtil;
import com.spark.common.utils.StringUtil;
import com.spark.dao.audit.AuditEventOutboxDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件录制实现
 */
@Component
public class AuditRecorderImpl implements IAuditRecorder {

    private static final Logger logger = LoggerFactory.getLogger(AuditRecorderImpl.class);
    /**
     * 差异JSON最大长度
     */
    private static final int JSON_MAX_LENGTH = 32768;
    @Autowired
    private AuditEventOutboxDao auditEventOutboxDao;
    @Autowired
    private Clock auditClock;

    /**
     * 独立事务保存审计事件
     * @param event 审计事件
     * @return 是否保存成功
     */
    @Override
    @Transactional(transactionManager = "primaryTransactionManager", propagation = Propagation.REQUIRES_NEW)
    public boolean record(AuditEvent event) {
        if (event == null) {
            return false;
        }
        try {
            return this.saveOutbox(event);
        } catch (Exception exception) {
            String eventId = event.getEventId();
            String errorMessage = exception.getMessage();
            logger.error("audit event outbox save failed, eventId={}, errMsg={}", eventId, errorMessage, exception);
            return false;
        }
    }

    /**
     * 在当前事务保存审计事件
     * @param event 审计事件
     * @return 是否保存成功
     */
    @Override
    @Transactional(transactionManager = "primaryTransactionManager", propagation = Propagation.REQUIRED)
    public boolean recordWithinTransaction(AuditEvent event) {
        if (event == null) {
            return false;
        }
        return this.saveOutbox(event);
    }

    /**
     * 校验补全事件后写入发件箱
     * @param event 审计事件
     * @return 是否写入成功
     */
    private boolean saveOutbox(AuditEvent event) {
        if (event == null) {
            return false;
        }
        Instant now = Instant.now(auditClock);
        boolean prepared = this.prepareEvent(event, now);
        if (!prepared) {
            return false;
        }
        String payload = JsonUtil.toString(event);
        AuditEventOutbox outbox = new AuditEventOutbox();
        String eventId = event.getEventId();
        Long tenantId = event.getTenantId();
        outbox.setEventId(eventId);
        outbox.setTenantId(tenantId);
        outbox.setPayload(payload);
        String status = AuditOutboxStatusEnum.NEW.name();
        outbox.setStatus(status);
        outbox.setRetryCount(0);
        outbox.setNextRetryTime(now);
        int count = auditEventOutboxDao.insertDB(outbox);
        return count > 0;
    }

    /**
     * 校验必填项并补齐事件id与发生时间
     * @param event 审计事件
     * @param now 当前时间
     * @return 是否通过校验
     */
    private boolean prepareEvent(AuditEvent event, Instant now) {
        if (event == null || now == null) {
            return false;
        }
        if (event.getTenantId() == null) {
            return false;
        }
        String category = event.getCategory();
        String action = event.getAction();
        if (StringUtil.isBlank(category) || StringUtil.isBlank(action)) {
            return false;
        }
        String result = event.getResult();
        if (!this.validResult(result)) {
            return false;
        }
        String eventId = event.getEventId();
        if (StringUtil.isBlank(eventId)) {
            eventId = UUID.randomUUID().toString();
            event.setEventId(eventId);
        }
        if (event.getEventTime() == null) {
            event.setEventTime(now);
        }
        this.sanitize(event);
        return true;
    }

    /**
     * 校验结果编码是否为合法枚举值
     * @param result 结果编码
     * @return 是否合法
     */
    private boolean validResult(String result) {
        for (AuditResultEnum value : AuditResultEnum.values()) {
            String resultName = value.name();
            if (resultName.equals(result)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 截断超长文本字段并清洗差异JSON
     * @param event 审计事件
     */
    private void sanitize(AuditEvent event) {
        String actorName = event.getActorName();
        actorName = this.truncate(actorName, 64);
        event.setActorName(actorName);
        String attemptAccount = event.getAttemptAccount();
        attemptAccount = this.truncate(attemptAccount, 128);
        event.setAttemptAccount(attemptAccount);
        String resourceName = event.getResourceName();
        resourceName = this.truncate(resourceName, 255);
        event.setResourceName(resourceName);
        String failReason = event.getFailReason();
        failReason = this.truncate(failReason, 255);
        event.setFailReason(failReason);
        String beforeValue = event.getBeforeValue();
        beforeValue = this.sanitizeJson(beforeValue);
        event.setBeforeValue(beforeValue);
        String afterValue = event.getAfterValue();
        afterValue = this.sanitizeJson(afterValue);
        event.setAfterValue(afterValue);
    }

    /**
     * 清洗差异JSON，非法置空超长替换为截断标记
     * @param value JSON字符串
     * @return 清洗后JSON
     */
    private String sanitizeJson(String value) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        if (!JsonUtil.isValidJson(value)) {
            return null;
        }
        if (value.length() > JSON_MAX_LENGTH) {
            return "{\"truncated\":true}";
        }
        return value;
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
