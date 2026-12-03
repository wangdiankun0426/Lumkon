package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.LoginPlatformEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.config.aspectj.aspect.AuditEventAspect;
import com.lumkon.config.rabbitmq.MqProducer;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 23:58:00
 * 审计事件切面测试，验证注解构造、挂载优先、结果补全与异常吞掉
 */
class AuditEventAspectTest {

    private MqProducer mqProducer;
    private AuditEventAspect aspect;
    private ProceedingJoinPoint joinPoint;

    @BeforeEach
    void setUp() throws NoSuchMethodException {
        mqProducer = mock(MqProducer.class);
        aspect = new AuditEventAspect();
        ReflectionTestUtils.setField(aspect, "mqProducer", mqProducer);
        joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = AuditEventAspectFixture.class.getMethod("updateRole");
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getSignature()).thenReturn(signature);
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(201L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        session.setLoginPlatform(LoginPlatformEnum.PC.getValue());
        SessionHolder.initLocalSession(session);
        TraceLogUtil.cacheSourceIp("114.114.114.114");
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
        TraceLogUtil.clear();
    }

    /**
     * 验证无挂载事件时切片按注解操作类型构造事件，成功码补全SUCCESS并回填资源id，补全来源IP地区与使用平台后直发MQ
     */
    @Test
    void shouldConstructFromAnnotationWhenNoAttachedEvent() throws Throwable {
        ResultData<Void> businessResult = new ResultData<>();
        businessResult.setCode(ResultData.OK);
        businessResult.setObjId(99L);
        when(joinPoint.proceed()).thenReturn(businessResult);
        Object returned = aspect.doAround(joinPoint);
        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> eventIdCaptor = ArgumentCaptor.forClass(String.class);
        verify(mqProducer).sendAuditEventMq(payloadCaptor.capture(), eventIdCaptor.capture());
        AuditEvent event = JsonUtil.toObject(payloadCaptor.getValue(), AuditEvent.class);
        assertEquals("ROLE_UPDATE", event.getAction());
        assertEquals(AuditResultEnum.SUCCESS.getValue(), event.getResult());
        assertEquals(ObjectTypeEnum.ROLE.getValue(), event.getObjectType());
        assertEquals(99L, event.getObjectId());
        assertEquals(103L, event.getTenantId());
        assertEquals("114.114.114.114", event.getSourceIp());
        assertNotNull(event.getIpRegion());
        assertEquals(1, event.getLoginPlatform());
        assertNotNull(event.getEventId());
        assertNotNull(event.getEventTime());
        assertNotNull(event.getDurationMs());
        assertEquals(event.getEventId(), eventIdCaptor.getValue());
        assertEquals(businessResult, returned);
    }


    /**
     * 验证返回码为无权限时事件结果补全为DENIED并携带失败原因
     */
    @Test
    void shouldFillDeniedWithFailReason() throws Throwable {
        ResultData<Void> businessResult = new ResultData<>();
        businessResult.setCode(506);
        businessResult.setMessage("无操作权限");
        when(joinPoint.proceed()).thenReturn(businessResult);
        aspect.doAround(joinPoint);
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(mqProducer).sendAuditEventMq(captor.capture(), anyString());
        AuditEvent event = JsonUtil.toObject(captor.getValue(), AuditEvent.class);
        assertEquals("ROLE_UPDATE", event.getAction());
        assertEquals(AuditResultEnum.DENIED.getValue(), event.getResult());
        assertEquals("无操作权限", event.getFailReason());
    }

    /**
     * 验证业务返回null（异常路径无信封）时跳过采集不投递
     */
    @Test
    void shouldSkipWhenReturnNull() throws Throwable {
        when(joinPoint.proceed()).thenReturn(null);
        Object returned = aspect.doAround(joinPoint);
        assertNull(returned);
        verifyNoInteractions(mqProducer);
    }

    /**
     * 验证MQ投递异常被吞掉不阻断业务返回
     */
    @Test
    void shouldSwallowPublishFailure() throws Throwable {
        doThrow(new RuntimeException("mq down")).when(mqProducer).sendAuditEventMq(anyString(), anyString());
        ResultData<Void> businessResult = new ResultData<>();
        businessResult.setCode(ResultData.OK);
        when(joinPoint.proceed()).thenReturn(businessResult);
        Object returned = aspect.doAround(joinPoint);
        assertEquals(businessResult, returned);
    }

