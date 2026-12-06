package com.lumkon.web.rest.interceptor;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.manage.auth.IUserTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Nullable;
import java.io.IOException;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 访问令牌鉴权拦截器
 *
 * 访问令牌是账号级凭证，对全部业务接口生效，不需要为插件另开一套接口：
 *   1. 带 Authorization 的请求是浏览器会话，交给登录拦截器，这里不介入；
 *   2. 没有会话但带 X-Lumkon-Token，用令牌换会话，后续权限判断与浏览器登录一致；
 *   3. 两者都没有则放行，由登录拦截器按原逻辑拒绝（保持未登录提示口径不变）。
 */
@Component
public class AccessTokenInterceptor implements HandlerInterceptor {
    /**
     * 访问令牌请求头
     */
    private final static String TOKEN_HEADER = "X-Lumkon-Token";
    /**
     * 浏览器会话请求头
     */
    private final static String AUTHORIZATION_HEADER = "Authorization";
    /**
     * 请求属性：本次会话由访问令牌建立，请求结束后需要清理
     */
    private final static String TOKEN_SESSION_ATTR = AccessTokenInterceptor.class.getName() + ".SESSION";
    @Autowired
    private IUserTokenService userTokenService;

    /**
     * 用访问令牌建立登录上下文；令牌无效按未登录处理
     * @param request 请求
     * @param response 响应
     * @param handler 处理器
     * @return true 放行，false 中断
     * @throws IOException 写出异常
     */
    @Override
    public boolean preHandle(HttpServletRequest request, @Nullable HttpServletResponse response,
                             @Nullable Object handler) throws IOException {
        // 预检请求不鉴权，避免拦截器破坏跨域协商
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (StringUtil.isNotBlank(request.getHeader(AUTHORIZATION_HEADER))) {
            return true;
        }
        String token = request.getHeader(TOKEN_HEADER);
        if (StringUtil.isBlank(token)) {
            return true;
        }
        Session session = userTokenService.resolveSession(token);
        if (session == null) {
            ResultData<Void> result = new ResultData<>();
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            if (response != null) {
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().print(JsonUtil.toString(result));
            }
            return false;
        }
        SessionHolder.initLocalSession(session);
        TraceLogUtil.cacheTrackUserId(session.getUserId());
        TraceLogUtil.cacheTenantId(session.getTenantId());
        request.setAttribute(TOKEN_SESSION_ATTR, Boolean.TRUE);
        return true;
    }

    /**
     * 只清理由访问令牌建立的上下文，浏览器会话由登录拦截器负责
     * @param request 请求
     * @param response 响应
     * @param handler 处理器
     * @param ex 异常
     */
    @Override
    public void afterCompletion(HttpServletRequest request, @Nullable HttpServletResponse response,
                                @Nullable Object handler, @Nullable Exception ex) {
        if (request.getAttribute(TOKEN_SESSION_ATTR) == null) {
            return;
        }
        SessionHolder.clearLocalSession();
        TraceLogUtil.removeUserId();
        TraceLogUtil.removeTenantId();
    }

    /**
     * 请求处理完成后不介入视图渲染
     * @param request 请求
     * @param response 响应
     * @param handler 处理器
     * @param modelAndView 视图
     */
    @Override
    public void postHandle(HttpServletRequest request, @Nullable HttpServletResponse response,
                           @Nullable Object handler, @Nullable ModelAndView modelAndView) {
    }
}
