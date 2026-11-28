package com.lumkon.config.aspectj.aspect;

import com.lumkon.common.utils.TraceLogUtil;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025/10/23 13:21
 */
@Aspect
@Component
@Order(Integer.MIN_VALUE + 101)
public class RabbitListenerCustomAspect {

    private static final Logger logger = LoggerFactory.getLogger(RabbitListenerCustomAspect.class);

    /**
     * 环绕恢复并清理消费链路上下文
     * @param point 连接点
     * @param rabbitListener 监听注解
     * @return 消费结果
     * @throws Throwable 消费异常
     */
    @Around("@annotation(rabbitListener)")
    public Object doAround(ProceedingJoinPoint point, RabbitListener rabbitListener) throws Throwable {
        TraceLogUtil.clear();
        TraceLogUtil.generateTrackId(null);
        try {
            Object[] args = point.getArgs();
            for (Object arg : args) {
                if (!(arg instanceof Message message)) {
                    continue;
                }
                this.restore(message);
            }
            return point.proceed();
        } finally {
            TraceLogUtil.clear();
        }
    }

    /**
     * 从消息头恢复链路追踪与租户用户上下文
     * @param message MQ消息
     */
    private void restore(Message message) {
        MessageProperties messageProperties = message.getMessageProperties();
        Map<String, Object> headers = messageProperties.getHeaders();
        String trackId = this.headerString(headers.get(TraceLogUtil.TRACK_ID_KEY));
        String userId = this.headerString(headers.get(TraceLogUtil.USER_ID_KEY));
        String tenantId = this.headerString(headers.get(TraceLogUtil.TENANT_ID_KEY));
        String loginPlatform = this.headerString(headers.get(TraceLogUtil.LOGIN_PLATFORM_KEY));
        TraceLogUtil.generateTrackId(trackId);
        Long userIdValue = this.parseLong(userId);
        Long tenantIdValue = this.parseLong(tenantId);
        TraceLogUtil.cacheTrackUserId(userIdValue);
        TraceLogUtil.cacheTenantId(tenantIdValue);
        TraceLogUtil.cacheLoginPlatform(loginPlatform);
    }

    /**
     * 消息头值转字符串
     * @param value 消息头值
     * @return 字符串，null原样返回
     */
    private String headerString(Object value) {
        if (value == null) {
            return null;
        }
        return String.valueOf(value);
    }

    /**
     * 解析消息头数值，非法格式返回null
     * @param value 数值字符串
     * @return 数值
     */
    private Long parseLong(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            logger.warn("mq trace header invalid, valueType=number");
            return null;
        }
    }
}
