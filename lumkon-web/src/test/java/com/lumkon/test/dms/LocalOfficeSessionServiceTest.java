package com.lumkon.test.dms;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dms.service.impl.LocalOfficeSessionServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 本地 Office 编辑会话测试，覆盖凭证签发、滑动续期与释放
 */
public class LocalOfficeSessionServiceTest {
    private final static Long USER_ID = 302L;
    private final static Long TENANT_ID = 105L;
    private final static Long DOC_ID = 910000000002L;
    private final static long TICKET_EXPIRE_SECONDS = 12 * 60 * 60L;
    private LocalOfficeSessionServiceImpl sessionService;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        sessionService = new LocalOfficeSessionServiceImpl();
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(sessionService, "redisService", redisService);
        this.initSession();
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 签发成功时返回带持有者与版本信息的凭证
     */
    @Test
    void shouldReturnTicketWhenIssueSucceeded() {
        when(redisService.setStr(anyString(), anyString(), eq(TICKET_EXPIRE_SECONDS))).thenReturn(true);
        LocalOfficeTicket ticket = sessionService.issueTicket(DOC_ID, 5, "报告.docx", "docx", 10L);
        assertNotNull(ticket);
        assertEquals(DOC_ID, ticket.getDocId());
        assertEquals(USER_ID, ticket.getUserId());
        assertEquals(TENANT_ID, ticket.getTenantId());
        assertEquals(5, ticket.getVersionNo());
        assertEquals("报告.docx", ticket.getName());
        assertEquals("docx", ticket.getExt());
        assertEquals(10L, ticket.getSize());
    }

    /**
     * 凭证缓存写入失败时返回空，由上层报签发失败
     */
    @Test
    void shouldReturnNullWhenTicketCacheFailed() {
        when(redisService.setStr(anyString(), anyString(), eq(TICKET_EXPIRE_SECONDS))).thenReturn(false);
        assertNull(sessionService.issueTicket(DOC_ID, 1, "报告.docx", "docx", 10L));
    }

    /**
     * 缺少文档标识时拒绝签发
     */
    @Test
    void shouldReturnNullWhenDocIdMissing() {
        assertNull(sessionService.issueTicket(null, 1, "报告.docx", "docx", 10L));
        verify(redisService, never()).setStr(anyString(), anyString(), eq(TICKET_EXPIRE_SECONDS));
    }

    /**
     * 凭证不存在时解析返回空
     */
    @Test
    void shouldReturnNullWhenTicketMissing() {
        when(redisService.getValue(ObjectCacheKey.LOCAL_OFFICE_TICKET + "abc")).thenReturn(null);
        assertNull(sessionService.resolveTicket("abc"));
    }

    /**
     * 凭证内容损坏时解析返回空，避免半截数据被当成有效凭证
     */
    @Test
    void shouldReturnNullWhenTicketBroken() {
        when(redisService.getValue(ObjectCacheKey.LOCAL_OFFICE_TICKET + "abc")).thenReturn("{不是JSON");
        assertNull(sessionService.resolveTicket("abc"));
    }

    /**
     * 解析凭证时滑动续期，保证编辑期间不会中途失效
     */
    @Test
    void shouldRenewTicketOnResolve() {
        LocalOfficeTicket ticket = this.buildTicket("abc");
        String ticketKey = ObjectCacheKey.LOCAL_OFFICE_TICKET + "abc";
        when(redisService.getValue(ticketKey)).thenReturn(JsonUtil.toString(ticket));
        LocalOfficeTicket resolved = sessionService.resolveTicket("abc");
        assertNotNull(resolved);
        assertEquals(DOC_ID, resolved.getDocId());
        verify(redisService).expire(ticketKey, TICKET_EXPIRE_SECONDS);
    }

    /**
     * 释放凭证只删除对应的凭证缓存
     */
    @Test
    void shouldReleaseTicket() {
        sessionService.release("abc");
        verify(redisService).del(ObjectCacheKey.LOCAL_OFFICE_TICKET + "abc");
    }

    /**
     * 空凭证不触发任何缓存操作
     */
    @Test
    void shouldIgnoreBlankRelease() {
        sessionService.release("  ");
        verify(redisService, never()).del(anyString());
    }

    /**
     * 保存成功后把新版本号写回凭证，作为下次保存的冲突基线
     */
    @Test
    void shouldRefreshTicketVersion() {
        LocalOfficeTicket ticket = this.buildTicket("abc");
        String ticketKey = ObjectCacheKey.LOCAL_OFFICE_TICKET + "abc";
        when(redisService.getValue(ticketKey)).thenReturn(JsonUtil.toString(ticket));
        when(redisService.setStr(eq(ticketKey), anyString(), eq(TICKET_EXPIRE_SECONDS))).thenReturn(true);
        sessionService.refreshVersion("abc", 6);
        verify(redisService).setStr(eq(ticketKey), org.mockito.ArgumentMatchers.contains("\"versionNo\":6"),
                eq(TICKET_EXPIRE_SECONDS));
    }

    /**
     * 凭证已失效时不再写回版本，避免给过期会话续命
     */
    @Test
    void shouldNotRefreshMissingTicket() {
        String ticketKey = ObjectCacheKey.LOCAL_OFFICE_TICKET + "abc";
        when(redisService.getValue(ticketKey)).thenReturn(null);
        sessionService.refreshVersion("abc", 6);
        verify(redisService, never()).setStr(anyString(), anyString(), eq(TICKET_EXPIRE_SECONDS));
    }

    /**
     * 初始化普通用户会话，供凭证记录持有者使用
     */
    private void initSession() {
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        session.setAccountType(1);
        SessionHolder.initLocalSession(session);
    }

    /**
     * 构造凭证
     * @param token 凭证
     * @return 凭证对象
     */
    private LocalOfficeTicket buildTicket(String token) {
        LocalOfficeTicket ticket = new LocalOfficeTicket();
        ticket.setToken(token);
        ticket.setDocId(DOC_ID);
        ticket.setUserId(USER_ID);
        ticket.setTenantId(TENANT_ID);
        return ticket;
    }
}
