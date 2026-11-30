package com.lumkon.test.kb;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.UpdateByQueryRequest;
import co.elastic.clients.elasticsearch.core.UpdateByQueryResponse;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.kb.store.KbVectorStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 21:50:00
 * 向量存储分类元数据测试
 */
public class KbVectorStoreCategoryTest {
    private KbVectorStore vectorStore;
    private ElasticsearchClient client;
    private ElasticsearchOperations elasticsearchOperations;

    @BeforeEach
    void setUp() {
        vectorStore = new KbVectorStore();
        client = mock(ElasticsearchClient.class);
        elasticsearchOperations = mock(ElasticsearchOperations.class);
        ReflectionTestUtils.setField(vectorStore, "client", client);
        ReflectionTestUtils.setField(vectorStore, "elasticsearchOperations", elasticsearchOperations);
    }

    /**
     * 验证父块入库时未分类文档写categoryId=0与categoryCode空串，与哨兵口径一致
     */
    @Test
    void shouldWriteZeroCategoryWhenDocumentUncategorized() {
        DocumentResult document = new DocumentResult();
        document.setId(900000000009L);
        document.setPrtId(100000000014L);
        document.setDocumentType(14);
        java.sql.Timestamp now = new java.sql.Timestamp(System.currentTimeMillis());
        document.setCreatedDt(now);
        document.setUpdatedDt(now);
        List<String> chunks = new ArrayList<>();
        chunks.add("父块内容");
        ReflectionTestUtils.invokeMethod(vectorStore, "saveChunksToES", chunks, document);
        ArgumentCaptor<IndexQuery> captor = ArgumentCaptor.forClass(IndexQuery.class);
        verify(elasticsearchOperations).index(captor.capture(), any());
        Map<String, Object> source = JsonUtil.toMap(captor.getValue().getSource());
        assertEquals(0L, ((Number) source.get("categoryId")).longValue());
        assertEquals("", source.get("categoryCode"));
    }

    /**
     * 验证批量同步入参守护：文档列表为空或分类id为空时完全不访问ES
     */
    @Test
    void shouldSkipEsWhenArgsInvalid() {
        vectorStore.updateCategoryByDocIds(new ArrayList<>(), 5L, "001");
        vectorStore.updateCategoryByDocIds(List.of(9L), null, "001");
        verifyNoInteractions(client);
    }

    /**
     * 验证正常同步对chunk、vector、qa、document四个索引各发一次updateByQuery且冲突继续
     */
    @Test
    void shouldUpdateFourIndexesWithProceedConflicts() throws Exception {
        UpdateByQueryResponse response = mock(UpdateByQueryResponse.class);
        when(client.updateByQuery(any(Function.class))).thenReturn(response);
        List<Long> docIds = new ArrayList<>();
        docIds.add(900000000009L);
        docIds.add(910000000009L);
        vectorStore.updateCategoryByDocIds(docIds, 300000000019L, "001");
        ArgumentCaptor<Function> captor = ArgumentCaptor.forClass(Function.class);
        verify(client, times(4)).updateByQuery(captor.capture());
        List<String> indexes = new ArrayList<>();
        for (Function fn : captor.getAllValues()) {
            UpdateByQueryRequest request = UpdateByQueryRequest.of(fn);
            indexes.addAll(request.index());
            assertEquals(co.elastic.clients.elasticsearch._types.Conflicts.Proceed, request.conflicts());
        }
        assertTrue(indexes.contains("lumkon-document-chunk"));
        assertTrue(indexes.contains("lumkon-document-vector"));
        assertTrue(indexes.contains("lumkon-document-qa-vector"));
        assertTrue(indexes.contains("lumkon-document"));
    }

    /**
     * 验证按分类码前缀重编对四个索引各发一次updateByQuery，空码或同码守护不访问
     */
    @Test
    void shouldRebuildCodeByPrefixAcrossFourIndexes() throws Exception {
        UpdateByQueryResponse response = mock(UpdateByQueryResponse.class);
        when(client.updateByQuery(any(Function.class))).thenReturn(response);
        vectorStore.updateCategoryCodeByPrefix("", "002");
        vectorStore.updateCategoryCodeByPrefix("001", "001");
        verifyNoInteractions(client);
        vectorStore.updateCategoryCodeByPrefix("001", "002001");
        ArgumentCaptor<Function> captor = ArgumentCaptor.forClass(Function.class);
        verify(client).updateByQuery(captor.capture());
        UpdateByQueryRequest request = UpdateByQueryRequest.of(captor.getValue());
        assertEquals(4, request.index().size());
    }
}
