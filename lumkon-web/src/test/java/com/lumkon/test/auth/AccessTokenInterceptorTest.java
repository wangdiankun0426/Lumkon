package com.lumkon.test.auth;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.manage.auth.IOnlineSessionService;
import com.lumkon.manage.auth.IUserTokenService;
import com.lumkon.web.rest.interceptor.AccessTokenInterceptor;
import com.lumkon.web.rest.interceptor.LoginInterceptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
 * @since 2026-12-06 11:50:00
 * 访问令牌鉴权测试，覆盖浏览器会话优先、令牌换会话、无效令牌与上下文清理
 */
public class AccessTokenInterceptorTest {
    private final static Long USER_ID = 305L;
    private final static Long TENANT_ID = 106L;
    private AccessTokenInterceptor accessTokenInterceptor;
    private IUserTokenService userTokenService;

    @BeforeEach
    void setUp() {
        accessTokenInterceptor = new AccessTokenInterceptor();
        userTokenService = mock(IUserTokenService.class);
        ReflectionTestUtils.setField(accessTokenInterceptor, "userTokenService", userTokenService);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 带浏览器会话的请求不解析令牌，避免网页端被令牌逻辑干扰
     */
    @Test
    void shouldSkipBrowserSession() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "browser-session");
        request.addHeader("X-Lumkon-Token", "lk_browser");
        assertTrue(accessTokenInterceptor.preHandle(request, new MockHttpServletResponse(), null));
        verifyNoInteractions(userTokenService);
    }

    /**
     * 既无会话也无令牌时放行，未登录判定仍由登录拦截器负责
     */
    @Test
    void shouldPassThroughWithoutToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertTrue(accessTokenInterceptor.preHandle(request, new MockHttpServletResponse(), null));
        verifyNoInteractions(userTokenService);
    }

    /**
     * 预检请求不鉴权，避免破坏跨域协商
     */
    @Test
    void shouldSkipOptionsRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("OPTIONS");
        request.addHeader("X-Lumkon-Token", "lk_options");
        assertTrue(accessTokenInterceptor.preHandle(request, new MockHttpServletResponse(), null));
        verifyNoInteractions(userTokenService);
    }

    /**
     * 有效令牌建立登录上下文，任意业务接口都能以该账号身份执行
     */
    @Test
    void shouldInitSessionForValidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Lumkon-Token", "lk_valid");
        when(userTokenService.resolveSession("lk_valid")).thenReturn(this.buildSession());

        assertTrue(accessTokenInterceptor.preHandle(request, new MockHttpServletResponse(), null));
        assertEquals(USER_ID, SessionHolder.getCurrentUserId());
        assertEquals(TENANT_ID, SessionHolder.getCurrentTenantId());
    }

    /**
     * 令牌无效时返回未登录，不建立任何上下文
     */
    @Test
    void shouldRejectInvalidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Lumkon-Token", "lk_invalid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(userTokenService.resolveSession("lk_invalid")).thenReturn(null);

        assertFalse(accessTokenInterceptor.preHandle(request, response, null));
        assertNull(SessionHolder.getCurrentUserId());
        assertTrue(response.getContentAsString().contains(String.valueOf(ErrorCodeEnum.NOT_LOGIN.getValue())));
    }

    /**
     * 令牌建立的上下文在请求结束后必须清理，避免线程复用时串身份
     */
    @Test
    void shouldClearSessionAfterCompletion() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Lumkon-Token", "lk_valid");
        when(userTokenService.resolveSession("lk_valid")).thenReturn(this.buildSession());

        assertTrue(accessTokenInterceptor.preHandle(request, new MockHttpServletResponse(), null));
        accessTokenInterceptor.afterCompletion(request, new MockHttpServletResponse(), null, null);
        assertNull(SessionHolder.getCurrentUserId());
    }

    /**
     * 登录拦截器识别令牌已建立的会话，不再要求 Authorization
     */
    @Test
    void shouldLetLoginInterceptorAcceptTokenSession() throws Exception {
        RedisService redisService = mock(RedisService.class);
        IOnlineSessionService onlineSessionService = mock(IOnlineSessionService.class);
        LoginInterceptor loginInterceptor = new LoginInterceptor();
        ReflectionTestUtils.setField(loginInterceptor, "redisService", redisService);
        ReflectionTestUtils.setField(loginInterceptor, "onlineSessionService", onlineSessionService);

        SessionHolder.initLocalSession(this.buildSession());
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertTrue(loginInterceptor.preHandle(request, new MockHttpServletResponse(), null));
        verify(redisService, never()).getValue(org.mockito.ArgumentMatchers.anyString());
    }

    /**
     * 构造令牌换来的会话
     * @return 会话
     */
    private Session buildSession() {
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        session.setAccountType(1);
        return session;
    }
}
