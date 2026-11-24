package com.spark.manage.auth;

import com.spark.common.audit.AuditEventFactory;
import com.spark.common.audit.IAuditRecorder;
import com.spark.common.bean.audit.entity.AuditEvent;
import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.sys.entity.Session;
import com.spark.common.bean.sys.vo.LoginVO;
import com.spark.common.enums.AuditActionEnum;
import com.spark.common.enums.AuditCategoryEnum;
import com.spark.common.enums.AuditResultEnum;
import com.spark.common.enums.ErrorCodeEnum;
import com.spark.common.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 认证审计录制组件
 */
@Component
public class AuthAuditRecorder {

    @Autowired
    private IAuditRecorder auditRecorder;

    /**
     * 记录登录结果
     * @param loginVO 登录参数
     * @param result 登录结果
     */
    public void recordLogin(LoginVO loginVO, ResultData<?> result) {
        String failureAction = AuditActionEnum.LOGIN_FAILURE.getAction();
        AuditEvent event = AuditEventFactory.create(AuditCategoryEnum.AUTH, failureAction, AuditResultEnum.FAILURE);
        if (event == null) {
            return;
        }
        if (loginVO != null) {
            this.fillLoginContext(event, loginVO);
        }
        if (event.getTenantId() == null) {
            event.setTenantId(0L);
        }
        this.fillResult(event, result);
        int code = result == null ? ErrorCodeEnum.SYSTEM_ERROR.getValue() : result.getCode();
        if (code == ResultData.OK && loginVO != null) {
            String successAction = AuditActionEnum.LOGIN_SUCCESS.getAction();
            event.setAction(successAction);
            String successResult = AuditResultEnum.SUCCESS.name();
            event.setResult(successResult);
            Long actorId = loginVO.getUserId();
            String actorName = loginVO.getUserName();
            event.setActorId(actorId);
            event.setActorName(actorName);
        } else {
            event.setActorId(null);
            event.setActorName(null);
        }
        auditRecorder.record(event);
    }

    /**
     * 记录主动登出结果
     * @param result 登出结果
     */
    public void recordLogout(ResultData<?> result) {
        this.recordSession(AuditActionEnum.LOGOUT, null, result);
    }

    /**
     * 记录强制退出结果
     * @param targetSession 目标会话
     * @param result 强退结果
     */
    public void recordForceLogout(Session targetSession, ResultData<?> result) {
        this.recordSession(AuditActionEnum.FORCE_LOGOUT, targetSession, result);
    }

    /**
     * 记录会话动作审计事件
     * @param action 系统动作
     * @param targetSession 目标会话
     * @param result 业务结果
     */
    private void recordSession(AuditActionEnum action, Session targetSession, ResultData<?> result) {
        if (action == null) {
            return;
        }
        String actionName = action.getAction();
        AuditEvent event = AuditEventFactory.create(AuditCategoryEnum.AUTH, actionName, AuditResultEnum.FAILURE);
        if (event == null) {
            return;
        }
        if (targetSession != null) {
            Long targetUserId = targetSession.getUserId();
            if (targetUserId != null) {
                event.setResourceType("USER");
                String resourceId = String.valueOf(targetUserId);
                event.setResourceId(resourceId);
            }
        }
        this.fillResult(event, result);
        auditRecorder.record(event);
    }

    /**
     * 补齐登录事件的IP租户与脱敏账号
     * @param event 审计事件
     * @param loginVO 登录参数
     */
    private void fillLoginContext(AuditEvent event, LoginVO loginVO) {
        String sourceIp = loginVO.getIpaddress();
        event.setSourceIp(sourceIp);
        Long tenantId = loginVO.getTenantId();
        event.setTenantId(tenantId == null ? 0L : tenantId);
        String account = this.resolveAccount(loginVO);
        String maskedAccount = this.maskAccount(account);
        event.setAttemptAccount(maskedAccount);
    }

    /**
     * 按业务返回码填充事件结果与失败原因
     * @param event 审计事件
     * @param result 业务结果
     */
    private void fillResult(AuditEvent event, ResultData<?> result) {
        int code = result == null ? ErrorCodeEnum.SYSTEM_ERROR.getValue() : result.getCode();
        if (code == ResultData.OK) {
            String success = AuditResultEnum.SUCCESS.name();
            event.setResult(success);
            return;
        }
        AuditResultEnum resultType = code == ErrorCodeEnum.NO_PERMISSION.getValue()
                ? AuditResultEnum.DENIED : AuditResultEnum.FAILURE;
        String resultName = resultType.name();
        event.setResult(resultName);
        String message = result == null ? "系统异常" : result.getMessage();
        if (StringUtil.isBlank(message)) {
            ErrorCodeEnum errorCode = ErrorCodeEnum.indexOf(code);
            message = errorCode.getDesc();
        }
        event.setFailReason(message);
    }

    /**
     * 按登录名手机号邮箱顺序取尝试账号
     * @param loginVO 登录参数
     * @return 尝试账号
     */
    private String resolveAccount(LoginVO loginVO) {
        String loginName = loginVO.getLoginName();
        if (StringUtil.isNotBlank(loginName)) {
            return loginName;
        }
        String phone = loginVO.getPhone();
        if (StringUtil.isNotBlank(phone)) {
            return phone;
        }
        return loginVO.getEmail();
    }

    /**
     * 脱敏账号，邮箱保留首字符与域名其余保留首尾
     * @param account 原账号
     * @return 脱敏账号
     */
    private String maskAccount(String account) {
        if (StringUtil.isBlank(account)) {
            return null;
        }
        String value = account.trim();
        int atIndex = value.indexOf('@');
        if (atIndex > 0) {
            String domain = value.substring(atIndex);
            return value.charAt(0) + "***" + domain;
        }
        int length = value.length();
        if (length >= 7) {
            String prefix = value.substring(0, 3);
            String suffix = value.substring(length - 4);
            return prefix + "****" + suffix;
        }
        if (length > 2) {
            String prefix = value.substring(0, 1);
            String suffix = value.substring(length - 1);
            return prefix + "***" + suffix;
        }
        return "***";
    }
}
