package com.lumkon.common.bean.audit.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 在线会话展示结果
 */
@Data
public class OnlineSessionResult extends BaseResult {

    /**
     * 会话id
     */
    private String sessionId;

    /**
     * 租户id
     */
    private Long tenantId;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 用户名称
     */
    private String userName;

    /**
     * 登录平台
     */
    private Integer loginPlatform;

    /**
     * 登录时间毫秒
     */
    private Long loginTime;
}