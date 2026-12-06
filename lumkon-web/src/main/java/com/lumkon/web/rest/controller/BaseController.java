package com.lumkon.web.rest.controller;

import com.lumkon.common.utils.IpAddressUtil;
import jakarta.servlet.http.HttpServletRequest;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/3 14:12
 */
public abstract class BaseController {

    /**
     * 从request中获取请求方IP
     * @param request 请求
     * @return 请求方IP
     */
    protected String getIpAddress(HttpServletRequest request) {
        return IpAddressUtil.getIpAddress(request);
    }

}
