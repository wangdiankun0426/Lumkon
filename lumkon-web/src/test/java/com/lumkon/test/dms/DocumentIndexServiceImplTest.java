package com.lumkon.test.dms;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.UpdateByQueryRequest;
import co.elastic.clients.elasticsearch.core.UpdateByQueryResponse;
import co.elastic.clients.util.ObjectBuilder;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentIndex;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dms.service.impl.DocumentIndexServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 17:30:00
 * 文档索引服务测试，校验索引查询、分块更新与删除标记同步
 */
public class DocumentIndexServiceImplTest {
    private final static Long DOC_ID = 900000000009L;
    private DocumentIndexServiceImpl documentIndexService;
    private ElasticsearchClient elasticsearchClient;
    private ElasticsearchOperations elasticsearchOperations;
    private IndexOperations indexOperations;

    @BeforeEach
    void setUp() {
        documentIndexService = new DocumentIndexServiceImpl();
        elasticsearchClient = mock(ElasticsearchClient.class);
        elasticsearchOperations = mock(ElasticsearchOperations.class);
        indexOperations = mock(IndexOperations.class);
        ReflectionTestUtils.setField(documentIndexService, "elasticsearchClient", elasticsearchClient);
        ReflectionTestUtils.setField(documentIndexService, "elasticsearchOperations", elasticsearchOperations);
        when(elasticsearchOperations.indexOps(any(IndexCoordinates.class))).thenReturn(indexOperations);
    }

    /**
     * 索引不存在时分页查询返回索引模板不存在
     */
    @Test
    void shouldRejectChunkPageWhenIndexNotExist() {
        when(indexOperations.exists()).thenReturn(false);
        DocumentQuery query = new DocumentQuery();
        query.setId(DOC_ID);
        ResultData<PageResult<DocumentIndex>> result = documentIndexService.pageDocumentChunkList(query);
        assertEquals(ErrorCodeEnum.FILE_ES_INDEX_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 索引中无分块时分页查询返回空页
     */
    @Test
    void shouldReturnEmptyChunkPageWhenCountZero() {
        when(indexOperations.exists()).thenReturn(true);
        when(elasticsearchOperations.count(any(), any(IndexCoordinates.class))).thenReturn(0L);
        DocumentQuery query = new DocumentQuery();
        query.setId(DOC_ID);
        ResultData<PageResult<DocumentIndex>> result = documentIndexService.pageDocumentChunkList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(0, result.getData().getTotal());
        assertNull(result.getData().getRows());
    }

    /**
     * QA分页缺少分块序号时返回参数非法
     */
    @Test
    void shouldRejectQaPageWhenChunkIndexNull() {
        DocumentQuery query = new DocumentQuery();
        query.setId(DOC_ID);
        ResultData<PageResult<DocumentIndex>> result = documentIndexService.pageDocumentChunksQAList(query);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
    }

    /**
     * 统计文档分块数量
     */
    @Test
    void shouldQueryDocumentChunkCount() {
        when(elasticsearchOperations.count(any(), any(IndexCoordinates.class))).thenReturn(3L);
        ResultData<Long> result = documentIndexService.queryDocumentChunkCount(DOC_ID);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(3L, result.getData());
    }

    /**
     * 未命中分块时返回空数据
     */
    @Test
    void shouldReturnNullWhenChunkNotHit() {
        when(indexOperations.exists()).thenReturn(true);
        SearchHits<Map> hits = mock(SearchHits.class);
        when(hits.hasSearchHits()).thenReturn(false);
        when(elasticsearchOperations.search(any(org.springframework.data.elasticsearch.core.query.Query.class), eq(Map.class), any(IndexCoordinates.class))).thenReturn(hits);
        ResultData<DocumentIndex> result = documentIndexService.queryDocumentChunk(DOC_ID, 1);
        assertEquals(ResultData.OK, result.getCode());
        assertNull(result.getData());
    }

    /**
     * 命中分块时返回文档索引记录
     */
    @Test
    void shouldReturnDocumentIndexWhenChunkHit() {
        when(indexOperations.exists()).thenReturn(true);
        SearchHits<Map> hits = mock(SearchHits.class);
        SearchHit<Map> hit = mock(SearchHit.class);
        Map<String, Object> source = new HashMap<>();
        source.put("id", "chunk-1");
        source.put("content", "分块内容");
        when(hits.hasSearchHits()).thenReturn(true);
        when(hits.getSearchHit(0)).thenReturn(hit);
        when(hit.getContent()).thenReturn(source);
        when(elasticsearchOperations.search(any(org.springframework.data.elasticsearch.core.query.Query.class), eq(Map.class), any(IndexCoordinates.class))).thenReturn(hits);
        ResultData<DocumentIndex> result = documentIndexService.queryDocumentChunk(DOC_ID, 1);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("chunk-1", result.getData().get("id"));
    }

    /**
     * 更新分块内容时调用索引更新
     */
    @Test
    void shouldUpdateDocumentChunkContent() {
        ResultData<Void> result = documentIndexService.updateDocumentChunkContent("chunk-1", "新的分块内容");
        assertEquals(ResultData.OK, result.getCode());
        verify(elasticsearchOperations).update(any(), any(IndexCoordinates.class));
    }

    /**
     * 删除标记同步覆盖文档、分块、向量与问答四个索引
     */
    @Test
    void shouldUpdateDeleteFlagAcrossAllIndices() throws Exception {
        when(elasticsearchClient.updateByQuery(ArgumentMatchers.<Function<UpdateByQueryRequest.Builder, ObjectBuilder<UpdateByQueryRequest>>>any())).thenReturn(mock(UpdateByQueryResponse.class));
        ResultData<Void> result = documentIndexService.updateDocumentDeleteFlag(DOC_ID, -1);
        assertEquals(ResultData.OK, result.getCode());
        verify(elasticsearchClient, times(4)).updateByQuery(ArgumentMatchers.<Function<UpdateByQueryRequest.Builder, ObjectBuilder<UpdateByQueryRequest>>>any());
    }

    /**
     * 文档id为空时更新删除标记返回参数非法
     */
    @Test
    void shouldRejectDeleteFlagWhenDocIdNull() throws Exception {
        ResultData<Void> result = documentIndexService.updateDocumentDeleteFlag(null, -1);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(elasticsearchClient, times(0)).updateByQuery(ArgumentMatchers.<Function<UpdateByQueryRequest.Builder, ObjectBuilder<UpdateByQueryRequest>>>any());
    }
}