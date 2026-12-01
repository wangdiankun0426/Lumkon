package com.lumkon.config.aspectj.aspect;

import com.lumkon.config.rabbitmq.MqProducer;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.constant.AspectOrder;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.LoginPlatformEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.config.util.IpRegionUtil;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 23:55:00
 * 审计事件切面，审计事件唯一的采集投递入口，方法结束后按注解操作类型构造或采集挂载事件并直发MQ
 */
@Aspect
@Component
@Order(AspectOrder.AUDIT_EVENT_LOG)
public class AuditEventAspect {
    private final static Logger logger = LoggerFactory.getLogger(AuditEventAspect.class);
    /**
     * 失败原因最大长度
     */
    private static final int FAIL_REASON_MAX_LENGTH = 255;
    @Autowired
    private MqProducer mqProducer;

    /**
     * 切点
     */
    @Pointcut("@annotation(com.lumkon.config.aspectj.annotation.AuditEvent)")
    public void pointcut() {
    }

    /**
     * 环绕通知，方法结束后采集审计事件投递，投递异常不阻断业务，采集后恢复线程会话为进入时状态
     * @param joinPoint 连接点
     * @return 业务结果
     * @throws Throwable 业务异常
     */
    @Around(value = "pointcut()")
    public Object doAround(ProceedingJoinPoint joinPoint) throws Throwable {
        AuditEvent annotation = this.getAnnotation(joinPoint);
        if (annotation == null) {
            return joinPoint.proceed();
        }
        AuditEventEnum eventType = annotation.eventType();
        boolean onlySuccess = annotation.onlySuccess();
        boolean hadSession = SessionHolder.getCurrentUserId() != null;
        long start = System.nanoTime();
        Object obj = null;
        try {
            obj = joinPoint.proceed();
            return obj;
        } finally {
            try {
                this.collect(obj, eventType, onlySuccess, start);
            } finally {
                // 清理方法执行中新建的会话，防线程复用残留身份
                if (!hadSession && SessionHolder.getCurrentUserId() != null) {
                    SessionHolder.clearLocalSession();
                }
            }
        }
    }

    /**
     * 采集审计事件，按注解操作类型构造事件并补全结果与耗时后直发MQ
     * @param obj 方法返回值
     * @param eventType 注解操作类型
     * @param onlySuccess 是否仅成功记录
     * @param start 开始时间纳秒
     */
    private void collect(Object obj, AuditEventEnum eventType, boolean onlySuccess, long start) {
        if (!(obj instanceof ResultData<?> result)) {
            return;
        }
        if (onlySuccess && result.getCode() != ResultData.OK) {
            return;
        }
        // 无登录上下文时无法确定操作人，跳过投递
        if (SessionHolder.getCurrentUserId() == null) {
            logger.warn("audit event skipped without login context, action={}", eventType.name());
            return;
        }
        com.lumkon.common.bean.audit.entity.AuditEvent event = this.newEvent(eventType);
        int code = result.getCode();
        String message = result.getMessage();
        Long objId = result.getObjId();
        this.fillResult(event, code, message, objId);
        long durationMs = (System.nanoTime() - start) / 1000000L;
        event.setDurationMs(durationMs);
        this.publish(event);
    }