    /**
     * 验证注解声明仅成功记录时，业务返回失败码直接跳过不投递
     */
    @Test
    void shouldSkipFailedWhenOnlySuccess() throws Throwable {
        MethodSignature loginSignature = mock(MethodSignature.class);
        Method loginMethod = AuditEventAspectFixture.class.getMethod("loginOnlySuccess");
        when(loginSignature.getMethod()).thenReturn(loginMethod);
        ProceedingJoinPoint loginJoinPoint = mock(ProceedingJoinPoint.class);
        when(loginJoinPoint.getSignature()).thenReturn(loginSignature);
        ResultData<Void> failedResult = new ResultData<>();
        failedResult.setErrorCode(com.lumkon.common.enums.ErrorCodeEnum.LONG_PASSWORD_ERROR);
        when(loginJoinPoint.proceed()).thenReturn(failedResult);
        aspect.doAround(loginJoinPoint);
        verifyNoInteractions(mqProducer);
    }

    /**
     * 验证登录时无会话不拦截，方法中建立会话后事件补全操作人与租户，投递后线程会话清空
     */
    @Test
    void shouldFillActorFromSessionEstablishedByBusinessAndRestoreThread() throws Throwable {
        SessionHolder.clearLocalSession();
        MethodSignature loginSignature = mock(MethodSignature.class);
        Method loginMethod = AuditEventAspectFixture.class.getMethod("loginOnlySuccess");
        when(loginSignature.getMethod()).thenReturn(loginMethod);
        ProceedingJoinPoint loginJoinPoint = mock(ProceedingJoinPoint.class);
        when(loginJoinPoint.getSignature()).thenReturn(loginSignature);
        Session newSession = new Session();
        newSession.setSessionId("login-session-303");
        newSession.setUserId(303L);
        newSession.setTenantId(109L);
        newSession.setAccountType(AccountTypeEnum.COMMON.getValue());
        ResultData<Session> loginResult = new ResultData<>();
        loginResult.setCode(ResultData.OK);
        loginResult.setData(newSession);
        when(loginJoinPoint.proceed()).thenAnswer(invocation -> {
            SessionHolder.initLocalSession(newSession);
            return loginResult;
        });
        Object returned = aspect.doAround(loginJoinPoint);
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(mqProducer).sendAuditEventMq(captor.capture(), anyString());
        AuditEvent event = JsonUtil.toObject(captor.getValue(), AuditEvent.class);
        assertEquals("LOGIN_SUCCESS", event.getAction());
        assertEquals(AuditResultEnum.SUCCESS.getValue(), event.getResult());
        assertEquals(ObjectTypeEnum.USER.getValue(), event.getObjectType());
        assertEquals(303L, event.getActorId());
        assertEquals(109L, event.getTenantId());
        assertEquals(loginResult, returned);
        assertNull(SessionHolder.getCurrentUserId());
    }

    /**
     * 验证方法结束后仍无登录上下文时不抛不投，仅透传业务结果
     */
    @Test
    void shouldSkipWithoutThrowingWhenNoSessionAfterBusiness() throws Throwable {
        SessionHolder.clearLocalSession();
        MethodSignature loginSignature = mock(MethodSignature.class);
        Method loginMethod = AuditEventAspectFixture.class.getMethod("loginOnlySuccess");
        when(loginSignature.getMethod()).thenReturn(loginMethod);
        ProceedingJoinPoint loginJoinPoint = mock(ProceedingJoinPoint.class);
        when(loginJoinPoint.getSignature()).thenReturn(loginSignature);
        ResultData<Session> loginResult = new ResultData<>();
        loginResult.setCode(ResultData.OK);
        when(loginJoinPoint.proceed()).thenReturn(loginResult);
        Object returned = aspect.doAround(loginJoinPoint);
        assertEquals(loginResult, returned);
        verifyNoInteractions(mqProducer);
    }

}
