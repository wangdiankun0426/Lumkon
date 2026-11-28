package com.lumkon.test.kg;

import com.lumkon.common.bean.base.SessionSnapshot;
import com.lumkon.common.bean.kg.entity.KgCommunity;
import com.lumkon.common.bean.kg.entity.KgGraph;
import com.lumkon.common.bean.kg.query.KgEntityQuery;
import com.lumkon.common.bean.kg.query.KgRelationQuery;
import com.lumkon.common.bean.kg.result.KgEntityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.kg.result.KgRelationResult;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.KgCommunityStatusEnum;
import com.lumkon.common.utils.SessionContextUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.kg.KgCommunityDao;
import com.lumkon.dao.kg.KgEntityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.kg.KgRelationDao;
import com.lumkon.kg.community.CommunityReportRunner;
import com.lumkon.kg.store.KgCommunityVectorStore;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.llm.model.factory.ModelFactory;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 16:00:00
 * 社区报告异步生成器的分组过滤、容错与状态流转测试
 */
public class KgCommunityReportRunnerTest {
    private CommunityReportRunner communityReportRunner;
    private KgGraphDao kgGraphDao;
    private KgCommunityDao kgCommunityDao;
    private KgEntityDao kgEntityDao;
    private KgRelationDao kgRelationDao;
    private KgGraphStore kgGraphStore;
    private KgCommunityVectorStore kgCommunityVectorStore;
    private ModelFactory modelFactory;
    private RedisService redisService;
    private ChatModel chatModel;

