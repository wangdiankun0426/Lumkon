package com.lumkon.config.rabbitmq;

import com.lumkon.common.constant.MqQueueKey;
import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/6/3 13:22
 * mq消息生产者
 */
@Component
public class MqProducer {
    private final static Logger logger = LoggerFactory.getLogger(MqProducer.class);
    @Autowired
    private RabbitTemplate amqpTemplate;

    /**
     * 发送[系统通知]消息
     * @param msg 消息内容
     */
    public void sendSystemMessageMq(String msg) {
        this.sendMq(MqQueueKey.SYS_MSG_KEY, msg);
    }

    /**
     * 发送审计事件并返回确认上下文
     * @param message 消息内容
     * @param eventId 事件标识
     * @return 确认上下文
     */
    public CorrelationData sendAuditEventMq(String message, String eventId) {
        if (StringUtil.isBlank(message) || StringUtil.isBlank(eventId)) {
            logger.warn("audit event publish skip, invalid param, eventId={}", eventId);
            return null;
        }
        CorrelationData correlationData = new CorrelationData(eventId);
        amqpTemplate.convertAndSend(MqQueueKey.LUMKON_EXCHANGE, MqQueueKey.AUDIT_EVENT_KEY, message, correlationData);
        return correlationData;
    }

    /**
     * 发送mq消息
     * @param routeKey 路由:发送给绑定此路由的队列消费
     * @param message 消息内容
     */
    private void sendMq(String routeKey, String message) {
        amqpTemplate.convertAndSend(MqQueueKey.LUMKON_EXCHANGE, routeKey, message);
    }
}
