package com.lumkon.test.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.llm.entity.Agent;
import com.lumkon.common.bean.llm.query.AgentQuery;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.vo.AgentVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.service.impl.AgentServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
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
 * @since 2026-11-20 18:00:00
 * 智能体绑定知识库与知识图谱归属校验测试
 */
public class AgentResourceOwnershipTest {
    private AgentServiceImpl agentService;
    private AgentFactory agentFactory;
    private KnowledgeDao knowledgeDao;
    private KgGraphDao kgGraphDao;
    private AgentDao agentDao;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        agentService = new AgentServiceImpl();
        agentFactory = mock(AgentFactory.class);
        knowledgeDao = mock(KnowledgeDao.class);
        kgGraphDao = mock(KgGraphDao.class);
        agentDao = mock(AgentDao.class);
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(agentService, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(agentService, "knowledgeDao", knowledgeDao);
        ReflectionTestUtils.setField(agentService, "kgGraphDao", kgGraphDao);
        ReflectionTestUtils.setField(agentService, "agentDao", agentDao);
        ReflectionTestUtils.setField(agentService, "redisService", redisService);
        when(redisService.getValue(anyString())).thenReturn("100");
        when(redisService.incr(anyString(), eq(100L))).thenReturn(200L);
        when(agentDao.insertDB(any(Agent.class))).thenReturn(1);
        SessionHolder.setCurrentUserId(20L);
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.setCurrentTenantId(103L);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证创建智能体绑定跨租户知识库时按本租户查不到即拒绝且不落库
     */
    @Test
    void shouldRejectCrossTenantKbOnCreate() {
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        agentVO.setKbIds("501");
        when(agentFactory.parseKbIds("501")).thenReturn(List.of(501L));
        when(agentFactory.parseGraphIds(null)).thenReturn(new ArrayList<>());
        when(knowledgeDao.queryKnowledgeList(any(KnowledgeQuery.class))).thenReturn(new ArrayList<>());
        ResultData<Void> result = agentService.createAgent(agentVO);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), result.getCode());
        ArgumentCaptor<KnowledgeQuery> queryCaptor = ArgumentCaptor.forClass(KnowledgeQuery.class);
        verify(knowledgeDao).queryKnowledgeList(queryCaptor.capture());
        KnowledgeQuery actualQuery = queryCaptor.getValue();
        assertEquals(103L, actualQuery.getTenantId());
        assertEquals(List.of(501L), actualQuery.getIds());
        verify(agentDao, never()).insertDB(any(Agent.class));
    }

    /**
     * 验证绑定的知识库仅部分归属本租户时同样拒绝
     */
    @Test
    void shouldRejectPartialKbOwnership() {
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        agentVO.setKbIds("501,502");
        when(agentFactory.parseKbIds("501,502")).thenReturn(List.of(501L, 502L));
        when(agentFactory.parseGraphIds(null)).thenReturn(new ArrayList<>());
        KnowledgeResult knowledgeResult = new KnowledgeResult();
        knowledgeResult.setId(501L);
        when(knowledgeDao.queryKnowledgeList(any(KnowledgeQuery.class))).thenReturn(List.of(knowledgeResult));
        ResultData<Void> result = agentService.createAgent(agentVO);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), result.getCode());
        verify(agentDao, never()).insertDB(any(Agent.class));
    }

    /**
     * 验证创建智能体绑定本租户知识库放行落库
     */
    @Test
    void shouldAllowSameTenantKbOnCreate() {
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        agentVO.setKbIds("501");
        when(agentFactory.parseKbIds("501")).thenReturn(List.of(501L));
        when(agentFactory.parseGraphIds(null)).thenReturn(new ArrayList<>());
        KnowledgeResult knowledgeResult = new KnowledgeResult();
        knowledgeResult.setId(501L);
        when(knowledgeDao.queryKnowledgeList(any(KnowledgeQuery.class))).thenReturn(List.of(knowledgeResult));
        ResultData<Void> result = agentService.createAgent(agentVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<KnowledgeQuery> queryCaptor = ArgumentCaptor.forClass(KnowledgeQuery.class);
        verify(knowledgeDao).queryKnowledgeList(queryCaptor.capture());
        assertEquals(103L, queryCaptor.getValue().getTenantId());
        verify(agentDao).insertDB(any(Agent.class));
    }

    /**
     * 验证站点管理员绑定知识库不被租户收口
     */
    @Test
    void shouldSkipTenantScopeForSysAdmin() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        agentVO.setKbIds("501");
        when(agentFactory.parseKbIds("501")).thenReturn(List.of(501L));
        when(agentFactory.parseGraphIds(null)).thenReturn(new ArrayList<>());
        KnowledgeResult knowledgeResult = new KnowledgeResult();
        knowledgeResult.setId(501L);
        when(knowledgeDao.queryKnowledgeList(any(KnowledgeQuery.class))).thenReturn(List.of(knowledgeResult));
        ResultData<Void> result = agentService.createAgent(agentVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<KnowledgeQuery> queryCaptor = ArgumentCaptor.forClass(KnowledgeQuery.class);
        verify(knowledgeDao).queryKnowledgeList(queryCaptor.capture());
        assertNull(queryCaptor.getValue().getTenantId());
    }

    /**
     * 验证未绑定任何资源时跳过归属校验直接创建
     */
    @Test
    void shouldSkipValidationWhenNoResources() {
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        when(agentFactory.parseKbIds(null)).thenReturn(new ArrayList<>());
        when(agentFactory.parseGraphIds(null)).thenReturn(new ArrayList<>());
        ResultData<Void> result = agentService.createAgent(agentVO);
        assertEquals(ResultData.OK, result.getCode());
        verify(knowledgeDao, never()).queryKnowledgeList(any());
        verify(kgGraphDao, never()).queryKgGraphList(any());
    }

    /**
     * 验证重复知识库id去重后计数一致不误拒
     */
    @Test
    void shouldDeduplicateKbIds() {
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        agentVO.setKbIds("501,501");
        when(agentFactory.parseKbIds("501,501")).thenReturn(List.of(501L, 501L));
        when(agentFactory.parseGraphIds(null)).thenReturn(new ArrayList<>());
        KnowledgeResult knowledgeResult = new KnowledgeResult();
        knowledgeResult.setId(501L);
        when(knowledgeDao.queryKnowledgeList(any(KnowledgeQuery.class))).thenReturn(List.of(knowledgeResult));
        ResultData<Void> result = agentService.createAgent(agentVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<KnowledgeQuery> queryCaptor = ArgumentCaptor.forClass(KnowledgeQuery.class);
        verify(knowledgeDao).queryKnowledgeList(queryCaptor.capture());
        assertEquals(1, queryCaptor.getValue().getIds().size());
    }

    /**
     * 验证修改智能体绑定跨租户知识图谱时拒绝且不进入更新流程
     */
    @Test
    void shouldRejectCrossTenantGraphOnUpdate() {
        AgentVO agentVO = new AgentVO();
        agentVO.setId(10013L);
        agentVO.setGraphIds("601");
        when(agentFactory.parseKbIds(null)).thenReturn(new ArrayList<>());
        when(agentFactory.parseGraphIds("601")).thenReturn(List.of(601L));
        when(kgGraphDao.queryKgGraphList(any(KgGraphQuery.class))).thenReturn(new ArrayList<>());
        ResultData<Void> result = agentService.updateAgent(agentVO);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), result.getCode());
        ArgumentCaptor<KgGraphQuery> queryCaptor = ArgumentCaptor.forClass(KgGraphQuery.class);
        verify(kgGraphDao).queryKgGraphList(queryCaptor.capture());
        KgGraphQuery actualQuery = queryCaptor.getValue();
        assertEquals(103L, actualQuery.getTenantId());
        assertEquals(List.of(601L), actualQuery.getIds());
        verify(agentDao, never()).updateDBById(any(Agent.class));
    }

    /**
     * 验证修改智能体绑定本租户知识图谱放行更新并清理缓存
     */
    @Test
    void shouldAllowSameTenantGraphOnUpdate() {
        AgentVO agentVO = new AgentVO();
        agentVO.setId(10013L);
        agentVO.setGraphIds("601");
        when(agentFactory.parseKbIds(null)).thenReturn(new ArrayList<>());
        when(agentFactory.parseGraphIds("601")).thenReturn(List.of(601L));
        KgGraphResult kgGraphResult = new KgGraphResult();
        kgGraphResult.setId(601L);
        when(kgGraphDao.queryKgGraphList(any(KgGraphQuery.class))).thenReturn(List.of(kgGraphResult));
        AgentResult agentResult = new AgentResult();
        agentResult.setId(10013L);
        when(agentDao.queryAgent(any(AgentQuery.class))).thenReturn(agentResult);
        when(agentDao.updateDBById(any(Agent.class))).thenReturn(1);
        ResultData<Void> result = agentService.updateAgent(agentVO);
        assertEquals(ResultData.OK, result.getCode());
        verify(agentFactory).clearAgentCache(10013L);
    }
}