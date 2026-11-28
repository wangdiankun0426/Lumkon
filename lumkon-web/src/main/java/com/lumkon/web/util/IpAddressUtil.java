package com.lumkon.web.util;

import com.lumkon.common.utils.StringUtil;
import jakarta.servlet.http.HttpServletRequest;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 请求地址解析工具
 */
public final class IpAddressUtil {

    private IpAddressUtil() {
    }

    /**
     * 解析请求方地址
     * @param request 请求
     * @return 请求方地址
     */
    public static String getIpAddress(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ip = request.getHeader("X-Real-IP");
        if (isUnknown(ip)) {
            ip = request.getHeader("X-cloud-ip");
        }
        if (isUnknown(ip)) {
            ip = request.getHeader("x-forwarded-for");
        }
        if (isUnknown(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (isUnknown(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (isUnknown(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (isUnknown(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (isUnknown(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    /**
     * 判断IP是否为空或unknown占位值
     * @param ip IP地址
     * @return 是否无效
     */
    private static boolean isUnknown(String ip) {
        return StringUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip);
    }
}