    /**
     * 按操作类型构建审计事件并填充当前请求线程上下文，资源类型取动作编码首段
     * @param eventType 操作类型
     * @return 审计事件
     */
    private com.lumkon.common.bean.audit.entity.AuditEvent newEvent(AuditEventEnum eventType) {
        com.lumkon.common.bean.audit.entity.AuditEvent event = new com.lumkon.common.bean.audit.entity.AuditEvent();
        String action = eventType.name();
        event.setAction(action);
        int separator = action.indexOf('_');
        String resourceType = separator > 0 ? action.substring(0, separator) : action;
        event.setResourceType(resourceType);
        event.setResult(AuditResultEnum.SUCCESS.name());
        Long tenantId = SessionHolder.getCurrentTenantId();
        event.setTenantId(tenantId);
        Long actorId = SessionHolder.getCurrentUserId();
        event.setActorId(actorId);
        Integer loginPlatform = SessionHolder.getCurrentLoginPlatform();
        LoginPlatformEnum platformEnum = LoginPlatformEnum.indexOf(loginPlatform);
        event.setLoginPlatform(platformEnum.getValue());
        String traceId = TraceLogUtil.getTrackId();
        event.setTraceId(traceId);
        String sourceIp = TraceLogUtil.getSourceIp();
        event.setSourceIp(sourceIp);
        String ipRegion = IpRegionUtil.getRegion(sourceIp);
        event.setIpRegion(ipRegion);
        return event;
    }

    /**
     * 校验补全事件字段后投递，非法事件与投递失败只记日志不抛出
     * @param event 审计事件
     */
    private void publish(com.lumkon.common.bean.audit.entity.AuditEvent event) {
        Long tenantId = event.getTenantId();
        if (tenantId == null || StringUtil.isBlank(event.getAction())) {
            logger.error("audit event invalid, action={}, tenantId={}", event.getAction(), tenantId);
            return;
        }
        String eventId = event.getEventId();
        if (StringUtil.isBlank(eventId)) {
            String generatedId = UUID.randomUUID().toString();
            event.setEventId(generatedId);
        }
        if (event.getEventTime() == null) {
            Instant now = Instant.now();
            event.setEventTime(now);
        }
        String failReason = this.truncate(event.getFailReason(), FAIL_REASON_MAX_LENGTH);
        event.setFailReason(failReason);
        String payload = JsonUtil.toString(event);
        String finalEventId = event.getEventId();
        try {
            mqProducer.sendAuditEventMq(payload, finalEventId);
        } catch (Exception exception) {
            logger.error("audit event publish failed, eventId={}", finalEventId, exception);
        }
    }

    /**
     * 按业务返回码填充结果与失败原因，事件未带资源id时用操作对象id回填
     * @param event 审计事件
     * @param code 返回码
     * @param message 返回消息
     * @param objId 操作对象id
     */
    private void fillResult(com.lumkon.common.bean.audit.entity.AuditEvent event, int code, String message, Long objId) {
        AuditResultEnum resultType = code == ResultData.OK ? AuditResultEnum.SUCCESS : AuditResultEnum.FAILURE;
        if (code == ErrorCodeEnum.NO_PERMISSION.getValue()) {
            resultType = AuditResultEnum.DENIED;
        }
        String result = resultType.name();
        event.setResult(result);
        if (code != ResultData.OK) {
            String failReason = this.resolveFailReason(code, message);
            event.setFailReason(failReason);
        }
        String resourceId = event.getResourceId();
        if (StringUtil.isBlank(resourceId) && objId != null && objId > 0) {
            String objIdText = String.valueOf(objId);
            event.setResourceId(objIdText);
        }
    }

    /**
     * 取失败原因，消息为空时回退错误码描述
     * @param code 返回码
     * @param message 返回消息
     * @return 失败原因
     */
    private String resolveFailReason(int code, String message) {
        if (StringUtil.isNotBlank(message)) {
            return message;
        }
        ErrorCodeEnum errorCode = ErrorCodeEnum.indexOf(code);
        return errorCode.getDesc();
    }

    /**
     * 获取方法上的审计采集注解
     * @param joinPoint 连接点
     * @return 注解，缺失返回null
     */
    private AuditEvent getAnnotation(JoinPoint joinPoint) {
        Signature signature = joinPoint.getSignature();
        if (!(signature instanceof MethodSignature methodSignature)) {
            return null;
        }
        Method method = methodSignature.getMethod();
        if (method == null) {
            return null;
        }
        return method.getAnnotation(AuditEvent.class);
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
