package com.lumkon.kb.store;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Conflicts;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.json.JsonData;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.constant.ESIndexName;
import com.lumkon.common.kb.IDocumentEsSync;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.common.llm.ModelUsageSceneHolder;
import com.lumkon.common.utils.TextChunkUtil;
import com.lumkon.prompt.PromptTemplateLoader;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.input.Prompt;
import dev.langchain4j.model.output.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.IndexQueryBuilder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-07-17 10:00:00
 * 知识库向量存储，实现文档索引元数据同步接口供文档分类移动后轻量刷ES
 */
@Component
public class KbVectorStore implements IDocumentEsSync {
    private final static Logger logger = LoggerFactory.getLogger(KbVectorStore.class);
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    @Autowired
    private ElasticsearchClient client;
    @Autowired
    private ModelFactory modelFactory;
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    /**
     * 图谱抽取默认分块大小（字符）
     */
    private static final int DEFAULT_CHUNK_SIZE = 800;
    /**
     * 图谱抽取默认分块重叠（字符）
     */
    private static final int DEFAULT_CHUNK_OVERLAP = 100;

    /**
     * 根据向量模型id获取向量模型
     * @param vectorModelId 向量模型id
     * @return
     */
    private EmbeddingModel getEmbeddingModel(Long vectorModelId) {
        return modelFactory.getEmbeddingModel(vectorModelId);
    }

    /**
     * 获取聊天模型
     * @return
     */
    private ChatModel getChatModel() {
        return modelFactory.getDefaultNoThinkChatModel();
    }

    /**
     * 文档分块入库
     * 采用Small-to-Big 父子分块策略中的父分块阶段，仅写入父块到 chunk 索引
     * 分块参数按文档归属类型读取：KNOWLEDGE 读知识库配置，KG_GRAPH 读知识图谱配置
     * @param document 文档
     * @param content 文档内容
     */
    public void addChunk(DocumentResult document, String content) {
        if (StringUtil.isBlank(content) || document == null || document.getPath() == null) {
            logger.warn("addChunk skip, content blank or document null");
            return;
        }
        Integer documentType = document.getDocumentType();
        Long prtId = document.getPrtId();
        Long docId = document.getId();
        int chunkSize;
        int overlap;
        if (ObjectTypeEnum.KG_GRAPH.getValue().equals(documentType)) {
            KgGraphQuery kgQuery = new KgGraphQuery();
            kgQuery.setId(prtId);
            KgGraphResult kgGraphResult = kgGraphDao.queryKgGraph(kgQuery);
            if (kgGraphResult == null) {
                logger.error("addChunk kg graph result is null, docId={}, prtId={}", docId, prtId);
                return;
            }
            chunkSize = kgGraphResult.getChunkSize() != null && kgGraphResult.getChunkSize() > 0
                    ? kgGraphResult.getChunkSize() : DEFAULT_CHUNK_SIZE;
            overlap = kgGraphResult.getOverlap() != null && kgGraphResult.getOverlap() >= 0
                    ? kgGraphResult.getOverlap() : DEFAULT_CHUNK_OVERLAP;
        } else {
            KnowledgeQuery kbQuery = new KnowledgeQuery();
            kbQuery.setId(prtId);
            KnowledgeResult knowledgeResult = knowledgeDao.queryKnowledge(kbQuery);
            if (knowledgeResult == null) {
                logger.error("addChunk knowledge result is null, docId={}, prtId={}", docId, prtId);
                return;
            }
            chunkSize = knowledgeResult.getParentChunkSize();
            overlap = knowledgeResult.getParentOverlap();
            // 使用知识库配置的分块策略
            String chunkStrategy = knowledgeResult.getChunkStrategy();
            List<String> parentChunks = TextChunkUtil.handleChunk(content, chunkSize, overlap, chunkStrategy);
            if (CollectionUtil.isEmpty(parentChunks)) {
                logger.warn("addChunk skip, parent chunks empty, docId={}, prtId={}", docId, prtId);
                return;
            }
            saveChunksToES(parentChunks, document);
            logger.info("addChunk success, prtId={}, docId={}, parentChunkSize={}, strategy={}", prtId, docId, parentChunks.size(), chunkStrategy);
            return;
        }
        List<String> parentChunks = TextChunkUtil.handleChunk(content, chunkSize, overlap);
        if (CollectionUtil.isEmpty(parentChunks)) {
            logger.warn("addChunk skip, parent chunks empty, docId={}, prtId={}", docId, prtId);
            return;
        }
        saveChunksToES(parentChunks, document);
        logger.info("addChunk success, prtId={}, docId={}, parentChunkSize={}", prtId, docId, parentChunks.size());
    }

