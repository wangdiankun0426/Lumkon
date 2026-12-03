package com.lumkon.test.dms;

import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dms.service.impl.OnlyOfficeSessionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
 * @since 2026-12-03 14:00:00
 * OnlyOffice 编辑会话服务测试，校验会话创建、复用与清理
 */
public class OnlyOfficeSessionServiceImplTest {
    private final static Long DOC_ID = 900000000009L;
    private final static long SESSION_EXPIRE_SECONDS = 12 * 60 * 60L;
    private OnlyOfficeSessionServiceImpl onlyOfficeSessionService;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        onlyOfficeSessionService = new OnlyOfficeSessionServiceImpl();
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(onlyOfficeSessionService, "redisService", redisService);
    }

    /**
     * 会话不存在时应生成新会话并写入缓存
     */
    @Test
    void shouldCreateSessionWhenAbsent() {
        String cacheKey = this.buildCacheKey();
        when(redisService.getValue(cacheKey)).thenReturn(null);
        when(redisService.setIfAbsent(eq(cacheKey), anyString(), anyLong(), eq(TimeUnit.SECONDS))).thenReturn(true);
        String documentKey = onlyOfficeSessionService.resolveEditSessionKey(DOC_ID);
        assertTrue(documentKey.startsWith("d" + DOC_ID + "_s"));
        verify(redisService).setIfAbsent(eq(cacheKey), anyString(), eq(SESSION_EXPIRE_SECONDS), eq(TimeUnit.SECONDS));
    }

    /**
     * 会话已存在时应复用原会话并续期
     */
    @Test
    void shouldReuseExistingSession() {
        String cacheKey = this.buildCacheKey();
        when(redisService.getValue(cacheKey)).thenReturn("abc123");
        String documentKey = onlyOfficeSessionService.resolveEditSessionKey(DOC_ID);
        assertEquals("d" + DOC_ID + "_sabc123", documentKey);
        verify(redisService).expire(cacheKey, SESSION_EXPIRE_SECONDS);
    }

    /**
     * 并发首次打开且占用失败时，应读取对方写入的会话
     */
    @Test
    void shouldReuseConcurrentSessionWhenLocked() {
        String cacheKey = this.buildCacheKey();
        when(redisService.getValue(cacheKey)).thenReturn(null, "other456");
        when(redisService.setIfAbsent(eq(cacheKey), anyString(), anyLong(), eq(TimeUnit.SECONDS))).thenReturn(false);
        String documentKey = onlyOfficeSessionService.resolveEditSessionKey(DOC_ID);
        assertEquals("d" + DOC_ID + "_sother456", documentKey);
    }

    /**
     * 只有当前会话key匹配时才视为同一编辑会话
     */
    @Test
    void shouldMatchCurrentSession() {
        String cacheKey = this.buildCacheKey();
        when(redisService.getValue(cacheKey)).thenReturn("abc123");
        assertTrue(onlyOfficeSessionService.matchesEditSession(DOC_ID, "d" + DOC_ID + "_sabc123"));
        assertFalse(onlyOfficeSessionService.matchesEditSession(DOC_ID, "d" + DOC_ID + "_sother"));
    }

    /**
     * 会话不存在或key为空时不允许匹配
     */
    @Test
    void shouldNotMatchWhenSessionAbsent() {
        String cacheKey = this.buildCacheKey();
        when(redisService.getValue(cacheKey)).thenReturn(null);
        assertFalse(onlyOfficeSessionService.matchesEditSession(DOC_ID, "d" + DOC_ID + "_sabc123"));
        assertFalse(onlyOfficeSessionService.matchesEditSession(DOC_ID, null));
    }

    /**
     * 续期会话应只刷新已存在会话的过期时间
     */
    @Test
    void shouldRenewSession() {
        String cacheKey = this.buildCacheKey();
        onlyOfficeSessionService.renewEditSession(DOC_ID);
        verify(redisService).expire(cacheKey, SESSION_EXPIRE_SECONDS);
    }

    /**
     * 清理会话应删除缓存key
     */
    @Test
    void shouldClearSession() {
        String cacheKey = this.buildCacheKey();
        onlyOfficeSessionService.clearEditSession(DOC_ID);
        verify(redisService).del(cacheKey);
    }

    /**
     * 构造会话缓存key
     * @return 缓存key
     */
    private String buildCacheKey() {
        return ObjectCacheKey.ONLYOFFICE_EDIT_SESSION + DOC_ID;
    }
}