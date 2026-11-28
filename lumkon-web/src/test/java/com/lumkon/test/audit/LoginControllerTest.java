package com.lumkon.test.audit;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.vo.LoginVO;
import com.lumkon.manage.auth.ILoginService;
import com.lumkon.web.rest.controller.manage.auth.LoginController;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
 * 登录入口安全测试
 */
class LoginControllerTest {

    private ILoginService loginService;
    private LoginController loginController;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        loginService = mock(ILoginService.class);
        loginController = new LoginController();
        ReflectionTestUtils.setField(loginController, "loginService", loginService);
        request = mock(HttpServletRequest.class);
        ResultData<Session> result = new ResultData<>();
        result.setCode(ResultData.OK);
        when(loginService.login(any(LoginVO.class))).thenReturn(result);
    }

    /**
     * 验证客户端提交的租户标识会在认证前被清除且IP仍由服务端解析
     */
    @Test
    void shouldClearClientTenantBeforeLogin() {
        when(request.getHeader("X-Real-IP")).thenReturn("127.0.0.1");
        LoginVO loginVO = new LoginVO();
        loginVO.setTenantId(999L);
        loginController.login(request, loginVO);
        ArgumentCaptor<LoginVO> captor = ArgumentCaptor.forClass(LoginVO.class);
        verify(loginService).login(captor.capture());
        LoginVO captured = captor.getValue();
        assertNull(captured.getTenantId());
        assertNotNull(captured.getIpaddress());
    }

    /**
     * 验证空登录参数会转换为空对象并进入统一失败审计入口
     */
    @Test
    void shouldCreateLoginVoForEmptyRequest() {
        loginController.login(request, null);
        ArgumentCaptor<LoginVO> captor = ArgumentCaptor.forClass(LoginVO.class);
        verify(loginService).login(captor.capture());
        LoginVO captured = captor.getValue();
        assertNotNull(captured);
        assertNull(captured.getTenantId());
    }
}
