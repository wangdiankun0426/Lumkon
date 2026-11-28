package com.lumkon.test.audit;

import com.lumkon.common.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.config.aspectj.aspect.RequiresPermiAspect;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 权限拒绝审计测试
 */
class RequiresPermiAspectTest {

    private IAuditRecorder auditRecorder;
    private RequiresPermiAspect aspect;

    @BeforeEach
    void setUp() {
        auditRecorder = mock(IAuditRecorder.class);
        when(auditRecorder.record(any(AuditEvent.class))).thenReturn(true);
        aspect = new RequiresPermiAspect();
        ReflectionTestUtils.setField(aspect, "auditRecorder", auditRecorder);
        Session session = new Session();
        session.setUserId(201L);
        session.setTenantId(103L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        session.setPermissions(Set.of("log:login:query"));
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证已登录用户权限不足时抛出无权限并仅记录一条安全拒绝事件
     */
    @Test
    void shouldRecordPermissionDenied() throws NoSuchMethodException {
        JoinPoint joinPoint = mock(JoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = AuditPermissionFixture.class.getMethod("exportAudit");
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getSignature()).thenReturn(signature);
        BaseException exception = assertThrows(BaseException.class, () -> aspect.doBefore(joinPoint));
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditRecorder).record(captor.capture());
        AuditEvent event = captor.getValue();
        assertEquals(506, exception.getCode());
        assertEquals("DENIED", event.getResult());
        assertEquals("security.access.denied", event.getAction());
        assertEquals("audit:auth:export", event.getResourceId());
    }
}
