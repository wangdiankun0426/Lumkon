package com.lumkon.test.kg;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.entity.RelationEdge;
import com.lumkon.common.enums.DegradePointEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.kg.retrieve.KgRetrieve;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.kg.store.KgVectorStore;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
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
 * @since 2026-11-20 11:00:00
 * 知识图谱召回的降级计数与检索span上报测试
 */
public class KgRetrieveTest {
    private KgRetrieve kgRetrieve;
    private KgGraphStore kgGraphStore;
    private ModelFactory modelFactory;
    private KgVectorStore kgVectorStore;
    private RedisService redisService;
    private DegradeMetricsCollector degradeMetricsCollector;
    private ModelTraceRecorder modelTraceRecorder;
    private ChatModel chatModel;

    @BeforeEach
    void setUp() {
        kgRetrieve = new KgRetrieve();
        kgGraphStore = mock(KgGraphStore.class);
        modelFactory = mock(ModelFactory.class);
        kgVectorStore = mock(KgVectorStore.class);
        redisService = mock(RedisService.class);
        degradeMetricsCollector = mock(DegradeMetricsCollector.class);
        modelTraceRecorder = mock(ModelTraceRecorder.class);
        chatModel = mock(ChatModel.class);
        ReflectionTestUtils.setField(kgRetrieve, "kgGraphStore", kgGraphStore);
        ReflectionTestUtils.setField(kgRetrieve, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(kgRetrieve, "kgVectorStore", kgVectorStore);
        ReflectionTestUtils.setField(kgRetrieve, "redisService", redisService);
        ReflectionTestUtils.setField(kgRetrieve, "degradeMetricsCollector", degradeMetricsCollector);
        ReflectionTestUtils.setField(kgRetrieve, "modelTraceRecorder", modelTraceRecorder);
        when(modelFactory.getDefaultNoThinkChatModel()).thenReturn(chatModel);
    }

    /**
     * 验证实体抽取为空时计入回退样本并回退整句检索，融合为空按成功样本收口
     */
    @Test
    void shouldCountExtractFallbackWhenLlmEmpty() {
        when(chatModel.chat(anyString())).thenReturn("[]");
        when(kgVectorStore.semanticSearch(anyString(), any(), anyInt())).thenReturn(new ArrayList<>());
        ResultData<List<String>> result = kgRetrieve.retrieve("你好", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertTrue(result.getData().isEmpty());
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_EXTRACT_FALLBACK, true);
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_SEMANTIC_FALLBACK, false);
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_RETRIEVE_ERROR, false);
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KG), anyLong(), isNull());
    }

    /**
     * 验证语义召回异常时计入回退样本，关键词路径继续扩展子图产出三元组
     */
    @Test
    void shouldCountSemanticFallbackAndKeepKeywordPath() {
        when(chatModel.chat(anyString())).thenReturn("[\"实体A\"]");
        KgEntity entityA = buildEntity(11L, "实体A");
        when(kgGraphStore.queryEntityByName(1L, "实体A")).thenReturn(List.of(entityA));
        when(kgVectorStore.semanticSearch(anyString(), any(), anyInt())).thenThrow(new RuntimeException("elasticsearch down"));
        KgEntity entityB = buildEntity(12L, "实体B");
        RelationEdge edge = buildEdge(11L, 12L, "属于");
        Map<String, Object> subgraph = Map.of("nodes", List.of(entityA, entityB), "edges", List.of(edge));
        when(kgGraphStore.querySubgraph(11L, 2)).thenReturn(subgraph);
        ResultData<List<String>> result = kgRetrieve.retrieve("实体A是什么", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(List.of("实体A -[属于]-> 实体B"), result.getData());
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_EXTRACT_FALLBACK, false);
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_SEMANTIC_FALLBACK, true);
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_RETRIEVE_ERROR, false);
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KG), anyLong(), isNull());
    }

    /**
     * 验证图谱查询异常时计入异常样本，检索span携带错误分类上报
     */
    @Test
    void shouldCountRetrieveErrorOnGraphException() {
        when(chatModel.chat(anyString())).thenReturn("[\"实体A\"]");
        when(kgGraphStore.queryEntityByName(anyLong(), anyString())).thenThrow(new RuntimeException("neo4j down"));
        when(kgVectorStore.semanticSearch(anyString(), any(), anyInt())).thenReturn(new ArrayList<>());
        ResultData<List<String>> result = kgRetrieve.retrieve("实体A是什么", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertTrue(result.getData().isEmpty());
        verify(degradeMetricsCollector).record(DegradePointEnum.KG_RETRIEVE_ERROR, true);
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KG), anyLong(), eq("UNKNOWN"));
    }

    /**
     * 验证缓存命中直接返回并上报检索span，不计入任何执行样本
     */
    @Test
    void shouldRecordSpanButNotSampleOnCacheHit() {
        when(redisService.getValue(anyString())).thenReturn("[\"缓存三元组\"]");
        ResultData<List<String>> result = kgRetrieve.retrieve("实体A是什么", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(List.of("缓存三元组"), result.getData());
        verifyNoInteractions(degradeMetricsCollector);
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KG), anyLong(), isNull());
    }

    /**
     * 验证入参守护不通过时直接返回空结果，不计数也不上报span
     */
    @Test
    void shouldSkipGuardedRetrieve() {
        ResultData<List<String>> result = kgRetrieve.retrieve("", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertTrue(result.getData().isEmpty());
        verifyNoInteractions(degradeMetricsCollector, modelTraceRecorder);
    }

    /**
     * 构造图谱实体
     * @param id 实体id
     * @param name 实体名称
     * @return 实体
     */
    private KgEntity buildEntity(Long id, String name) {
        KgEntity entity = new KgEntity();
        entity.setId(id);
        entity.setName(name);
        return entity;
    }

    /**
     * 构造关系边
     * @param headEntityId 头实体id
     * @param tailEntityId 尾实体id
     * @param relationType 关系类型
     * @return 关系边
     */
    private RelationEdge buildEdge(Long headEntityId, Long tailEntityId, String relationType) {
        RelationEdge edge = new RelationEdge();
        edge.setHeadEntityId(headEntityId);
        edge.setTailEntityId(tailEntityId);
        edge.setRelationType(relationType);
        return edge;
    }
}
