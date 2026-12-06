package com.lumkon.web.rest.filter;

import com.lumkon.common.utils.IpAddressUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025/10/22 13:01
 * TraceId过滤器
 */
public class TraceIdFilter implements Filter {

    private static final Pattern TRACK_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{16,64}$");

    /**
     * 过滤器
     * @param request 请求
     * @param response 响应
     * @param chain 过滤器链
     * @throws IOException 抛出IO异常
     * @throws ServletException 抛出Servlet异常
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        try {
            HttpServletRequest req = (HttpServletRequest) request;
            HttpServletResponse resp = (HttpServletResponse) response;
            String trackId = req.getHeader(TraceLogUtil.TRACK_ID_KEY);
            if (StringUtil.isBlank(trackId) || !TRACK_ID_PATTERN.matcher(trackId).matches()) {
                trackId = null;
            }
            trackId = TraceLogUtil.generateTrackId(trackId);
            resp.setHeader(TraceLogUtil.TRACK_ID_KEY, trackId);
            String sourceIp = IpAddressUtil.getIpAddress(req);
            TraceLogUtil.cacheSourceIp(sourceIp);
            chain.doFilter(request, response);
        } finally {
            TraceLogUtil.clear();
        }
    }
}
