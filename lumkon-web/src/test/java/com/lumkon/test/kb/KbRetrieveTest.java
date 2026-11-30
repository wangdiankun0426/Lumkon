package com.lumkon.test.kb;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.llm.result.RetrieveResult;
import com.lumkon.common.enums.DegradePointEnum;
import com.lumkon.kb.retrieve.KbRetrieve;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.scoring.ScoringModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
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
 * @since 2026-11-20 11:00:00
 * 知识库召回的降级计数与检索span上报测试
 */
public class KbRetrieveTest {
    private KbRetrieve kbRetrieve;
    private ModelFactory modelFactory;
    private ElasticsearchClient client;
    private DegradeMetricsCollector degradeMetricsCollector;
    private ModelTraceRecorder modelTraceRecorder;
    private EmbeddingModel embeddingModel;

    @BeforeEach
    void setUp() {
        kbRetrieve = new KbRetrieve();
        modelFactory = mock(ModelFactory.class);
        client = mock(ElasticsearchClient.class);
        degradeMetricsCollector = mock(DegradeMetricsCollector.class);
        modelTraceRecorder = mock(ModelTraceRecorder.class);
        embeddingModel = mock(EmbeddingModel.class);
        ReflectionTestUtils.setField(kbRetrieve, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(kbRetrieve, "client", client);
        ReflectionTestUtils.setField(kbRetrieve, "degradeMetricsCollector", degradeMetricsCollector);
        ReflectionTestUtils.setField(kbRetrieve, "modelTraceRecorder", modelTraceRecorder);
    }

    /**
     * 验证QA命中计入降级样本并短路返回，不再执行向量检索，检索span按成功上报
     */
    @Test
    void shouldCountQaHitAndShortCircuit() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        stubEmbedding();
        Map<String, Object> source = Map.of("answer", "标准答案", "docId", 9L);
        Hit<Map> hit = buildHit("1", source);
        SearchResponse<Map> qaResponse = buildResponse(List.of(hit));
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(qaResponse);
        RetrieveResult result = kbRetrieve.retrieve("问题", List.of(1L), knowledge);
        assertEquals(List.of("标准答案"), result.getContents());
        assertEquals(List.of(9L), result.getReferences());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_QA_ERROR, false);
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_QA_HIT, true);
        verify(client, times(1)).search(any(SearchRequest.class), eq(Map.class));
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KB), anyLong(), isNull());
    }

    /**
     * 验证QA检索与向量检索接连异常时各自计入降级样本，整体仍返回空结果且span成功
     */
    @Test
    void shouldCountQaErrorAndVectorError() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        stubEmbedding();
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenThrow(new RuntimeException("elasticsearch down"));
        RetrieveResult result = kbRetrieve.retrieve("问题", List.of(1L), knowledge);
        assertTrue(result.getContents().isEmpty());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_QA_ERROR, true);
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_QA_HIT, false);
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_VECTOR_ERROR, true);
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KB), anyLong(), isNull());
    }

    /**
     * 验证重排模型异常时计入回退样本并保持原始顺序
     */
    @Test
    void shouldCountRerankFallbackOnError() {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRerankModelId(9L);
        RetrieveResult result = buildVectorResult();
        ScoringModel scoringModel = mock(ScoringModel.class);
        when(modelFactory.getRerankModel(9L)).thenReturn(scoringModel);
        when(scoringModel.scoreAll(anyList(), anyString())).thenThrow(new RuntimeException("rerank down"));
        RetrieveResult reranked = ReflectionTestUtils.invokeMethod(kbRetrieve, "rerankResult", "问题", result, knowledge);
        assertEquals(List.of("a", "b"), reranked.getContents());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_RERANK_FALLBACK, true);
    }

    /**
     * 验证重排返回分数条数不匹配时计入回退样本并保持原始顺序
     */
    @Test
    void shouldCountRerankFallbackOnInvalidScores() {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRerankModelId(9L);
        RetrieveResult result = buildVectorResult();
        ScoringModel scoringModel = mock(ScoringModel.class);
        when(modelFactory.getRerankModel(9L)).thenReturn(scoringModel);
        Response<List<Double>> scoreResponse = Response.from(List.of(0.5));
        when(scoringModel.scoreAll(anyList(), anyString())).thenReturn(scoreResponse);
        RetrieveResult reranked = ReflectionTestUtils.invokeMethod(kbRetrieve, "rerankResult", "问题", result, knowledge);
        assertEquals(List.of("a", "b"), reranked.getContents());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_RERANK_FALLBACK, true);
    }

    /**
     * 验证重排模型解析为空时计入回退样本
     */
    @Test
    void shouldCountRerankFallbackWhenModelMissing() {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRerankModelId(9L);
        RetrieveResult result = buildVectorResult();
        when(modelFactory.getRerankModel(9L)).thenReturn(null);
        RetrieveResult reranked = ReflectionTestUtils.invokeMethod(kbRetrieve, "rerankResult", "问题", result, knowledge);
        assertEquals(List.of("a", "b"), reranked.getContents());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_RERANK_FALLBACK, true);
    }

    /**
     * 验证重排成功按分数降序重排并计入成功样本
     */
    @Test
    void shouldCountRerankSuccess() {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRerankModelId(9L);
        RetrieveResult result = buildVectorResult();
        ScoringModel scoringModel = mock(ScoringModel.class);
        when(modelFactory.getRerankModel(9L)).thenReturn(scoringModel);
        Response<List<Double>> scoreResponse = Response.from(List.of(0.1, 0.9));
        when(scoringModel.scoreAll(anyList(), anyString())).thenReturn(scoreResponse);
        RetrieveResult reranked = ReflectionTestUtils.invokeMethod(kbRetrieve, "rerankResult", "问题", result, knowledge);
        assertEquals(List.of("b", "a"), reranked.getContents());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_RERANK_FALLBACK, false);
    }

    /**
     * 验证未配置重排模型或候选不足两条时不计入重排样本
     */
    @Test
    void shouldSkipRerankSampleWhenNotConfigured() {
        KnowledgeResult knowledge = buildKnowledge();
        RetrieveResult result = buildVectorResult();
        ReflectionTestUtils.invokeMethod(kbRetrieve, "rerankResult", "问题", result, knowledge);
        knowledge.setRerankModelId(9L);
        RetrieveResult singleResult = new RetrieveResult();
        singleResult.setContents(new ArrayList<>(List.of("a")));
        ReflectionTestUtils.invokeMethod(kbRetrieve, "rerankResult", "问题", singleResult, knowledge);
        verify(degradeMetricsCollector, never()).record(eq(DegradePointEnum.KB_RERANK_FALLBACK), anyBoolean());
    }

    /**
     * 验证召回主流程抛出未预期异常时检索span携带错误分类上报
     */
    @Test
    void shouldRecordSpanWithErrorTypeOnUnexpectedException() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        stubEmbedding();
        SearchResponse<Map> emptyResponse = buildResponse(new ArrayList<>());
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(emptyResponse);
        doThrow(new RuntimeException("collector down")).when(degradeMetricsCollector)
                .record(eq(DegradePointEnum.KB_QA_HIT), anyBoolean());
        assertThrows(RuntimeException.class, () -> kbRetrieve.retrieve("问题", List.of(1L), knowledge));
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KB), anyLong(), eq("UNKNOWN"));
    }

    /**
     * 验证入参守护不通过时直接返回空结果，不计数也不上报span
     */
    @Test
    void shouldSkipGuardedRetrieve() {
        KnowledgeResult knowledge = buildKnowledge();
        RetrieveResult result = kbRetrieve.retrieve("", List.of(1L), knowledge);
        assertTrue(result.getContents().isEmpty());
        verifyNoInteractions(degradeMetricsCollector, modelTraceRecorder);
    }

    /**
     * 验证评估排名在QA命中时按命中序返回文档id，只执行一次QA检索且不上报生产监控点位
     */
    @Test
    void shouldReturnQaHitOrderForDocRanking() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        stubEmbedding();
        Hit<Map> first = buildHit("1", Map.of("answer", "答案一", "docId", 9L));
        Hit<Map> second = buildHit("2", Map.of("answer", "答案二", "docId", 7L));
        SearchResponse<Map> qaResponse = buildResponse(List.of(first, second));
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(qaResponse);
        List<Long> ranking = kbRetrieve.retrieveDocRanking("问题", List.of(1L), knowledge);
        assertEquals(List.of(9L, 7L), ranking);
        verify(client, times(1)).search(any(SearchRequest.class), eq(Map.class));
        verify(degradeMetricsCollector, never()).record(eq(DegradePointEnum.KB_QA_HIT), anyBoolean());
        verifyNoInteractions(modelTraceRecorder);
    }

    /**
     * 验证评估排名按RRF分数降序排列，同文档多父块去重保留首次出现并按topK截断
     * bm25命中s1父块101文档9与s2父块102文档7，knn命中s2与s3父块103文档9，
     * s2双路命中分数最高排第一，文档序应为7、9且截断到2条
     */
    @Test
    void shouldRankDocsByRrfWithDedupAndTruncate() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRetrieveTopK(2);
        stubEmbedding();
        SearchResponse<Map> qaEmpty = buildResponse(new ArrayList<>());
        Hit<Map> bm25First = buildHit("s1", Map.of("chunkId", 101L, "docId", 9L));
        Hit<Map> bm25Second = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        SearchResponse<Map> bm25Response = buildResponse(List.of(bm25First, bm25Second));
        Hit<Map> knnFirst = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        Hit<Map> knnSecond = buildHit("s3", Map.of("chunkId", 103L, "docId", 9L));
        SearchResponse<Map> knnResponse = buildResponse(List.of(knnFirst, knnSecond));
        SearchResponse<Map> chunkResponse = buildChunkRows();
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(qaEmpty, bm25Response, knnResponse, chunkResponse);
        List<Long> ranking = kbRetrieve.retrieveDocRanking("问题", List.of(1L), knowledge);
        assertEquals(List.of(7L, 9L), ranking);
        verify(client, times(4)).search(any(SearchRequest.class), eq(Map.class));
    }

    /**
     * 验证评估排名配置重排模型时按分数降序重排父块行再去重文档
     * RRF父块序为102文档7、101文档9、103文档9，重排分数0.1、0.9、0.2使文档9升至首位
     */
    @Test
    void shouldRerankDocRankingByScores() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRerankModelId(9L);
        stubEmbedding();
        SearchResponse<Map> qaEmpty = buildResponse(new ArrayList<>());
        Hit<Map> bm25First = buildHit("s1", Map.of("chunkId", 101L, "docId", 9L));
        Hit<Map> bm25Second = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        SearchResponse<Map> bm25Response = buildResponse(List.of(bm25First, bm25Second));
        Hit<Map> knnFirst = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        Hit<Map> knnSecond = buildHit("s3", Map.of("chunkId", 103L, "docId", 9L));
        SearchResponse<Map> knnResponse = buildResponse(List.of(knnFirst, knnSecond));
        SearchResponse<Map> chunkResponse = buildChunkRows();
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(qaEmpty, bm25Response, knnResponse, chunkResponse);
        ScoringModel scoringModel = mock(ScoringModel.class);
        when(modelFactory.getRerankModel(9L)).thenReturn(scoringModel);
        Response<List<Double>> scoreResponse = Response.from(List.of(0.1, 0.9, 0.2));
        when(scoringModel.scoreAll(anyList(), anyString())).thenReturn(scoreResponse);
        List<Long> ranking = kbRetrieve.retrieveDocRanking("问题", List.of(1L), knowledge);
        assertEquals(List.of(9L, 7L), ranking);
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_RERANK_FALLBACK, false);
    }

    /**
     * 验证评估排名的重排模型异常时回退RRF原始文档序并计入回退样本
     */
    @Test
    void shouldFallbackDocRankingOnRerankError() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        knowledge.setRerankModelId(9L);
        stubEmbedding();
        SearchResponse<Map> qaEmpty = buildResponse(new ArrayList<>());
        Hit<Map> bm25First = buildHit("s1", Map.of("chunkId", 101L, "docId", 9L));
        Hit<Map> bm25Second = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        SearchResponse<Map> bm25Response = buildResponse(List.of(bm25First, bm25Second));
        Hit<Map> knnFirst = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        Hit<Map> knnSecond = buildHit("s3", Map.of("chunkId", 103L, "docId", 9L));
        SearchResponse<Map> knnResponse = buildResponse(List.of(knnFirst, knnSecond));
        SearchResponse<Map> chunkResponse = buildChunkRows();
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(qaEmpty, bm25Response, knnResponse, chunkResponse);
        ScoringModel scoringModel = mock(ScoringModel.class);
        when(modelFactory.getRerankModel(9L)).thenReturn(scoringModel);
        when(scoringModel.scoreAll(anyList(), anyString())).thenThrow(new RuntimeException("rerank down"));
        List<Long> ranking = kbRetrieve.retrieveDocRanking("问题", List.of(1L), knowledge);
        assertEquals(List.of(7L, 9L), ranking);
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_RERANK_FALLBACK, true);
    }

    /**
     * 验证评估排名入参守护不通过时返回空列表，不触达ES与模型也不上报监控
     */
    @Test
    void shouldSkipGuardedDocRanking() {
        KnowledgeResult knowledge = buildKnowledge();
        List<Long> ranking = kbRetrieve.retrieveDocRanking("", List.of(1L), knowledge);
        assertTrue(ranking.isEmpty());
        verifyNoInteractions(client, modelFactory, degradeMetricsCollector, modelTraceRecorder);
    }

    /**
     * 验证生产向量召回抽取混合排名方法后语义不变，父块文本按文档合并、参考文档按RRF排名有序
     */
    @Test
    void shouldKeepVectorRetrieveSemanticsAfterRefactor() throws Exception {
        KnowledgeResult knowledge = buildKnowledge();
        stubEmbedding();
        SearchResponse<Map> qaEmpty = buildResponse(new ArrayList<>());
        Hit<Map> bm25First = buildHit("s1", Map.of("chunkId", 101L, "docId", 9L));
        Hit<Map> bm25Second = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        SearchResponse<Map> bm25Response = buildResponse(List.of(bm25First, bm25Second));
        Hit<Map> knnFirst = buildHit("s2", Map.of("chunkId", 102L, "docId", 7L));
        SearchResponse<Map> knnResponse = buildResponse(List.of(knnFirst));
        Hit<Map> row101 = buildHit("101", Map.of("id", 101L, "docId", 9L, "chunkIndex", 0, "content", "甲"));
        Hit<Map> row102 = buildHit("102", Map.of("id", 102L, "docId", 7L, "chunkIndex", 0, "content", "乙"));
        SearchResponse<Map> chunkResponse = buildResponse(List.of(row102, row101));
        when(client.search(any(SearchRequest.class), eq(Map.class))).thenReturn(qaEmpty, bm25Response, knnResponse, chunkResponse);
        RetrieveResult result = kbRetrieve.retrieve("问题", List.of(1L), knowledge);
        assertEquals(List.of("乙", "甲"), result.getContents());
        assertEquals(List.of(7L, 9L), result.getReferences());
        verify(degradeMetricsCollector).record(DegradePointEnum.KB_VECTOR_ERROR, false);
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_KB), anyLong(), isNull());
    }

    /**
     * 构造知识库配置
     * @return 知识库配置
     */
    private KnowledgeResult buildKnowledge() {
        KnowledgeResult knowledge = new KnowledgeResult();
        knowledge.setVectorModelId(1L);
        return knowledge;
    }

    /**
     * 打桩向量模型输出固定向量
     */
    private void stubEmbedding() {
        when(modelFactory.getEmbeddingModel(any())).thenReturn(embeddingModel);
        Embedding embedding = Embedding.from(new float[]{0.1f, 0.2f});
        Response<Embedding> embedResponse = Response.from(embedding);
        when(embeddingModel.embed(anyString())).thenReturn(embedResponse);
    }

    /**
     * 构造两条候选的向量召回结果
     * @return 召回结果
     */
    private RetrieveResult buildVectorResult() {
        RetrieveResult result = new RetrieveResult();
        result.setContents(new ArrayList<>(List.of("a", "b")));
        result.setReferences(new ArrayList<>(List.of(9L)));
        return result;
    }

    /**
     * 构造ES命中
     * @param id 命中id
     * @param source 命中文档
     * @return 命中
     */
    private Hit<Map> buildHit(String id, Map<String, Object> source) {
        return Hit.of(b -> b.index("idx").id(id).source(source));
    }

    /**
     * 构造ES检索响应
     * @param hits 命中列表
     * @return 检索响应
     */
    private SearchResponse<Map> buildResponse(List<Hit<Map>> hits) {
        return SearchResponse.of(b -> b
                .took(1L)
                .timedOut(false)
                .shards(s -> s.total(1).successful(1).failed(0))
                .hits(h -> h.hits(hits)));
    }

    /**
     * 构造三个父块行的ES响应，父块101与103同属文档9
     * @return 检索响应
     */
    private SearchResponse<Map> buildChunkRows() {
        Hit<Map> row101 = buildHit("101", Map.of("id", 101L, "docId", 9L, "chunkIndex", 0, "content", "甲"));
        Hit<Map> row102 = buildHit("102", Map.of("id", 102L, "docId", 7L, "chunkIndex", 0, "content", "乙"));
        Hit<Map> row103 = buildHit("103", Map.of("id", 103L, "docId", 9L, "chunkIndex", 1, "content", "丙"));
        return buildResponse(List.of(row101, row102, row103));
    }
}
