package com.spark.test.audit;

import com.spark.common.audit.IAuditRecorder;
import com.spark.common.bean.audit.entity.AuditEvent;
import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.sys.vo.LoginVO;
import com.spark.common.enums.ErrorCodeEnum;
import com.spark.common.utils.JsonUtil;
import com.spark.manage.auth.AuthAuditRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 认证审计录制测试
 */
class AuthAuditRecorderTest {

    private IAuditRecorder auditRecorder;
    private AuthAuditRecorder authAuditRecorder;

    @BeforeEach
    void setUp() {
        auditRecorder = mock(IAuditRecorder.class);
        authAuditRecorder = new AuthAuditRecorder();
        ReflectionTestUtils.setField(authAuditRecorder, "auditRecorder", auditRecorder);
    }

    /**
     * 验证密码失败事件保留脱敏账号和受控原因且不记录操作者、密码或会话凭证
     */
    @Test
    void shouldMaskFailedLoginAndExcludeSecrets() {
        LoginVO loginVO = new LoginVO();
        loginVO.setTenantId(103L);
        loginVO.setLoginName("13800138000");
        loginVO.setPassword("plain-password");
        loginVO.setSessionId("raw-session-id");
        ResultData<Void> result = new ResultData<>();
        result.setErrorCode(ErrorCodeEnum.LONG_PASSWORD_ERROR);
        authAuditRecorder.recordLogin(loginVO, result);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).record(captor.capture());
        AuditEvent event = captor.getValue();
        String payload = JsonUtil.toString(event);
        assertEquals("auth.login.failed", event.getAction());
        assertEquals("138****8000", event.getAttemptAccount());
        assertNull(event.getActorId());
        assertFalse(payload.contains("plain-password"));
        assertFalse(payload.contains("raw-session-id"));
    }

    /**
     * 验证登录成功事件记录用户快照且不携带原始会话凭证
     */
    @Test
    void shouldRecordSuccessfulLoginWithActor() {
        LoginVO loginVO = new LoginVO();
        loginVO.setTenantId(103L);
        loginVO.setUserId(201L);
        loginVO.setUserName("演示用户");
        loginVO.setSessionId("raw-session-id");
        ResultData<Void> result = new ResultData<>();
        result.setCode(ResultData.OK);
        authAuditRecorder.recordLogin(loginVO, result);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).record(captor.capture());
        AuditEvent event = captor.getValue();
        String payload = JsonUtil.toString(event);
        assertEquals("auth.login.success", event.getAction());
        assertEquals(201L, event.getActorId());
        assertEquals("演示用户", event.getActorName());
        assertFalse(payload.contains("raw-session-id"));
    }

    /**
     * 验证空登录参数仍形成租户零的失败事件而不会因缺少会话上下文被丢弃
     */
    @Test
    void shouldRecordNullLoginAsSystemScopeFailure() {
        ResultData<Void> result = new ResultData<>();
        result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
        authAuditRecorder.recordLogin(null, result);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).record(captor.capture());
        AuditEvent event = captor.getValue();
        assertEquals(0L, event.getTenantId());
        assertEquals("auth.login.failed", event.getAction());
        assertEquals("FAILURE", event.getResult());
    }
}
