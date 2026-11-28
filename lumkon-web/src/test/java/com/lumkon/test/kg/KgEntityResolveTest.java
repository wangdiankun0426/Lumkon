package com.lumkon.test.kg;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.query.KgEntityQuery;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgEntityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.kg.KgEntityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.kg.KgRelationDao;
import com.lumkon.kg.service.impl.KgEntityServiceImpl;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.kg.store.KgVectorStore;
import com.lumkon.llm.model.factory.ModelFactory;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
 * @since 2026-11-21 10:00:00
 * 图谱LLM实体消解测试
 */
public class KgEntityResolveTest {
    private static final Long GRAPH_ID = 10016L;
    private KgEntityServiceImpl kgEntityService;
    private KgEntityDao kgEntityDao;
    private KgRelationDao kgRelationDao;
    private KgGraphDao kgGraphDao;
    private KgGraphStore kgGraphStore;
    private KgVectorStore kgVectorStore;
    private ModelFactory modelFactory;
    private ChatModel chatModel;

    @BeforeEach
    void setUp() {
        kgEntityService = new KgEntityServiceImpl();
        kgEntityDao = mock(KgEntityDao.class);
        kgRelationDao = mock(KgRelationDao.class);
        kgGraphDao = mock(KgGraphDao.class);
        kgGraphStore = mock(KgGraphStore.class);
        kgVectorStore = mock(KgVectorStore.class);
        modelFactory = mock(ModelFactory.class);
        chatModel = mock(ChatModel.class);
        ReflectionTestUtils.setField(kgEntityService, "kgEntityDao", kgEntityDao);
        ReflectionTestUtils.setField(kgEntityService, "kgRelationDao", kgRelationDao);
        ReflectionTestUtils.setField(kgEntityService, "kgGraphDao", kgGraphDao);
        ReflectionTestUtils.setField(kgEntityService, "kgGraphStore", kgGraphStore);
        ReflectionTestUtils.setField(kgEntityService, "kgVectorStore", kgVectorStore);
        ReflectionTestUtils.setField(kgEntityService, "modelFactory", modelFactory);
        when(modelFactory.getDefaultNoThinkChatModel()).thenReturn(chatModel);
        Session session = new Session();
        session.setUserId(101L);
        session.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证模型判定同义组后直接执行合并，关系引用迁移旧实体软删双存储清理，报告计数正确且请求temperature=0
     */
    @Test
    void shouldResolveAndMergeSynonyms() {
        this.stubGraphAndEntities();
        String response = "[{\"main\":\"北京大学\",\"merged\":[\"北大\"],\"reason\":\"简称\"}]";
        this.stubChatResponse(response);
        ResultData<Map<String, Object>> result = kgEntityService.resolveKgEntity(GRAPH_ID);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(GRAPH_ID, result.getObjId());
        Map<String, Object> report = result.getData();
        assertEquals(1, report.get("groupCount"));
        assertEquals(1, report.get("mergedCount"));
        List<?> details = (List<?>) report.get("details");
        assertEquals(1, details.size());
        verify(kgRelationDao).updateHeadEntityId(2L, 1L);
        verify(kgRelationDao).updateTailEntityId(2L, 1L);
        verify(kgEntityDao).updateDBById(any(KgEntity.class));
        verify(kgGraphStore).migrateRelations(1L, 2L);
        verify(kgVectorStore).deleteEntityVector(2L);
        ArgumentCaptor<ChatRequest> captor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(chatModel).chat(captor.capture());
        ChatRequest request = captor.getValue();
        Double temperature = request.parameters().temperature();
        assertEquals(0.0, temperature.doubleValue());
    }

    /**
     * 验证合并组名称未命中本批实体时整组跳过，不触发任何合并动作
     */
    @Test
    void shouldSkipGroupWithUnknownName() {
        this.stubGraphAndEntities();
        String response = "[{\"main\":\"不存在实体\",\"merged\":[\"北大\"],\"reason\":\"幻觉\"}]";
        this.stubChatResponse(response);
        ResultData<Map<String, Object>> result = kgEntityService.resolveKgEntity(GRAPH_ID);
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> report = result.getData();
        assertEquals(0, report.get("groupCount"));
        assertEquals(0, report.get("mergedCount"));
        verify(kgRelationDao, never()).updateHeadEntityId(anyLong(), anyLong());
    }

    /**
     * 验证merged含主实体自身与重复名称时去重排除，只合并一次真实别名
     */
    @Test
    void shouldDedupMergedNamesAndExcludeMain() {
        this.stubGraphAndEntities();
        String response = "[{\"main\":\"北京大学\",\"merged\":[\"北京大学\",\"北大\",\"北大\"],\"reason\":\"简称\"}]";
        this.stubChatResponse(response);
        ResultData<Map<String, Object>> result = kgEntityService.resolveKgEntity(GRAPH_ID);
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> report = result.getData();
        assertEquals(1, report.get("mergedCount"));
        verify(kgRelationDao).updateHeadEntityId(2L, 1L);
        verify(kgVectorStore).deleteEntityVector(2L);
    }

    /**
     * 验证模型回复非法JSON时消解安全返回空报告，不触发合并
     */
    @Test
    void shouldReturnEmptyReportForInvalidResponse() {
        this.stubGraphAndEntities();
        this.stubChatResponse("不是JSON");
        ResultData<Map<String, Object>> result = kgEntityService.resolveKgEntity(GRAPH_ID);
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> report = result.getData();
        assertEquals(0, report.get("groupCount"));
        assertEquals(0, report.get("mergedCount"));
        verify(kgRelationDao, never()).updateHeadEntityId(anyLong(), anyLong());
    }

    /**
     * 验证实体不足两个时直接返回空报告，不调用模型
     */
    @Test
    void shouldReturnEmptyReportWhenFewEntities() {
        KgGraphResult graphResult = new KgGraphResult();
        graphResult.setId(GRAPH_ID);
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        List<KgEntityResult> entityList = new ArrayList<>();
        KgEntityResult single = this.buildEntity(1L, "北京大学");
        entityList.add(single);
        when(kgEntityDao.queryKgEntityList(any(KgEntityQuery.class))).thenReturn(entityList);
        ResultData<Map<String, Object>> result = kgEntityService.resolveKgEntity(GRAPH_ID);
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> report = result.getData();
        assertEquals(0, report.get("groupCount"));
        assertEquals(0, report.get("mergedCount"));
        verify(modelFactory, never()).getDefaultNoThinkChatModel();
    }

    /**
     * 验证缺少图谱id返回参数错误，图谱不存在返回图谱不存在错误
     */
    @Test
    void shouldGuardParamAndGraphExistence() {
        ResultData<Map<String, Object>> blankResult = kgEntityService.resolveKgEntity(null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), blankResult.getCode());
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(null);
        ResultData<Map<String, Object>> missingResult = kgEntityService.resolveKgEntity(GRAPH_ID);
        assertEquals(ErrorCodeEnum.KG_GRAPH_NOT_EXIST.getValue(), missingResult.getCode());
    }

