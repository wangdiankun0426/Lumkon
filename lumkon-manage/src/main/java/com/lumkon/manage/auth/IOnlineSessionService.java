package com.lumkon.manage.auth;

import com.lumkon.common.bean.audit.result.OnlineSessionResult;
import com.lumkon.common.bean.base.BaseQuery;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.entity.Session;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 在线会话服务
 */
public interface IOnlineSessionService {

    /**
     * 查询当前租户在线会话
     * @param query 分页参数
     * @return 在线会话分页
     */
    ResultData<PageResult<OnlineSessionResult>> queryOnlineSessionList(BaseQuery query);

    /**
     * 记录或续期在线会话
     * @param session 会话
     * @return 是否成功
     */
    ResultData<Void> track(Session session);

    /**
     * 移除在线会话
     * @param tenantId 租户id
     * @param sessionId 会话标识
     * @return 是否成功
     */
    ResultData<Void> untrack(Long tenantId, String sessionId);
}
