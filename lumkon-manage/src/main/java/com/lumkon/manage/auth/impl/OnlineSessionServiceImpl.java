package com.lumkon.manage.auth.impl;

import com.lumkon.common.bean.audit.result.OnlineSessionResult;
import com.lumkon.common.bean.base.BaseQuery;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.manage.auth.IOnlineSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 在线会话服务实现
 */
@Service
public class OnlineSessionServiceImpl implements IOnlineSessionService {

    /**
     * 租户会话索引过期秒数
     */
    private static final long INDEX_EXPIRE_SECONDS = 3600L;
    @Autowired
    private RedisService redisService;
    @Autowired
    private UserDao userDao;

    /**
     * 查询当前租户在线会话
     * @param query 分页参数
     * @return 在线会话分页
     */
    @Override
    public ResultData<PageResult<OnlineSessionResult>> queryOnlineSessionList(BaseQuery query) {
        ResultData<PageResult<OnlineSessionResult>> result = new ResultData<>();
        if (query == null) {
            query = new BaseQuery();
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        if (tenantId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Integer pageNo = query.getPageNo();
        Integer pageSize = query.getPageSize();
        if (pageNo == null || pageNo < 1 || pageSize == null || pageSize < 1 || pageSize > 100) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String indexKey = ObjectCacheKey.TENANT_LOGIN_SESSION + tenantId;
        Set<String> members = redisService.sMembers(indexKey);
        if (members == null) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        List<String> sessionIds = new ArrayList<>(members);
        Collections.sort(sessionIds);
        List<String> sessionKeys = new ArrayList<>();
        for (String sessionId : sessionIds) {
            String sessionKey = ObjectCacheKey.LOGIN_SESSION + sessionId;
            sessionKeys.add(sessionKey);
        }
        List<String> sessionJsonList = redisService.mGet(sessionKeys);
        if (sessionJsonList == null || sessionJsonList.size() != sessionIds.size()) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        List<OnlineSessionResult> validRows = new ArrayList<>();
        for (int index = 0; index < sessionIds.size(); index++) {
            String sessionId = sessionIds.get(index);
            String sessionJson = sessionJsonList.get(index);
            Session session = this.parseValidSession(sessionJson, tenantId);
            if (session == null) {
                this.untrack(tenantId, sessionId);
                continue;
            }
            OnlineSessionResult row = new OnlineSessionResult();
            row.setSessionId(sessionId);
            row.setTenantId(tenantId);
            Long userId = session.getUserId();
            Integer loginPlatform = session.getLoginPlatform();
            Long loginTime = session.getLoginTime();
            row.setUserId(userId);
            row.setLoginPlatform(loginPlatform);
            row.setLoginTime(loginTime);
            validRows.add(row);
        }
        validRows.sort((first, second) -> {
            Long firstTime = first.getLoginTime() == null ? 0L : first.getLoginTime();
            Long secondTime = second.getLoginTime() == null ? 0L : second.getLoginTime();
            return Long.compare(secondTime, firstTime);
        });
        int startRow = query.getStartRow();
        int endRow = Math.min(startRow + pageSize, validRows.size());
        List<OnlineSessionResult> rows = startRow >= validRows.size()
                ? new ArrayList<>() : new ArrayList<>(validRows.subList(startRow, endRow));
        List<Long> userIds = new ArrayList<>();
        for (OnlineSessionResult row : rows) {
            Long userId = row.getUserId();
            if (userId != null) {
                userIds.add(userId);
            }
        }
        this.supplyUserNames(rows, userIds, tenantId);
        PageResult<OnlineSessionResult> pageResult = new PageResult<>();
        pageResult.setRows(rows);
        pageResult.setTotal(validRows.size());
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 记录或续期在线会话
     * @param session 会话
     * @return 是否成功
     */
    @Override
    public ResultData<Void> track(Session session) {
        ResultData<Void> result = new ResultData<>();
        if (session == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long tenantId = session.getTenantId();
        String sessionId = session.getSessionId();
        if (tenantId == null || StringUtil.isBlank(sessionId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String indexKey = ObjectCacheKey.TENANT_LOGIN_SESSION + tenantId;
        boolean added = redisService.sAdd(indexKey, sessionId);
        if (!added) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        boolean expired = redisService.expire(indexKey, INDEX_EXPIRE_SECONDS);
        if (!expired) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 移除在线会话
     * @param tenantId 租户id
     * @param sessionId 会话标识
     * @return 是否成功
     */
    @Override
    public ResultData<Void> untrack(Long tenantId, String sessionId) {
        ResultData<Void> result = new ResultData<>();
        if (tenantId == null || StringUtil.isBlank(sessionId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String indexKey = ObjectCacheKey.TENANT_LOGIN_SESSION + tenantId;
        boolean removed = redisService.sRem(indexKey, sessionId);
        if (!removed) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 解析会话JSON并校验租户归属与会话版本
     * @param sessionJson 会话JSON
     * @param tenantId 租户id
     * @return 有效会话，无效返回null
     */
    private Session parseValidSession(String sessionJson, Long tenantId) {
        if (StringUtil.isBlank(sessionJson)) {
            return null;
        }
        try {
            Session session = JsonUtil.toObject(sessionJson, Session.class);
            if (session == null || !Objects.equals(tenantId, session.getTenantId())) {
                return null;
            }
            Integer sessionVersion = session.getSessionVersion();
            if (sessionVersion == null || sessionVersion != ObjectCacheKey.SESSION_VERSION) {
                return null;
            }
            return session;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /**
     * 批量补齐在线会话的用户名称
     * @param rows 在线会话列表
     * @param userIds 用户id列表
     * @param tenantId 租户id
     */
    private void supplyUserNames(List<OnlineSessionResult> rows, List<Long> userIds, Long tenantId) {
        if (rows.isEmpty() || userIds.isEmpty()) {
            return;
        }
        UserQuery userQuery = new UserQuery();
        userQuery.setTenantId(tenantId);
        userQuery.setIds(userIds);
        userQuery.setPage(false);
        List<UserResult> users = userDao.queryUserList(userQuery);
        if (users == null) {
            return;
        }
        Map<Long, String> userNameMap = new HashMap<>();
        for (UserResult user : users) {
            Long userId = user.getId();
            String userName = user.getName();
            userNameMap.put(userId, userName);
        }
        for (OnlineSessionResult row : rows) {
            Long userId = row.getUserId();
            String userName = userNameMap.get(userId);
            row.setUserName(userName);
        }
    }
}
