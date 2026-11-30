package com.lumkon.config.rabbitmq;

import com.lumkon.common.constant.MqQueueKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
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
 * mq死信日志消费者，业务消息消费由各业务模块自行监听
 */
@Component
public class MqConsumer {
    private final static Logger logger = LoggerFactory.getLogger(MqConsumer.class);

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
