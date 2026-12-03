package com.lumkon.test.kb;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.kb.store.KbVectorStore;
import com.lumkon.llm.model.factory.ModelFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Timestamp;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-02 14:00:00
 * 资料库分块测试，校验个人库与共享库文档按默认参数分块且不查询知识库配置
 */
public class KbVectorStoreUserChunkTest {
    private final static Long USER_ID = 201L;
    private final static Long TENANT_ID = 103L;
    private final static Long DOC_ID = 900000000009L;
    private final static String CONTENT = "个人资料库文档内容，用于验证默认分块参数";
    private KbVectorStore kbVectorStore;
    private ElasticsearchOperations elasticsearchOperations;
    private KnowledgeDao knowledgeDao;
    private KgGraphDao kgGraphDao;

    @BeforeEach
    void setUp() {
        kbVectorStore = new KbVectorStore();
        elasticsearchOperations = mock(ElasticsearchOperations.class);
        knowledgeDao = mock(KnowledgeDao.class);
        kgGraphDao = mock(KgGraphDao.class);
        ReflectionTestUtils.setField(kbVectorStore, "elasticsearchOperations", elasticsearchOperations);
        ReflectionTestUtils.setField(kbVectorStore, "client", mock(ElasticsearchClient.class));
        ReflectionTestUtils.setField(kbVectorStore, "modelFactory", mock(ModelFactory.class));
        ReflectionTestUtils.setField(kbVectorStore, "knowledgeDao", knowledgeDao);
        ReflectionTestUtils.setField(kbVectorStore, "kgGraphDao", kgGraphDao);
    }

    /**
     * 用户资料库文档使用默认分块参数入库，不查询知识库与图谱配置
     */
    @Test
    void shouldChunkUserDocumentWithDefaultConfig() {
        DocumentResult document = new DocumentResult();
        document.setId(DOC_ID);
        document.setBaseId(USER_ID);
        document.setBaseType(ObjectTypeEnum.USER.getValue());
        document.setPath("D:/tmp/document.txt");
        Timestamp now = new Timestamp(System.currentTimeMillis());
        document.setCreatedDt(now);
        document.setUpdatedDt(now);
        kbVectorStore.addChunk(document, CONTENT);
        verify(elasticsearchOperations, atLeastOnce()).index(any(IndexQuery.class), any(IndexCoordinates.class));
        verifyNoInteractions(knowledgeDao, kgGraphDao);
    }

    /**
     * 共享库文档使用默认分块参数入库，不查询知识库与图谱配置
     */
    @Test
    void shouldChunkTenantSharedDocumentWithDefaultConfig() {
        DocumentResult document = new DocumentResult();
        document.setId(DOC_ID);
        document.setBaseId(TENANT_ID);
        document.setBaseType(ObjectTypeEnum.TENANT.getValue());
        document.setPath("D:/tmp/document.txt");
        Timestamp now = new Timestamp(System.currentTimeMillis());
        document.setCreatedDt(now);
        document.setUpdatedDt(now);
        kbVectorStore.addChunk(document, CONTENT);
        verify(elasticsearchOperations, atLeastOnce()).index(any(IndexQuery.class), any(IndexCoordinates.class));
        verifyNoInteractions(knowledgeDao, kgGraphDao);
    }
}