package com.lumkon.test.llm;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.query.LlmTraceQuery;
import com.lumkon.common.bean.llm.result.LlmTraceResult;
import com.lumkon.common.bean.llm.result.LlmTraceSpanResult;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.llm.LlmTraceDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.llm.service.impl.LlmTraceServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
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
 * @since 2026-11-19 17:00:00
 * LLM调用链路查询服务的参数守护与租户口径测试
 */
public class LlmTraceServiceImplTest {
    private LlmTraceServiceImpl llmTraceService;
    private LlmTraceDao llmTraceDao;
    private UserDao userDao;

    @BeforeEach
    void setUp() {
        llmTraceService = new LlmTraceServiceImpl();
        llmTraceDao = mock(LlmTraceDao.class);
        userDao = mock(UserDao.class);
        ReflectionTestUtils.setField(llmTraceService, "llmTraceDao", llmTraceDao);
        ReflectionTestUtils.setField(llmTraceService, "userDao", userDao);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证span明细查询缺少链路追踪id时直接返回无效参数，不触达DAO
     */
    @Test
    void shouldRejectBlankTraceId() {
        ResultData<List<LlmTraceSpanResult>> nullResult = llmTraceService.queryTraceSpanList(null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), nullResult.getCode());
        LlmTraceQuery query = new LlmTraceQuery();
        ResultData<List<LlmTraceSpanResult>> blankResult = llmTraceService.queryTraceSpanList(query);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), blankResult.getCode());
        verify(llmTraceDao, never()).queryTraceSpanList(any());
    }

    /**
     * 验证普通账号查询span明细强制按当前会话租户过滤，并补充类型名称与场景名称
     */
    @Test
    void shouldScopeTenantForCommonAccount() {
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.setCurrentTenantId(103L);
        LlmTraceSpanResult span = new LlmTraceSpanResult();
        span.setSpanType(1);
        span.setScene("AGENT_CHAT");
        List<LlmTraceSpanResult> spanList = List.of(span);
        when(llmTraceDao.queryTraceSpanList(any())).thenReturn(spanList);
        LlmTraceQuery query = new LlmTraceQuery();
        query.setTraceId("trace1");
        ResultData<List<LlmTraceSpanResult>> result = llmTraceService.queryTraceSpanList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(103L, query.getTenantId());
        LlmTraceSpanResult supplied = result.getData().get(0);
        assertEquals("模型调用", supplied.getSpanTypeName());
        assertEquals("智能体对话", supplied.getSceneName());
    }

    /**
     * 验证站点管理员查询span明细不强制租户过滤，跨租户排查保留全量口径
     */
    @Test
    void shouldKeepTenantForSysAdmin() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        when(llmTraceDao.queryTraceSpanList(any())).thenReturn(new ArrayList<>());
        LlmTraceQuery query = new LlmTraceQuery();
        query.setTraceId("trace1");
        ResultData<List<LlmTraceSpanResult>> result = llmTraceService.queryTraceSpanList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertNull(query.getTenantId());
    }

    /**
     * 验证聚合列表强制租户口径并补充使用人名称，系统租户展示为系统且场景编码转名称
     */
    @Test
    void shouldSupplyUserNameAndSceneName() {
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.setCurrentTenantId(103L);
        LlmTraceResult tenantRow = new LlmTraceResult();
        tenantRow.setUserId(201L);
        tenantRow.setTenantId(103L);
        tenantRow.setScenes("AGENT_CHAT,CHAT");
        LlmTraceResult systemRow = new LlmTraceResult();
        systemRow.setUserId(101L);
        systemRow.setTenantId(0L);
        List<LlmTraceResult> traceList = List.of(tenantRow, systemRow);
        when(llmTraceDao.queryTraceCount(any())).thenReturn(2);
        when(llmTraceDao.queryTraceList(any())).thenReturn(traceList);
        UserResult user = new UserResult();
        user.setId(201L);
        user.setName("张三");
        List<UserResult> userList = List.of(user);
        when(userDao.queryUserList(any())).thenReturn(userList);
        LlmTraceQuery query = new LlmTraceQuery();
        ResultData<PageResult<LlmTraceResult>> result = llmTraceService.pageTraceList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(103L, query.getTenantId());
        PageResult<LlmTraceResult> pageResult = result.getData();
        assertEquals(2, pageResult.getTotal());
        List<LlmTraceResult> rows = pageResult.getRows();
        assertEquals("张三", rows.get(0).getUserName());
        assertEquals("智能体对话,模型对话", rows.get(0).getSceneName());
        assertEquals("系统", rows.get(1).getUserName());
        assertNull(rows.get(1).getSceneName());
    }
}