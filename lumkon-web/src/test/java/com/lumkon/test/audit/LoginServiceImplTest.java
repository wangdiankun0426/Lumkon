package com.lumkon.test.audit;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.vo.LoginVO;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.manage.auth.AuthAuditRecorder;
import com.lumkon.manage.auth.impl.LoginServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * 登录审计入口测试
 */
class LoginServiceImplTest {

    private AuthAuditRecorder authAuditRecorder;
    private LoginServiceImpl loginService;

    @BeforeEach
    void setUp() {
        authAuditRecorder = mock(AuthAuditRecorder.class);
        loginService = new LoginServiceImpl();
        ReflectionTestUtils.setField(loginService, "authAuditRecorder", authAuditRecorder);
    }

    /**
     * 验证空登录参数在统一出口返回参数错误并仅记录一次失败审计
     */
    @Test
    void shouldRecordInvalidLoginAtUnifiedExit() {
        ResultData<?> result = loginService.login(null);
        ArgumentCaptor<LoginVO> loginCaptor = ArgumentCaptor.forClass(LoginVO.class);
        ArgumentCaptor<ResultData<?>> resultCaptor = ArgumentCaptor.forClass(ResultData.class);
        verify(authAuditRecorder).recordLogin(loginCaptor.capture(), resultCaptor.capture());
        LoginVO loginVO = loginCaptor.getValue();
        ResultData<?> auditResult = resultCaptor.getValue();
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), auditResult.getCode());
        assertNull(loginVO);
    }
}
