package com.lumkon.test.chat;

import com.lumkon.chat.service.impl.ChatSpaceServiceImpl;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.chat.entity.ChatSpace;
import com.lumkon.common.bean.chat.result.ChatSpaceResult;
import com.lumkon.common.bean.chat.vo.ChatSpaceVO;
import com.lumkon.common.bean.llm.query.AgentQuery;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ChatSpaceTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.chat.ChatSpaceDao;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.dao.llm.ModelDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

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
 * AI会话收接方归属校验与名称补全租户收口测试
 */
public class ChatSpaceServiceImplTest {
    private ChatSpaceServiceImpl chatSpaceService;
    private ChatSpaceDao chatSpaceDao;
    private ModelDao modelDao;
    private AgentDao agentDao;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        chatSpaceService = new ChatSpaceServiceImpl();
        chatSpaceDao = mock(ChatSpaceDao.class);
        modelDao = mock(ModelDao.class);
        agentDao = mock(AgentDao.class);
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(chatSpaceService, "chatSpaceDao", chatSpaceDao);
        ReflectionTestUtils.setField(chatSpaceService, "modelDao", modelDao);
        ReflectionTestUtils.setField(chatSpaceService, "agentDao", agentDao);
        ReflectionTestUtils.setField(chatSpaceService, "redisService", redisService);
        when(redisService.getValue(anyString())).thenReturn("100");
        when(redisService.incr(anyString(), eq(100L))).thenReturn(200L);
        when(chatSpaceDao.insertDB(any(ChatSpace.class))).thenReturn(1);
        SessionHolder.setCurrentUserId(20L);
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.setCurrentTenantId(103L);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证普通账号创建模型会话时收接方按本租户查询，查不到即拒绝且不落库
     */
    @Test
    void shouldRejectCrossTenantModelReceiver() {
        ChatSpaceVO chatSpaceVO = new ChatSpaceVO();
        chatSpaceVO.setReceiverId(10015L);
        when(modelDao.queryModel(any(ModelQuery.class))).thenReturn(null);
        ResultData<ChatSpace> result = chatSpaceService.createAiChatSpace(chatSpaceVO);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), result.getCode());
        ArgumentCaptor<ModelQuery> queryCaptor = ArgumentCaptor.forClass(ModelQuery.class);
        verify(modelDao).queryModel(queryCaptor.capture());
        ModelQuery actualQuery = queryCaptor.getValue();
        assertEquals(10015L, actualQuery.getId());
        assertEquals(103L, actualQuery.getTenantId());
        verify(chatSpaceDao, never()).insertDB(any(ChatSpace.class));
    }

    /**
     * 验证普通账号创建智能体会话时收接方按本租户查询，查不到即拒绝且不落库
     */
    @Test
    void shouldRejectCrossTenantAgentReceiver() {
        ChatSpaceVO chatSpaceVO = new ChatSpaceVO();
        chatSpaceVO.setReceiverId(10013L);
        when(agentDao.queryAgent(any(AgentQuery.class))).thenReturn(null);
        ResultData<ChatSpace> result = chatSpaceService.createAiChatSpace(chatSpaceVO);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), result.getCode());
        ArgumentCaptor<AgentQuery> queryCaptor = ArgumentCaptor.forClass(AgentQuery.class);
        verify(agentDao).queryAgent(queryCaptor.capture());
        AgentQuery actualQuery = queryCaptor.getValue();
        assertEquals(10013L, actualQuery.getId());
        assertEquals(103L, actualQuery.getTenantId());
        verify(chatSpaceDao, never()).insertDB(any(ChatSpace.class));
    }

    /**
     * 验证本租户模型收接方放行创建模型会话
     */
    @Test
    void shouldAllowSameTenantModelReceiver() {
        ChatSpaceVO chatSpaceVO = new ChatSpaceVO();
        chatSpaceVO.setReceiverId(10015L);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(10015L);
        when(modelDao.queryModel(any(ModelQuery.class))).thenReturn(modelResult);
        ResultData<ChatSpace> result = chatSpaceService.createAiChatSpace(chatSpaceVO);
        assertEquals(ResultData.OK, result.getCode());
        ChatSpace chatSpace = result.getData();
        assertEquals(205L, chatSpace.getSpaceId());
        assertEquals(20L, chatSpace.getSenderId());
        assertEquals(10015L, chatSpace.getReceiverId());
        assertEquals(ChatSpaceTypeEnum.MODEL.getValue(), chatSpace.getSpaceType());
    }

    /**
     * 验证本租户智能体收接方放行创建智能体会话
     */
    @Test
    void shouldAllowSameTenantAgentReceiver() {
        ChatSpaceVO chatSpaceVO = new ChatSpaceVO();
        chatSpaceVO.setReceiverId(10013L);
        AgentResult agentResult = new AgentResult();
        agentResult.setId(10013L);
        when(agentDao.queryAgent(any(AgentQuery.class))).thenReturn(agentResult);
        ResultData<ChatSpace> result = chatSpaceService.createAiChatSpace(chatSpaceVO);
        assertEquals(ResultData.OK, result.getCode());
        ChatSpace chatSpace = result.getData();
        assertEquals(10013L, chatSpace.getReceiverId());
        assertEquals(ChatSpaceTypeEnum.AGENT.getValue(), chatSpace.getSpaceType());
    }

    /**
     * 验证站点管理员创建AI会话不被租户收口
     */
    @Test
    void shouldSkipTenantScopeForSysAdmin() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ChatSpaceVO chatSpaceVO = new ChatSpaceVO();
        chatSpaceVO.setReceiverId(10015L);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(10015L);
        when(modelDao.queryModel(any(ModelQuery.class))).thenReturn(modelResult);
        ResultData<ChatSpace> result = chatSpaceService.createAiChatSpace(chatSpaceVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<ModelQuery> queryCaptor = ArgumentCaptor.forClass(ModelQuery.class);
        verify(modelDao).queryModel(queryCaptor.capture());
        assertNull(queryCaptor.getValue().getTenantId());
    }

    /**
     * 验证用户类型收接方不允许创建AI会话
     */
    @Test
    void shouldRejectInvalidReceiverType() {
        ChatSpaceVO chatSpaceVO = new ChatSpaceVO();
        chatSpaceVO.setReceiverId(10001L);
        ResultData<ChatSpace> result = chatSpaceService.createAiChatSpace(chatSpaceVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), result.getCode());
        verify(modelDao, never()).queryModel(any());
        verify(agentDao, never()).queryAgent(any());
    }

    /**
     * 验证普通账号名称补全两批查询均按本租户收口且名称映射正确
     */
    @Test
    void shouldScopeTenantForReceiverNameMap() {
        ChatSpaceResult modelSpace = new ChatSpaceResult();
        modelSpace.setReceiverId(10015L);
        ChatSpaceResult agentSpace = new ChatSpaceResult();
        agentSpace.setReceiverId(10013L);
        List<ChatSpaceResult> list = List.of(modelSpace, agentSpace);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(10015L);
        modelResult.setName("测试模型");
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(List.of(modelResult));
        AgentResult agentResult = new AgentResult();
        agentResult.setId(10013L);
        agentResult.setName("测试智能体");
        when(agentDao.queryAgentList(any(AgentQuery.class))).thenReturn(List.of(agentResult));
        Map<Long, String> nameMap = ReflectionTestUtils.invokeMethod(chatSpaceService, "queryReceiverNameMap", list);
        assertEquals("测试模型", nameMap.get(10015L));
        assertEquals("测试智能体", nameMap.get(10013L));
        ArgumentCaptor<ModelQuery> modelCaptor = ArgumentCaptor.forClass(ModelQuery.class);
        verify(modelDao).queryModelList(modelCaptor.capture());
        assertEquals(103L, modelCaptor.getValue().getTenantId());
        ArgumentCaptor<AgentQuery> agentCaptor = ArgumentCaptor.forClass(AgentQuery.class);
        verify(agentDao).queryAgentList(agentCaptor.capture());
        assertEquals(103L, agentCaptor.getValue().getTenantId());
    }

    /**
     * 验证站点管理员名称补全不被租户收口
     */
    @Test
    void shouldNotScopeNameMapForSysAdmin() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ChatSpaceResult modelSpace = new ChatSpaceResult();
        modelSpace.setReceiverId(10015L);
        List<ChatSpaceResult> list = List.of(modelSpace);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(10015L);
        modelResult.setName("测试模型");
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(List.of(modelResult));
        Map<Long, String> nameMap = ReflectionTestUtils.invokeMethod(chatSpaceService, "queryReceiverNameMap", list);
        assertEquals("测试模型", nameMap.get(10015L));
        ArgumentCaptor<ModelQuery> modelCaptor = ArgumentCaptor.forClass(ModelQuery.class);
        verify(modelDao).queryModelList(modelCaptor.capture());
        assertNull(modelCaptor.getValue().getTenantId());
    }
}