    /**
     * 保存分块到ES
     * @param parentChunks 分块列表
     * @param document 文档I
     */
    private void saveChunksToES(List<String> parentChunks, DocumentResult document) {
        // 把历史的分片删掉
        this.deleteChunkByDocId(document.getId());
        Long categoryId = document.getCategoryId() == null ? 0L : document.getCategoryId();
        String categoryCode = document.getCategoryCode() == null ? "" : document.getCategoryCode();
        for (int parentIndex = 0; parentIndex < parentChunks.size(); parentIndex++) {
            String parentContent = parentChunks.get(parentIndex);
            Long chunkId = System.currentTimeMillis();
            Map<String, Object> chunkData = new HashMap<>();
            chunkData.put("id", chunkId);
            chunkData.put("prtId", document.getPrtId());
            chunkData.put("documentType", document.getDocumentType());
            chunkData.put("docId", document.getId());
            chunkData.put("categoryId", categoryId);
            chunkData.put("categoryCode", categoryCode);
            chunkData.put("chunkIndex", parentIndex + 1);
            chunkData.put("content", parentContent);
            chunkData.put("tenantId", document.getTenantId());
            chunkData.put("deptId", document.getDeptId());
            chunkData.put("createdBy", document.getCreatedBy());
            chunkData.put("createdDt", document.getCreatedDt().getTime());
            chunkData.put("updatedBy", document.getUpdatedBy());
            chunkData.put("updatedDt", document.getUpdatedDt().getTime());
            IndexQuery parentQuery = new IndexQueryBuilder()
                    .withId(chunkId.toString())
                    .withSource(JsonUtil.toString(chunkData))
                    .build();
            elasticsearchOperations.index(parentQuery, IndexCoordinates.of(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME));
        }
    }