    @BeforeEach
    void setUp() {
        communityReportRunner = new CommunityReportRunner();
        kgGraphDao = mock(KgGraphDao.class);
        kgCommunityDao = mock(KgCommunityDao.class);
        kgEntityDao = mock(KgEntityDao.class);
        kgRelationDao = mock(KgRelationDao.class);
        kgGraphStore = mock(KgGraphStore.class);
        kgCommunityVectorStore = mock(KgCommunityVectorStore.class);
        modelFactory = mock(ModelFactory.class);
        redisService = mock(RedisService.class);
        chatModel = mock(ChatModel.class);
        ReflectionTestUtils.setField(communityReportRunner, "kgGraphDao", kgGraphDao);
        ReflectionTestUtils.setField(communityReportRunner, "kgCommunityDao", kgCommunityDao);
        ReflectionTestUtils.setField(communityReportRunner, "kgEntityDao", kgEntityDao);
        ReflectionTestUtils.setField(communityReportRunner, "kgRelationDao", kgRelationDao);
        ReflectionTestUtils.setField(communityReportRunner, "kgGraphStore", kgGraphStore);
        ReflectionTestUtils.setField(communityReportRunner, "kgCommunityVectorStore", kgCommunityVectorStore);
        ReflectionTestUtils.setField(communityReportRunner, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(communityReportRunner, "redisService", redisService);
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(kgCommunityDao.insertDB(any(KgCommunity.class))).thenReturn(1);
        when(modelFactory.getChatModel(anyLong())).thenReturn(chatModel);
        when(modelFactory.getDefaultNoThinkChatModel()).thenReturn(chatModel);
    }

    /**
     * 验证双实体社区正常生成报告并向量化，单实体社区跳过，状态从生成中流转到已生成并记录时间，结束后释放锁
     */
    @Test
    void shouldGenerateReportsForQualifiedCommunities() {
        Map<Integer, List<Long>> communities = new HashMap<>();
        communities.put(0, List.of(11L, 12L));
        communities.put(1, List.of(13L));
        when(kgGraphStore.findCommunities(1L)).thenReturn(communities);
        List<KgEntityResult> entityList = List.of(
                buildEntity(11L, "实体A", "描述A"),
                buildEntity(12L, "实体B", "描述B"),
                buildEntity(13L, "实体C", null));
        when(kgEntityDao.queryKgEntityList(any(KgEntityQuery.class))).thenReturn(entityList);
        KgRelationResult relation = buildRelation(11L, 12L, "属于");
        when(kgRelationDao.queryKgRelationList(any(KgRelationQuery.class))).thenReturn(List.of(relation));
        ChatResponse chatResponse = buildChatResponse("{\"title\":\"供应链主题\",\"report\":\"综述内容\"}");
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(chatResponse);
        KgGraphResult graph = buildGraph(5L);
        SessionSnapshot snapshot = SessionContextUtil.basic(1L, 101L, 1L);
        communityReportRunner.execute(1L, graph, snapshot);
        ArgumentCaptor<KgCommunity> communityCaptor = ArgumentCaptor.forClass(KgCommunity.class);
        verify(kgCommunityDao).insertDB(communityCaptor.capture());
        KgCommunity saved = communityCaptor.getValue();
        assertEquals(1L, saved.getGraphId());
        assertEquals(0, saved.getCommunityId());
        assertEquals("供应链主题", saved.getTitle());
        assertEquals("综述内容", saved.getReport());
        assertEquals(2, saved.getEntityCount());
        verify(kgCommunityVectorStore).vectorizeCommunity(saved);
        verify(kgCommunityDao).deleteByGraphId(1L, 101L);
        verify(kgCommunityVectorStore).deleteByGraphId(1L);
        verify(modelFactory).getChatModel(5L);
        ArgumentCaptor<KgGraph> statusCaptor = ArgumentCaptor.forClass(KgGraph.class);
        verify(kgGraphDao, atLeastOnce()).updateDBById(statusCaptor.capture());
        List<KgGraph> statusUpdates = statusCaptor.getAllValues();
        KgGraph firstStatus = statusUpdates.get(0);
        assertEquals(KgCommunityStatusEnum.RUNNING.getValue(), firstStatus.getCommunityStatus());
        KgGraph lastStatus = statusUpdates.get(statusUpdates.size() - 1);
        assertEquals(KgCommunityStatusEnum.GENERATED.getValue(), lastStatus.getCommunityStatus());
        assertNotNull(lastStatus.getCommunityDt());
        String lockKey = ObjectCacheKey.KG_COMMUNITY_LOCK + 1L;
        verify(redisService).del(lockKey);
    }

    /**
     * 验证首个社区模型返回非法JSON时跳过不中断，后续社区继续生成，未配抽取模型走默认模型
     */
    @Test
    void shouldSkipParseFailAndContinue() {
        Map<Integer, List<Long>> communities = new HashMap<>();
        communities.put(0, List.of(11L, 12L));
        communities.put(1, List.of(13L, 14L));
        when(kgGraphStore.findCommunities(1L)).thenReturn(communities);
        List<KgEntityResult> entityList = List.of(
                buildEntity(11L, "实体A", null),
                buildEntity(12L, "实体B", null),
                buildEntity(13L, "实体C", null),
                buildEntity(14L, "实体D", null));
        when(kgEntityDao.queryKgEntityList(any(KgEntityQuery.class))).thenReturn(entityList);
        when(kgRelationDao.queryKgRelationList(any(KgRelationQuery.class))).thenReturn(new ArrayList<>());
        ChatResponse badResponse = buildChatResponse("这不是JSON");
        ChatResponse goodResponse = buildChatResponse("{\"title\":\"主题二\",\"report\":\"第二份综述\"}");
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(badResponse, goodResponse);
        KgGraphResult graph = buildGraph(null);
        SessionSnapshot snapshot = SessionContextUtil.basic(1L, 101L, 1L);
        communityReportRunner.execute(1L, graph, snapshot);
        ArgumentCaptor<KgCommunity> communityCaptor = ArgumentCaptor.forClass(KgCommunity.class);
        verify(kgCommunityDao).insertDB(communityCaptor.capture());
        assertEquals("主题二", communityCaptor.getValue().getTitle());
        verify(modelFactory, times(2)).getDefaultNoThinkChatModel();
        ArgumentCaptor<KgGraph> statusCaptor = ArgumentCaptor.forClass(KgGraph.class);
        verify(kgGraphDao, atLeastOnce()).updateDBById(statusCaptor.capture());
        List<KgGraph> statusUpdates = statusCaptor.getAllValues();
        KgGraph lastStatus = statusUpdates.get(statusUpdates.size() - 1);
        assertEquals(KgCommunityStatusEnum.GENERATED.getValue(), lastStatus.getCommunityStatus());
    }

    /**
     * 验证全部社区均为单实体时不调模型不落库，终态置为失败且不记录生成时间
     */
    @Test
    void shouldMarkFailedWhenNoQualifiedCommunity() {
        Map<Integer, List<Long>> communities = new HashMap<>();
        communities.put(0, List.of(11L));
        when(kgGraphStore.findCommunities(1L)).thenReturn(communities);
        when(kgEntityDao.queryKgEntityList(any(KgEntityQuery.class))).thenReturn(new ArrayList<>());
        when(kgRelationDao.queryKgRelationList(any(KgRelationQuery.class))).thenReturn(new ArrayList<>());
        KgGraphResult graph = buildGraph(5L);
        SessionSnapshot snapshot = SessionContextUtil.basic(1L, 101L, 1L);
        communityReportRunner.execute(1L, graph, snapshot);
        verify(kgCommunityDao, never()).insertDB(any(KgCommunity.class));
        verifyNoInteractions(chatModel);
        ArgumentCaptor<KgGraph> statusCaptor = ArgumentCaptor.forClass(KgGraph.class);
        verify(kgGraphDao, atLeastOnce()).updateDBById(statusCaptor.capture());
        List<KgGraph> statusUpdates = statusCaptor.getAllValues();
        KgGraph lastStatus = statusUpdates.get(statusUpdates.size() - 1);
        assertEquals(KgCommunityStatusEnum.FAILED.getValue(), lastStatus.getCommunityStatus());
        assertNull(lastStatus.getCommunityDt());
        String lockKey = ObjectCacheKey.KG_COMMUNITY_LOCK + 1L;
        verify(redisService).del(lockKey);
    }

    /**
     * 验证并发守护，锁被占用时直接跳过，不更新状态不清理数据也不释放他人锁
     */
    @Test
    void shouldSkipWhenLockBusy() {
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(false);
        KgGraphResult graph = buildGraph(5L);
        SessionSnapshot snapshot = SessionContextUtil.basic(1L, 101L, 1L);
        communityReportRunner.execute(1L, graph, snapshot);
        verifyNoInteractions(kgGraphDao, kgCommunityDao, kgGraphStore, kgCommunityVectorStore);
        verify(redisService, never()).del(anyString());
    }

    /**
     * 验证Leiden执行异常时终态置为失败，锁仍被释放
     */
    @Test
    void shouldMarkFailedOnLeidenException() {
        when(kgGraphStore.findCommunities(1L)).thenThrow(new RuntimeException("neo4j down"));
        KgGraphResult graph = buildGraph(5L);
        SessionSnapshot snapshot = SessionContextUtil.basic(1L, 101L, 1L);
        communityReportRunner.execute(1L, graph, snapshot);
        ArgumentCaptor<KgGraph> statusCaptor = ArgumentCaptor.forClass(KgGraph.class);
        verify(kgGraphDao, atLeastOnce()).updateDBById(statusCaptor.capture());
        List<KgGraph> statusUpdates = statusCaptor.getAllValues();
        KgGraph lastStatus = statusUpdates.get(statusUpdates.size() - 1);
        assertEquals(KgCommunityStatusEnum.FAILED.getValue(), lastStatus.getCommunityStatus());
        String lockKey = ObjectCacheKey.KG_COMMUNITY_LOCK + 1L;
        verify(redisService).del(lockKey);
    }

    /**
     * 构造图谱配置
     * @param extractModelId 抽取模型id
     * @return 图谱配置
     */
    private KgGraphResult buildGraph(Long extractModelId) {
        KgGraphResult graph = new KgGraphResult();
        graph.setId(1L);
        graph.setExtractModelId(extractModelId);
        return graph;
    }

    /**
     * 构造图谱实体
     * @param id 实体id
     * @param name 实体名称
     * @param description 实体描述
     * @return 实体
     */
    private KgEntityResult buildEntity(Long id, String name, String description) {
        KgEntityResult entity = new KgEntityResult();
        entity.setId(id);
        entity.setName(name);
        entity.setDescription(description);
        return entity;
    }

    /**
     * 构造图谱关系
     * @param headEntityId 头实体id
     * @param tailEntityId 尾实体id
     * @param relationType 关系类型
     * @return 关系
     */
    private KgRelationResult buildRelation(Long headEntityId, Long tailEntityId, String relationType) {
        KgRelationResult relation = new KgRelationResult();
        relation.setHeadEntityId(headEntityId);
        relation.setTailEntityId(tailEntityId);
        relation.setRelationType(relationType);
        return relation;
    }

    /**
     * 构造模型响应
     * @param text 回复文本
     * @return 模型响应
     */
    private ChatResponse buildChatResponse(String text) {
        ChatResponse chatResponse = mock(ChatResponse.class);
        AiMessage aiMessage = AiMessage.from(text);
        when(chatResponse.aiMessage()).thenReturn(aiMessage);
        return chatResponse;
    }
}