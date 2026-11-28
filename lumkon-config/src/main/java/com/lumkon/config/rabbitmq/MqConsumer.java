package com.lumkon.config.rabbitmq;

import com.lumkon.common.audit.IAuditEventService;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.vo.MessageVO;
import com.lumkon.common.constant.MqQueueKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.sys.IMessageService;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.Argument;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/6/3 13:22
 * mq消息消费者
 */
@Component
public class MqConsumer {
    private final static Logger logger = LoggerFactory.getLogger(MqConsumer.class);
    @Autowired
    private IMessageService messageService;
    @Autowired
    private IAuditEventService auditEventService;

    /**
     * 消费系统通知消息，启动时自动声明队列与绑定并挂载死信路由
     * @param msg 消息内容
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MqQueueKey.SYS_MSG, arguments = {
                    @Argument(name = "x-dead-letter-exchange", value = MqQueueKey.LUMKON_DLX),
                    @Argument(name = "x-dead-letter-routing-key", value = MqQueueKey.SYS_MSG_KEY)
            }),
            exchange = @Exchange(value = "lumkon_exchange", type = ExchangeTypes.DIRECT),
            key = MqQueueKey.SYS_MSG_KEY
    ))
    public void handleSystemMessage(String msg) {
        if (StringUtil.isBlank(msg)) {
            throw new AmqpRejectAndDontRequeueException("sys message payload empty");
        }
        MessageVO messageVO;
        try {
            messageVO = JsonUtil.toObject(msg, MessageVO.class);
        } catch (RuntimeException exception) {
            logger.warn("sys message payload invalid");
            throw new AmqpRejectAndDontRequeueException("sys message payload invalid");
        }
        if (messageVO == null) {
            throw new AmqpRejectAndDontRequeueException("sys message required field missing");
        }
        ResultData<Void> result = messageService.createMessage(messageVO);
        if (result == null) {
            throw new IllegalStateException("sys message service empty result");
        }
        int code = result.getCode();
        if (code == ResultData.OK) {
            return;
        }
        if (code == ErrorCodeEnum.INVALID_PARAM.getValue()) {
            logger.warn("sys message rejected, code={}", code);
            throw new AmqpRejectAndDontRequeueException("sys message rejected");
        }
        logger.error("sys message insert failed, code={}", code);
        throw new IllegalStateException("sys message insert failed");
    }

    /**
     * 消费审计事件，启动时自动声明队列与绑定并挂载死信路由
     * @param msg 事件内容
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MqQueueKey.AUDIT_EVENT, arguments = {
                    @Argument(name = "x-dead-letter-exchange", value = MqQueueKey.LUMKON_DLX),
                    @Argument(name = "x-dead-letter-routing-key", value = MqQueueKey.AUDIT_EVENT_KEY)
            }),
            exchange = @Exchange(value = "lumkon_exchange", type = ExchangeTypes.DIRECT),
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

    /**
     * 消费死信消息并记录来源队列与原始内容，启动时自动声明死信交换机与死信队列
     * @param message 死信消息
     */
    @RabbitListener(bindings = {
            @QueueBinding(
                    value = @Queue(value = MqQueueKey.LUMKON_DEAD),
                    exchange = @Exchange(value = MqQueueKey.LUMKON_DLX, type = ExchangeTypes.DIRECT),
                    key = MqQueueKey.SYS_MSG_KEY
            ),
            @QueueBinding(
                    value = @Queue(value = MqQueueKey.LUMKON_DEAD),
                    exchange = @Exchange(value = MqQueueKey.LUMKON_DLX, type = ExchangeTypes.DIRECT),
                    key = MqQueueKey.AUDIT_EVENT_KEY
            )
    })
    public void handleDeadMessage(Message message) {
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        MessageProperties properties = message.getMessageProperties();
        Object deathHeader = properties.getHeader("x-death");
        if (!(deathHeader instanceof List<?> deathList) || deathList.isEmpty()) {
            logger.error("dead letter received without death info, msg={}", body);
            return;
        }
        Object firstDeath = deathList.get(0);
        if (!(firstDeath instanceof Map<?, ?> death)) {
            logger.error("dead letter received without death info, msg={}", body);
            return;
        }
        Object sourceQueue = death.get("queue");
        Object reason = death.get("reason");
        logger.error("dead letter received, queue={}, reason={}, msg={}", sourceQueue, reason, body);
    }
}