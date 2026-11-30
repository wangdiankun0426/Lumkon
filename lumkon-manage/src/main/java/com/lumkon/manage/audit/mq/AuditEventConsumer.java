package com.lumkon.manage.audit.mq;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.constant.MqQueueKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.manage.audit.IAuditEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Argument;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 22:00:00
 * 审计事件消费者，落库审计事件表
 */
@Component
public class AuditEventConsumer {
    private final static Logger logger = LoggerFactory.getLogger(AuditEventConsumer.class);
    @Autowired
    private IAuditEventService auditEventService;

    /**
     * 消费审计事件，启动时自动声明队列与绑定并挂载死信路由
     * @param msg 事件内容
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MqQueueKey.AUDIT_EVENT, arguments = {
                    @Argument(name = "x-dead-letter-exchange", value = MqQueueKey.LUMKON_DLX),
                    @Argument(name = "x-dead-letter-routing-key", value = MqQueueKey.AUDIT_EVENT_KEY)
            }),
            exchange = @Exchange(value = MqQueueKey.LUMKON_EXCHANGE, type = ExchangeTypes.DIRECT),
            key = MqQueueKey.AUDIT_EVENT_KEY
    ))
    public void handleAuditEvent(String msg) {
        if (StringUtil.isBlank(msg)) {
            throw new AmqpRejectAndDontRequeueException("audit event payload empty");
        }
        AuditEvent event;
        try {
            event = JsonUtil.toObject(msg, AuditEvent.class);
        } catch (RuntimeException exception) {
            logger.warn("audit event payload invalid");
            throw new AmqpRejectAndDontRequeueException("audit event payload invalid");
        }
        if (event == null || event.getTenantId() == null) {
            throw new AmqpRejectAndDontRequeueException("audit event required field missing");
        }
        String eventId = event.getEventId();
        if (StringUtil.isBlank(eventId)) {
            throw new AmqpRejectAndDontRequeueException("audit event required field missing");
        }
        ResultData<Void> result = auditEventService.createEvent(event);
        if (result == null) {
            throw new IllegalStateException("audit event service empty result");
        }
        int code = result.getCode();
        if (code == ResultData.OK) {
            return;
        }
        if (code == ErrorCodeEnum.INVALID_PARAM.getValue()) {
            logger.warn("audit event rejected, eventId={}, code={}", eventId, code);
            throw new AmqpRejectAndDontRequeueException("audit event rejected");
        }
        logger.error("audit event insert failed, eventId={}, code={}", eventId, code);
        throw new IllegalStateException("audit event insert failed");
    }
}