    /**
     * 打桩图谱与三个同类型实体，单条查询按id返回对应实体供合并链路使用
     */
    private void stubGraphAndEntities() {
        KgGraphResult graphResult = new KgGraphResult();
        graphResult.setId(GRAPH_ID);
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        List<KgEntityResult> entityList = new ArrayList<>();
        KgEntityResult main = this.buildEntity(1L, "北京大学");
        KgEntityResult alias = this.buildEntity(2L, "北大");
        KgEntityResult other = this.buildEntity(3L, "清华大学");
        entityList.add(main);
        entityList.add(alias);
        entityList.add(other);
        when(kgEntityDao.queryKgEntityList(any(KgEntityQuery.class))).thenReturn(entityList);
        Map<Long, KgEntityResult> entityById = new HashMap<>();
        entityById.put(1L, main);
        entityById.put(2L, alias);
        entityById.put(3L, other);
        when(kgEntityDao.queryKgEntity(any(KgEntityQuery.class))).thenAnswer(invocation -> {
            KgEntityQuery query = invocation.getArgument(0);
            return entityById.get(query.getId());
        });
    }

    /**
     * 打桩模型回复文本
     * @param response 模型回复
     */
    private void stubChatResponse(String response) {
        AiMessage aiMessage = AiMessage.from(response);
        ChatResponse chatResponse = ChatResponse.builder().aiMessage(aiMessage).build();
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(chatResponse);
    }

    /**
     * 构造图谱下的正常实体
     * @param id 实体 id
     * @param name 实体名称
     * @return 实体结果
     */
    private KgEntityResult buildEntity(Long id, String name) {
        KgEntityResult entity = new KgEntityResult();
        entity.setId(id);
        entity.setName(name);
        entity.setType("组织");
        entity.setGraphId(GRAPH_ID);
        return entity;
    }
}
