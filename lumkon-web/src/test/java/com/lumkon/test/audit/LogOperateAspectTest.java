package com.lumkon.test.audit;

import com.lumkon.common.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.config.aspectj.aspect.LogOperateAspect;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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
 * @since 2026-11-23 13:18:40
 * 操作审计切面测试
 */
class LogOperateAspectTest {

    private IAuditRecorder auditRecorder;
    private LogOperateAspect aspect;
    private ProceedingJoinPoint joinPoint;
    private MethodSignature signature;

    @BeforeEach
    void setUp() {
        auditRecorder = mock(IAuditRecorder.class);
        aspect = new LogOperateAspect();
        ReflectionTestUtils.setField(aspect, "auditRecorder", auditRecorder);
        joinPoint = mock(ProceedingJoinPoint.class);
        signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(auditRecorder.record(any(AuditEvent.class))).thenReturn(true);
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(201L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证角色修改成功时按操作类型记录事件和资源标识且不改动业务返回对象
     */
    @Test
    void shouldRecordSuccessfulOperation() throws Throwable {
        Method method = AuditOperateFixture.class.getMethod("updateRole");
        when(signature.getMethod()).thenReturn(method);
        ResultData<Void> businessResult = new ResultData<>();
        businessResult.setCode(ResultData.OK);
        businessResult.setObjId(99L);
        when(joinPoint.proceed()).thenReturn(businessResult);
        Object returned = aspect.doAround(joinPoint);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).record(captor.capture());
        AuditEvent event = captor.getValue();
        assertEquals("SUCCESS", event.getResult());
        assertEquals("99", event.getResourceId());
        assertEquals("ROLE_UPDATE", event.getAction());
        assertEquals(businessResult, returned);
        assertEquals(99L, businessResult.getObjId());
    }

    /**
     * 验证业务返回无权限时记录DENIED而不是普通FAILURE
     */
    @Test
    void shouldRecordDeniedOperation() throws Throwable {
        Method method = AuditOperateFixture.class.getMethod("updateRole");
        when(signature.getMethod()).thenReturn(method);
        ResultData<Void> businessResult = new ResultData<>();
        businessResult.setCode(506);
        businessResult.setMessage("无操作权限");
        when(joinPoint.proceed()).thenReturn(businessResult);
        aspect.doAround(joinPoint);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).record(captor.capture());
        AuditEvent event = captor.getValue();
        assertEquals("DENIED", event.getResult());
        assertEquals("无操作权限", event.getFailReason());
    }

    /**
     * 验证详情类型直接放行且不产生新审计事件
     */
    @Test
    void shouldSkipDetailOperation() throws Throwable {
        Method method = AuditOperateFixture.class.getMethod("queryUserDetail");
        when(signature.getMethod()).thenReturn(method);
        ResultData<Void> businessResult = new ResultData<>();
        businessResult.setCode(ResultData.OK);
        when(joinPoint.proceed()).thenReturn(businessResult);
        aspect.doAround(joinPoint);
        verifyNoInteractions(auditRecorder);
    }
}
