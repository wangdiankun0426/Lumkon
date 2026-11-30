package com.lumkon.config.aspectj.aspect;

import com.lumkon.config.audit.AuditDiffContext;
import com.lumkon.config.audit.AuditDiffUtil;
import com.lumkon.config.audit.AuditEventFactory;
import com.lumkon.config.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.dto.AuditDiffSnapshot;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.constant.AspectOrder;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.LogOperate;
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

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/3 16:34
 */
@Aspect
@Component
@Order(AspectOrder.OPERATE_LOG)
public class LogOperateAspect {
    private final static Logger logger = LoggerFactory.getLogger(LogOperateAspect.class);
    @Autowired
    private IAuditRecorder auditRecorder;

    /**
     * 切点
     */
    @Pointcut("@annotation(com.lumkon.config.aspectj.annotation.LogOperate)")
    public void pointcut() {
    }

    /**
     * 环绕通知
     * @param joinPoint 连接点
     * @return 业务结果
     * @throws Throwable 业务异常
     */
    @Around(value = "pointcut()")
    public Object doAround(ProceedingJoinPoint joinPoint) throws Throwable {
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            throw new BaseException(ErrorCodeEnum.NOT_LOGIN);
        }
        LogOperate annotation = this.getAnnotation(joinPoint);
        if (annotation == null) {
            return joinPoint.proceed();
        }
        OperateTypeEnum operateType = annotation.operateType();
        String operateName = operateType.name();
        if (operateName.contains("_DETAIL")) {
            return joinPoint.proceed();
        }
        long start = System.nanoTime();
        AuditEvent event = this.createEvent(operateType);
        AuditDiffContext.push();
        try {
            Object obj = joinPoint.proceed();
            ResultData<?> result = (ResultData<?>) obj;
            int code = result.getCode();
            Long objId = result.getObjId();
            String message = result.getMessage();
            this.fillResult(event, code, message, objId);
            return obj;
        } catch (BaseException exception) {
            Integer code = exception.getCode();
            int resultCode = code == null ? ErrorCodeEnum.SYSTEM_ERROR.getValue() : code;
            String message = exception.getMessage();
            this.fillResult(event, resultCode, message, null);
            throw exception;
        } catch (Throwable throwable) {
            String errorMessage = throwable.getMessage();
            logger.error("operate audit aspect error, errMsg={}", errorMessage, throwable);
            int systemErrorCode = ErrorCodeEnum.SYSTEM_ERROR.getValue();
            this.fillResult(event, systemErrorCode, "系统异常", null);
            throw throwable;
        } finally {
            AuditDiffSnapshot snapshot = AuditDiffContext.pop();
            AuditDiffUtil.apply(event, snapshot);
            long durationMs = (System.nanoTime() - start) / 1000000L;
            event.setDurationMs(durationMs);
            String recordedEventId = snapshot == null ? null : snapshot.getRecordedEventId();
            String successResult = AuditResultEnum.SUCCESS.name();
            String eventResult = event.getResult();
            boolean alreadyRecorded = StringUtil.isNotBlank(recordedEventId) && successResult.equals(eventResult);
            if (!alreadyRecorded) {
                boolean recorded = auditRecorder.record(event);
                if (!recorded) {
                    String eventId = event.getEventId();
                    logger.error("operate audit event record failed, eventId={}", eventId);
                }
            }
        }
    }

    /**
     * 按操作类型创建事件，资源类型取动作编码首段
     * @param operateType 操作类型
     * @return 审计事件
     */
    private AuditEvent createEvent(OperateTypeEnum operateType) {
        String action = operateType.name();
        AuditEvent event = AuditEventFactory.create(AuditCategoryEnum.OPERATE, action, AuditResultEnum.FAILURE);
        int separator = action.indexOf('_');
        String resourceType = separator > 0 ? action.substring(0, separator) : action;
        event.setResourceType(resourceType);
        return event;
    }

    /**
     * 按业务返回码填充结果失败原因与资源id
     * @param event 审计事件
     * @param code 返回码
     * @param message 返回消息
     * @param objId 操作对象id
     */
    private void fillResult(AuditEvent event, int code, String message, Long objId) {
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
        if (objId != null && objId > 0) {
            String resourceId = String.valueOf(objId);
            event.setResourceId(resourceId);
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

    private LogOperate getAnnotation(JoinPoint joinPoint) {
        Signature signature = joinPoint.getSignature();
        MethodSignature methodSignature = (MethodSignature) signature;
        Method method = methodSignature.getMethod();
        if (method != null) {
            return method.getAnnotation(LogOperate.class);
        }
        return null;
    }
}
