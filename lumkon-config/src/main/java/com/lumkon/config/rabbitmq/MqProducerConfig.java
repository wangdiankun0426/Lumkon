package com.lumkon.config.rabbitmq;

import com.lumkon.common.constant.MqQueueKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/11/28 19:16
 * rabbitmq生产者配置，声明交换机与发送确认回调
 */
@Configuration
public class MqProducerConfig {
    private static final Logger logger = LoggerFactory.getLogger(MqProducerConfig.class);

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setBeforePublishPostProcessors(new MqMessagePost());
        // 设置 ConfirmCallback：消息是否成功到达 Exchange
        rabbitTemplate.setConfirmCallback((data, ack, cause) -> {
            if (ack) {
                logger.info("mq message arrived at exchange, exchange={}", data);
            } else {
                logger.error("mq message send failed, cause={}, data={}", cause, data);
                // 可在此处记录日志、重试、存 DB 补偿等
            }
        });
        rabbitTemplate.setMandatory(true);
        // 设置 ReturnCallback：消息是否成功路由到 Queue（当 mandatory=true 时）
        rabbitTemplate.setReturnsCallback(returned -> {
            // 通常是因为 routingKey 错误或没有绑定队列
            logger.error("mq message not routed to queue, returned, exchange={}, routingKey={}, replyCode={}, replyText={}", returned.getExchange(), returned.getRoutingKey(), returned.getReplyCode(), returned.getReplyText());
        });
        return rabbitTemplate;
    }

    /**
     * 创建平台直连交换机
     * @return 直连交换机
     */
    @Bean
    public DirectExchange LumkonExchange() {
        return new DirectExchange(MqQueueKey.LUMKON_EXCHANGE, true, false);
    }
}