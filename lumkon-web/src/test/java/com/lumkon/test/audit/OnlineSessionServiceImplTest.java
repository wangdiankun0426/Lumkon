package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.result.OnlineSessionResult;
import com.lumkon.common.bean.base.BaseQuery;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.manage.auth.impl.OnlineSessionServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
 * 在线会话服务测试
 */
class OnlineSessionServiceImplTest {

    private RedisService redisService;
    private UserDao userDao;
    private OnlineSessionServiceImpl onlineSessionService;

    @BeforeEach
    void setUp() {
        redisService = mock(RedisService.class);
        userDao = mock(UserDao.class);
        onlineSessionService = new OnlineSessionServiceImpl();
        ReflectionTestUtils.setField(onlineSessionService, "redisService", redisService);
        ReflectionTestUtils.setField(onlineSessionService, "userDao", userDao);
        Session current = new Session();
        current.setTenantId(103L);
        current.setUserId(201L);
        SessionHolder.initLocalSession(current);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证在线列表过滤失效成员并清理索引且批量补齐有效用户名称
     */
    @Test
    void shouldFilterStaleSessionAndSupplyUserName() {
        String indexKey = ObjectCacheKey.TENANT_LOGIN_SESSION + 103L;
        when(redisService.sMembers(indexKey)).thenReturn(Set.of("session-1", "session-2"));
        Session validSession = new Session();
        validSession.setSessionId("session-1");
        validSession.setTenantId(103L);
        validSession.setUserId(201L);
        validSession.setSessionVersion(ObjectCacheKey.SESSION_VERSION);
        validSession.setLoginPlatform(1);
        validSession.setLoginTime(1000L);
        String validJson = JsonUtil.toString(validSession);
        List<String> staleValues = new ArrayList<>();
        staleValues.add(validJson);
        staleValues.add(null);
        when(redisService.mGet(anyList())).thenReturn(staleValues);
        UserResult user = new UserResult();
        user.setId(201L);
        user.setName("演示用户");
        when(userDao.queryUserList(any(UserQuery.class))).thenReturn(List.of(user));
        ResultData<PageResult<OnlineSessionResult>> result = onlineSessionService.queryOnlineSessionList(new BaseQuery());
        List<OnlineSessionResult> rows = result.getData().getRows();
        assertEquals(1, rows.size());
        assertEquals("演示用户", rows.get(0).getUserName());
        verify(redisService).sRem(indexKey, "session-2");
    }

    /**
     * 验证记录在线会话时写入租户集合并同步续期一小时
     */
    @Test
    void shouldTrackAndExpireTenantIndex() {
        Session session = new Session();
        session.setTenantId(103L);
        session.setSessionId("session-1");
        String indexKey = ObjectCacheKey.TENANT_LOGIN_SESSION + 103L;
        when(redisService.sAdd(indexKey, "session-1")).thenReturn(true);
        when(redisService.expire(indexKey, 3600L)).thenReturn(true);
        ResultData<Void> trackResult = onlineSessionService.track(session);
        assertEquals(ResultData.OK, trackResult.getCode());
        verify(redisService).expire(indexKey, 3600L);
    }
}
