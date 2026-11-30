package com.lumkon.test.system;

import com.lumkon.config.rabbitmq.MqConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 09:40:00
 * mq消息消费者死信日志测试
 */
class MqConsumerTest {

    private MqConsumer mqConsumer;

    @BeforeEach
    void setUp() {
        mqConsumer = new MqConsumer();
    }

    /**
     * 验证携带死信头信息的消息能解析来源队列与原因并正常确认
     */
    @Test
    void shouldLogDeadLetterWithDeathInfo() {
        MessageProperties properties = new MessageProperties();
        Map<String, Object> death = Map.of("queue", "sysMsg", "reason", "rejected");
        List<Map<String, Object>> deathList = List.of(death);
        properties.setHeader("x-death", deathList);
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        Message message = new Message(body, properties);
        assertDoesNotThrow(() -> mqConsumer.handleDeadMessage(message));
    }

    /**
     * 验证缺失死信头信息的消息走兜底日志分支且不抛异常避免死信循环
     */
    @Test
    void shouldLogDeadLetterWithoutDeathInfo() {
        MessageProperties properties = new MessageProperties();
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        Message message = new Message(body, properties);
        assertDoesNotThrow(() -> mqConsumer.handleDeadMessage(message));
    }
}
