package com.lumkon.dms.service.impl;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Conflicts;
import co.elastic.clients.elasticsearch._types.Script;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import co.elastic.clients.elasticsearch.core.UpdateByQueryResponse;
import co.elastic.clients.json.JsonData;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentIndex;
import com.lumkon.common.constant.ESIndexName;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.elasticsearch.ESDataScope;
import com.lumkon.dms.service.IDocumentIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.FetchSourceFilter;
import org.springframework.data.elasticsearch.core.query.UpdateQuery;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档索引服务实现
 */
@Service
public class DocumentIndexServiceImpl implements IDocumentIndexService {
    private final static Logger logger = LoggerFactory.getLogger(DocumentIndexServiceImpl.class);
    @Autowired
    private ElasticsearchClient elasticsearchClient;
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;

    /**
     * 分页查询文档分片列表
     * @param query 查询参数
     * @return 文档分片结果
     */
    @Override
    public ResultData<PageResult<DocumentIndex>> pageDocumentChunkList(DocumentQuery query) {
        ResultData<PageResult<DocumentIndex>> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        IndexOperations indexOps = elasticsearchOperations.indexOps(IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
        if (!indexOps.exists()) {
            result.setErrorCode(ErrorCodeEnum.FILE_ES_INDEX_NOT_EXIST);
            return result;
        }
        BoolQuery.Builder bqb = QueryBuilders.bool();
        bqb.must(tq -> tq.term(x -> x.field("docId").value(query.getId())));
        Query scopeQuery = ESDataScope.scopeQuery();
        bqb.must(scopeQuery);
        Sort sort = Sort.by(new Sort.Order(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(query.getPageNo() - 1, query.getPageSize());
        FetchSourceFilter sourceFilter = new FetchSourceFilter(new String[0], new String[]{"embedding"});
        NativeQueryBuilder searchQueryBuilder = new NativeQueryBuilder()
                .withSort(sort)
                .withPageable(pageable)
                .withQuery(bqb.build()._toQuery())
                .withSourceFilter(sourceFilter);
        long count = elasticsearchOperations.count(searchQueryBuilder.build(), IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
        if (count == 0) {
            PageResult<DocumentIndex> pageResult = new PageResult<>();
            result.setData(pageResult);
            result.setCode(ResultData.OK);
            return result;
        }
        SearchHits<Map> searchHits = elasticsearchOperations.search(searchQueryBuilder.build(), Map.class, IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
        List<DocumentIndex> rows = new ArrayList<>();
        for (SearchHit<Map> searchHit : searchHits.getSearchHits()) {
            DocumentIndex documentIndex = new DocumentIndex(searchHit.getContent());
            rows.add(documentIndex);
        }
        PageResult<DocumentIndex> pageResult = new PageResult<>();
        pageResult.setRows(rows);
        pageResult.setTotal((int) count);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询文档分片QA列表
     * @param query 查询参数
     * @return 文档分片qa结果
     */
    @Override
    public ResultData<PageResult<DocumentIndex>> pageDocumentChunksQAList(DocumentQuery query) {
        ResultData<PageResult<DocumentIndex>> result = new ResultData<>();
        if (query == null || query.getId() == null || query.getChunkIndex() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        IndexOperations indexOps = elasticsearchOperations.indexOps(IndexCoordinates.of(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME));
        if (!indexOps.exists()) {
            result.setErrorCode(ErrorCodeEnum.FILE_ES_INDEX_NOT_EXIST);
            return result;
        }
        BoolQuery.Builder bqb = QueryBuilders.bool();
        bqb.must(tq -> tq.term(x -> x.field("docId").value(query.getId())));
        bqb.must(tq -> tq.term(x -> x.field("chunkIndex").value(query.getChunkIndex())));
        Query scopeQuery = ESDataScope.scopeQuery();
        bqb.must(scopeQuery);
        Sort sort = Sort.by(new Sort.Order(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(query.getPageNo() - 1, query.getPageSize());
        FetchSourceFilter sourceFilter = new FetchSourceFilter(new String[0], new String[]{"questionEmbedding"});
        NativeQueryBuilder searchQueryBuilder = new NativeQueryBuilder()
                .withSort(sort)
                .withPageable(pageable)
                .withQuery(bqb.build()._toQuery())
                .withSourceFilter(sourceFilter);
        long count = elasticsearchOperations.count(searchQueryBuilder.build(), IndexCoordinates.of(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME));
        if (count == 0) {
            PageResult<DocumentIndex> pageResult = new PageResult<>();
            result.setData(pageResult);
            result.setCode(ResultData.OK);
            return result;
        }
        SearchHits<Map> searchHits = elasticsearchOperations.search(searchQueryBuilder.build(), Map.class, IndexCoordinates.of(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME));
        List<DocumentIndex> rows = new ArrayList<>();
        for (SearchHit<Map> searchHit : searchHits.getSearchHits()) {
            DocumentIndex documentIndex = new DocumentIndex(searchHit.getContent());
            rows.add(documentIndex);
        }
        PageResult<DocumentIndex> pageResult = new PageResult<>();
        pageResult.setTotal((int) count);
        pageResult.setRows(rows);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询文档分块数量
     * @param docId 文档id
     * @return 分块数量
     */
    @Override
    public ResultData<Long> queryDocumentChunkCount(Long docId) {
        ResultData<Long> result = new ResultData<>();
        if (docId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        try {
            BoolQuery.Builder bqb = QueryBuilders.bool();
            bqb.must(tq -> tq.term(x -> x.field("docId").value(docId)));
            Query scopeQuery = ESDataScope.scopeQuery();
            bqb.must(scopeQuery);
            NativeQueryBuilder countQuery = new NativeQueryBuilder()
                    .withQuery(bqb.build()._toQuery());
            long chunkCount = elasticsearchOperations.count(countQuery.build(), IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
            result.setData(chunkCount);
            result.setCode(ResultData.OK);
        } catch (Exception exception) {
            logger.error("queryDocumentChunkCount error, docId={}", docId, exception);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
        }
        return result;
    }

    /**
     * 按文档id与分块序号查询分块
     * @param docId 文档id
     * @param chunkIndex 分块序号
     * @return 分块数据
     */
    @Override
    public ResultData<DocumentIndex> queryDocumentChunk(Long docId, Integer chunkIndex) {
        ResultData<DocumentIndex> result = new ResultData<>();
        if (docId == null || chunkIndex == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        IndexOperations indexOps = elasticsearchOperations.indexOps(IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
        if (!indexOps.exists()) {
            result.setErrorCode(ErrorCodeEnum.FILE_ES_INDEX_NOT_EXIST);
            return result;
        }
        try {
            BoolQuery.Builder bqb = QueryBuilders.bool();
            bqb.must(tq -> tq.term(x -> x.field("docId").value(docId)));
            bqb.must(tq -> tq.term(x -> x.field("chunkIndex").value(chunkIndex)));
            Query scopeQuery = ESDataScope.scopeQuery();
            bqb.must(scopeQuery);
            NativeQueryBuilder queryBuilder = new NativeQueryBuilder().withQuery(bqb.build()._toQuery());
            SearchHits<Map> hits = elasticsearchOperations.search(queryBuilder.build(), Map.class, IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
            if (hits.hasSearchHits()) {
                DocumentIndex documentIndex = new DocumentIndex(hits.getSearchHit(0).getContent());
                result.setData(documentIndex);
            }
            result.setCode(ResultData.OK);
        } catch (Exception exception) {
            logger.error("queryDocumentChunk error, docId={}, chunkIndex={}", docId, chunkIndex, exception);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
        }
        return result;
    }

    /**
     * 更新分块内容
     * @param chunkId 分块索引id
     * @param content 分块内容
     * @return 更新结果
     */
    @Override
    public ResultData<Void> updateDocumentChunkContent(String chunkId, String content) {
        ResultData<Void> result = new ResultData<>();
        if (StringUtil.isBlank(chunkId) || StringUtil.isBlank(content)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        try {
            Document document = Document.create();
            document.put("content", content);
            UpdateQuery updateQuery = UpdateQuery.builder(chunkId).withDocument(document).build();
            elasticsearchOperations.update(updateQuery, IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
            result.setCode(ResultData.OK);
        } catch (Exception exception) {
            logger.error("updateDocumentChunkContent error, chunkId={}", chunkId, exception);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
        }
        return result;
    }

    /**
     * 更新文档在全部索引中的删除标记，单个索引更新失败只记日志不阻断
     * @param docId 文档id
     * @param deleteFlag 删除标记
     * @return 更新结果
     */
    @Override
    public ResultData<Void> updateDocumentDeleteFlag(Long docId, Integer deleteFlag) {
        ResultData<Void> result = new ResultData<>();
        if (docId == null || deleteFlag == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        this.updateIndexDeleteFlag(ESIndexName.DOCUMENT_INDEX_NAME, "id", docId, deleteFlag);
        this.updateIndexDeleteFlag(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME, "docId", docId, deleteFlag);
        this.updateIndexDeleteFlag(ESIndexName.DOCUMENT_VECTOR_INDEX_NAME, "docId", docId, deleteFlag);
        this.updateIndexDeleteFlag(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME, "docId", docId, deleteFlag);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按索引与文档字段更新删除标记
     * @param indexName 索引名称
     * @param idField 文档id字段
     * @param docId 文档id
     * @param deleteFlag 删除标记
     */
    private void updateIndexDeleteFlag(String indexName, String idField, Long docId, Integer deleteFlag) {
        try {
            Script script = Script.of(s -> s.lang("painless")
                    .source("ctx._source.deleteFlag = params.deleteFlag")
                    .params("deleteFlag", JsonData.of(deleteFlag)));
            UpdateByQueryResponse response = elasticsearchClient.updateByQuery(b -> b
                    .index(indexName)
                    .query(q -> q.term(t -> t.field(idField).value(docId)))
                    .script(script)
                    .conflicts(Conflicts.Proceed)
                    .refresh(true));
            logger.info("update document delete flag, index={}, docId={}, deleteFlag={}, updated={}", indexName, docId, deleteFlag, response.updated());
        } catch (Exception exception) {
            logger.warn("update document delete flag failed, index={}, docId={}, deleteFlag={}", indexName, docId, deleteFlag, exception);
        }
    }
}