    /**
     * 文档向量化入库
     * 读取已落地的父块，做子分块 + embedding 写入向量索引，按需生成 QA
     * @param document 文档
     */
    public void addVector(DocumentResult document) {
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.DOCUMENT_VECTOR);
        try {
            if (document == null || document.getId() == null || document.getPrtId() == null) {
                logger.warn("addVector skip, docId or prtId null");
                return;
            }
            Long prtId = document.getPrtId();
            Long docId = document.getId();
            Integer documentType = document.getDocumentType();
            KnowledgeQuery kbQuery = new KnowledgeQuery();
            kbQuery.setId(prtId);
            KnowledgeResult knowledgeResult = knowledgeDao.queryKnowledge(kbQuery);
            if (knowledgeResult == null) {
                logger.error("addVector knowledge result is null, docId={}, prtId={}", docId, prtId);
                return;
            }
            List<Map<String, Object>> parentChunks = this.queryParentChunks(docId);
            if (CollectionUtil.isEmpty(parentChunks)) {
                logger.warn("addVector skip, parent chunks empty, docId={}, prtId={}", docId, prtId);
                return;
            }
            EmbeddingModel embeddingModel = getEmbeddingModel(knowledgeResult.getVectorModelId());
            Long categoryId = document.getCategoryId() == null ? 0L : document.getCategoryId();
            // 把历史的向量、QA删掉
            this.deleteVectorByDocId(docId);
            for (Map<String, Object> parentChunk : parentChunks) {
                Long chunkId = ((Number) parentChunk.get("id")).longValue();
                String parentContent = (String) parentChunk.get("content");
                if (StringUtil.isBlank(parentContent)) {
                    continue;
                }
                List<String> childChunks = TextChunkUtil.handleChunk(parentContent, knowledgeResult.getChildChunkSize(), knowledgeResult.getChildOverlap());
                if (CollectionUtil.isEmpty(childChunks)) {
                    continue;
                }
                for (int childIndex = 0; childIndex < childChunks.size(); childIndex++) {
                    String childContent = childChunks.get(childIndex);
                    Long childId = System.currentTimeMillis();
                    Response<Embedding> embedResp = embeddingModel.embed(childContent);
                    Map<String, Object> childData = new HashMap<>();
                    childData.put("id", childId);
                    childData.put("chunkId", chunkId);
                    childData.put("prtId", prtId);
                    childData.put("documentType", documentType);
                    childData.put("docId", docId);
                    childData.put("categoryId", categoryId);
                    childData.put("categoryCode", document.getCategoryCode() == null ? "" : document.getCategoryCode());
                    childData.put("chunkIndex", childIndex + 1);
                    childData.put("content", childContent);
                    childData.put("embedding", embedResp.content().vectorAsList());
                    childData.put("tenantId", document.getTenantId());
                    childData.put("deptId", document.getDeptId());
                    childData.put("createdBy", document.getCreatedBy());
                    childData.put("createdDt", document.getCreatedDt().getTime());
                    childData.put("updatedBy", document.getUpdatedBy());
                    childData.put("updatedDt", document.getUpdatedDt().getTime());
                    IndexQuery childQuery = new IndexQueryBuilder()
                            .withId(childId.toString())
                            .withSource(JsonUtil.toString(childData))
                            .build();
                    elasticsearchOperations.index(childQuery, IndexCoordinates.of(ESIndexName.DOCUMENT_VECTOR_INDEX_NAME));
                }
                if (StatusEnum.NORMAL.getValue().equals(knowledgeResult.getEnableQa())) {
                    addQA(document, chunkId, parentContent, knowledgeResult.getVectorModelId());
                }
            }
            logger.info("addVector success, prtId={}, docId={}, parentChunkSize={}", prtId, docId, parentChunks.size());
        } finally {
            ModelUsageSceneHolder.pop();
        }
    }

    /**
     * 查询文档的父块列表
     * @param docId 文档ID
     * @return 父块列表
     */
    private List<Map<String, Object>> queryParentChunks(Long docId) {
        try {
            SearchRequest request = SearchRequest.of(b -> b
                    .index(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME)
                    .query(q -> q.term(t -> t.field("docId").value(docId)))
                    .size(10000));
            SearchResponse<Map> response = client.search(request, Map.class);
            List<Map<String, Object>> parents = response.hits().hits().stream()
                    .map(hit -> (Map<String, Object>) hit.source())
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            return parents;
        } catch (Exception e) {
            logger.error("queryParentChunks error, docId={}", docId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 查询文档的父块文本列表，供知识图谱任务复用分块结果
     * @param docId 文档ID
     * @return 父块文本列表
     */
    public List<String> queryParentChunkContents(Long docId) {
        List<Map<String, Object>> parentChunks = this.queryParentChunks(docId);
        if (CollectionUtil.isEmpty(parentChunks)) {
            return new ArrayList<>();
        }
        return parentChunks.stream()
                .map(m -> (String) m.get("content"))
                .filter(StringUtil::isNotBlank)
                .collect(Collectors.toList());
    }

    /**
     * 按文档id批量同步各索引categoryId与categoryCode元数据，painless局部更新避免整链重向量化
     * @param docIds 文档id列表
     * @param categoryId 分类id，未分类传0
     * @param categoryCode 分类码，未分类传空串
     */
    @Override
    public void updateCategoryByDocIds(List<Long> docIds, Long categoryId, String categoryCode) {
        if (CollectionUtil.isEmpty(docIds) || categoryId == null) {
            return;
        }
        List<FieldValue> values = docIds.stream()
                .map(id -> FieldValue.of(id.longValue()))
                .collect(Collectors.toList());
        Query docIdQuery = Query.of(q -> q.terms(t -> t.field("docId").terms(tv -> tv.value(values))));
        Query documentIdQuery = Query.of(q -> q.terms(t -> t.field("id").terms(tv -> tv.value(values))));
        String code = categoryCode == null ? "" : categoryCode;
        this.updateCategoryIndex(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME, docIdQuery, categoryId, code);
        this.updateCategoryIndex(ESIndexName.DOCUMENT_VECTOR_INDEX_NAME, docIdQuery, categoryId, code);
        this.updateCategoryIndex(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME, docIdQuery, categoryId, code);
        this.updateCategoryIndex(ESIndexName.DOCUMENT_INDEX_NAME, documentIdQuery, categoryId, code);
    }

    /**
     * 按分类码前缀重编四个文档索引的categoryCode，分类换父级后穿透口径保持
     * @param oldCode 原节点码
     * @param newCode 新节点码
     */
    @Override
    public void updateCategoryCodeByPrefix(String oldCode, String newCode) {
        if (StringUtil.isBlank(oldCode) || StringUtil.isBlank(newCode) || oldCode.equals(newCode)) {
            return;
        }
        Query prefixQuery = Query.of(q -> q.prefix(p -> p.field("categoryCode").value(oldCode)));
        Map<String, JsonData> params = new HashMap<>();
        params.put("newCode", JsonData.of(newCode));
        params.put("oldLen", JsonData.of((long) oldCode.length()));
        List<String> indexes = new ArrayList<>();
        indexes.add(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME);
        indexes.add(ESIndexName.DOCUMENT_VECTOR_INDEX_NAME);
        indexes.add(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME);
        indexes.add(ESIndexName.DOCUMENT_INDEX_NAME);
        try {
            client.updateByQuery(u -> u
                    .index(indexes)
                    .conflicts(Conflicts.Proceed)
                    .refresh(true)
                    .ignoreUnavailable(true)
                    .query(prefixQuery)
                    .script(s -> s
                            .lang("painless")
                            .source("ctx._source.categoryCode = params.newCode + ctx._source.categoryCode.substring(params.oldLen)")
                            .params(params)));
            logger.info("updateCategoryCodeByPrefix success, oldCode={}, newCode={}", oldCode, newCode);
        } catch (Exception e) {
            // ES码重编失败不阻断数据库改名，数据库为准，重新索引后自愈
            logger.error("updateCategoryCodeByPrefix error, oldCode={}, newCode={}", oldCode, newCode, e);
        }
    }

    /**
     * 单索引分类字段局部更新
     * @param indexName 索引名
     * @param filterQuery 文档命中条件
     * @param categoryId 分类id
     * @param categoryCode 分类码
     */
    private void updateCategoryIndex(String indexName, Query filterQuery, Long categoryId, String categoryCode) {
        try {
            Map<String, JsonData> params = new HashMap<>();
            params.put("categoryId", JsonData.of(categoryId.longValue()));
            params.put("categoryCode", JsonData.of(categoryCode));
            client.updateByQuery(u -> u
                    .index(indexName)
                    .conflicts(Conflicts.Proceed)
                    .refresh(true)
                    .query(filterQuery)
                    .script(s -> s
                            .lang("painless")
                            .source("ctx._source.categoryId = params.categoryId; ctx._source.categoryCode = params.categoryCode")
                            .params(params)));
            logger.info("updateCategoryIndex success, index={}, categoryId={}", indexName, categoryId);
        } catch (Exception e) {
            // 单索引失败不阻断其余索引，数据库为准，重新索引后自愈
            logger.error("updateCategoryIndex error, index={}, categoryId={}", indexName, categoryId, e);
        }
    }

    /**
     * 入库QA
     * @param document 文档
     * @param chunkId 文档分块ID
     * @param parentContent 父块内容
     * @param vectorModelId 向量模型id
     */
    private void addQA(DocumentResult document, Long chunkId, String parentContent, Long vectorModelId) {
        try {
            ModelUsageSceneHolder.push(ModelUsageSceneEnum.QA_GENERATE);
            Map<String, Object> variables = Map.of("document", parentContent);
            Prompt prompt = PromptTemplateLoader.create("prompts/qa-prompt.txt", variables);
            ChatModel chatModel = getChatModel();
            String chat = chatModel.chat(prompt.text());
            List<Map<String, Object>> objects = JsonUtil.toMapList(chat);
            if (CollectionUtil.isEmpty(objects)) {
                return;
            }
            EmbeddingModel embeddingModel = getEmbeddingModel(vectorModelId);
            for (Map<String, Object> jsonObject : objects) {
                String question = MapUtil.getStringVal(jsonObject, "question");
                String answer = MapUtil.getStringVal(jsonObject, "answer");
                if (StringUtil.isBlank(question) || StringUtil.isBlank(answer)) {
                    continue;
                }
                Response<Embedding> qaResp = embeddingModel.embed(question);
                Long qaId = System.currentTimeMillis();
                Map<String, Object> qaData = new HashMap<>();
                qaData.put("id", qaId);
                qaData.put("chunkId", chunkId);
                qaData.put("prtId", document.getPrtId());
                qaData.put("documentType", document.getDocumentType());
                qaData.put("docId", document.getId());
                qaData.put("categoryId", document.getCategoryId() == null ? 0L : document.getCategoryId());
                qaData.put("categoryCode", document.getCategoryCode() == null ? "" : document.getCategoryCode());
                qaData.put("question", question);
                qaData.put("answer", answer);
                qaData.put("questionEmbedding", qaResp.content().vectorAsList());
                qaData.put("tenantId", document.getTenantId());
                qaData.put("deptId", document.getDeptId());
                qaData.put("createdBy", document.getCreatedBy());
                qaData.put("createdDt", document.getCreatedDt().getTime());
                qaData.put("updatedBy", document.getUpdatedBy());
                qaData.put("updatedDt", document.getUpdatedDt().getTime());
                IndexQuery qaQuery = new IndexQueryBuilder()
                        .withId(qaId.toString())
                        .withSource(JsonUtil.toString(qaData))
                        .build();
                elasticsearchOperations.index(qaQuery, IndexCoordinates.of(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME));
            }
        } catch (Exception e) {
            logger.error("indexQa error, chunkId={}", chunkId, e);
        } finally {
            ModelUsageSceneHolder.pop();
        }
    }

    /**
     * 根据文档ID删除历史的分片数据
     * @param docId 文档ID
     */
    private void deleteChunkByDocId(Long docId) {
        if (docId == null) {
            return;
        }
        try {
            Query docIdQuery = Query.of(q -> q.term(t -> t.field("docId").value(docId)));
            client.deleteByQuery(d -> d
                    .index(ESIndexName.DOCUMENT_CHUNK_INDEX_NAME)
                    .query(docIdQuery)
                    .ignoreUnavailable(true)
                    .refresh(true));
            logger.info("deleteChunkByDocId success, docId={}", docId);
        } catch (Exception e) {
            logger.error("deleteChunkByDocId error, docId={}", docId, e);
        }
    }

    /**
     * 根据文档ID删除历史的向量、QA数据
     * @param docId 文档ID
     */
    private void deleteVectorByDocId(Long docId) {
        if (docId == null) {
            return;
        }
        try {
            Query docIdQuery = Query.of(q -> q.term(t -> t.field("docId").value(docId)));
            client.deleteByQuery(d -> d
                    .index(ESIndexName.DOCUMENT_VECTOR_INDEX_NAME)
                    .query(docIdQuery)
                    .ignoreUnavailable(true)
                    .refresh(true));
            client.deleteByQuery(d -> d
                    .index(ESIndexName.DOCUMENT_QA_VECTOR_INDEX_NAME)
                    .query(docIdQuery)
                    .ignoreUnavailable(true)
                    .refresh(true));
            logger.info("deleteVectorByDocId success, docId={}", docId);
        } catch (Exception e) {
            logger.error("deleteVectorByDocId error, docId={}", docId, e);
        }
    }
}
