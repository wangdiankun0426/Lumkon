package com.lumkon.config.rabbitmq;

import com.lumkon.common.utils.TraceLogUtil;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025/10/23 13:14
 * mq消息发送前处理器，将链路追踪信息写入消息头
 */
public class MqMessagePost implements MessagePostProcessor {
    /**
     * 发送前将链路追踪信息写入消息头
     * @param message mq消息
     * @return 处理后的消息
     */
    @Override
    public Message postProcessMessage(Message message) throws AmqpException {
        MessageProperties messageProperties = message.getMessageProperties();
        messageProperties.setHeader(TraceLogUtil.TRACK_ID_KEY, TraceLogUtil.getTrackId());
        messageProperties.setHeader(TraceLogUtil.USER_ID_KEY, TraceLogUtil.getUserId());
        messageProperties.setHeader(TraceLogUtil.TENANT_ID_KEY, TraceLogUtil.getTenantId());
        messageProperties.setHeader(TraceLogUtil.LOGIN_PLATFORM_KEY, TraceLogUtil.getLoginPlatform());
        return message;
    }
}
