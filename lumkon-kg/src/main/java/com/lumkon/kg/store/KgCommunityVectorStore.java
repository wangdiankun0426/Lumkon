package com.lumkon.kg.store;

import com.lumkon.common.bean.kg.entity.KgCommunity;
import com.lumkon.common.bean.kg.query.KgCommunityQuery;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgCommunityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.constant.ESIndexName;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.elasticsearch.ESDataScope;
import com.lumkon.dao.kg.KgCommunityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.llm.model.factory.ModelFactory;
import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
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
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 知识图谱社区报告向量存储
 */
@Component
public class KgCommunityVectorStore {
    private final static Logger logger = LoggerFactory.getLogger(KgCommunityVectorStore.class);
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    @Autowired
    private ElasticsearchClient client;
    @Autowired
    private ModelFactory modelFactory;
    @Autowired
    private KgCommunityDao kgCommunityDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    /**
     * 语义召回候选数
     */
    private static final int NUM_CANDIDATES = 200;
    /**
     * 语义召回最低余弦相似度
     */
    private static final float MIN_SIMILARITY = 0.5f;

    /**
     * 向量化社区报告写入ES，租户与部门归属继承所属图谱
     * @param community 社区报告
     */
    public void vectorizeCommunity(KgCommunity community) {
        if (community == null || community.getId() == null) {
            return;
        }
        KgCommunityQuery communityQuery = new KgCommunityQuery();
        communityQuery.setId(community.getId());
        KgCommunityResult communityResult = kgCommunityDao.queryKgCommunity(communityQuery);
        if (communityResult == null) {
            return;
        }
        Long tenantId = null;
        Long deptId = null;
        KgGraphQuery graphQuery = new KgGraphQuery();
        graphQuery.setId(communityResult.getGraphId());
        KgGraphResult graphResult = kgGraphDao.queryKgGraph(graphQuery);
        if (graphResult != null) {
            tenantId = graphResult.getTenantId();
            deptId = graphResult.getDeptId();
        }
        try {
            ModelUsageSceneHolder.push(ModelUsageSceneEnum.KG_COMMUNITY_REPORT);
            String text = this.buildEmbeddingText(communityResult.getTitle(), communityResult.getReport());
            if (StringUtil.isBlank(text)) {
                return;
            }
            EmbeddingModel embeddingModel = modelFactory.getDefaultEmbeddingModel();
            Response<Embedding> embedResp = embeddingModel.embed(text);
            Map<String, Object> data = new HashMap<>();
            data.put("id", communityResult.getId());
            data.put("tenantId", tenantId);
            data.put("deptId", deptId);
            data.put("createdBy", communityResult.getCreatedBy());
            data.put("createdDt", communityResult.getCreatedDt().getTime());
            data.put("updatedBy", communityResult.getUpdatedBy());
            data.put("updatedDt", communityResult.getUpdatedDt().getTime());
            data.put("graphId", communityResult.getGraphId());
            data.put("title", communityResult.getTitle());
            data.put("report", communityResult.getReport());
            data.put("embedding", embedResp.content().vectorAsList());
            String source = JsonUtil.toString(data);
            IndexQuery query = new IndexQueryBuilder()
                    .withId(communityResult.getId().toString())
                    .withSource(source)
                    .build();
            elasticsearchOperations.index(query, IndexCoordinates.of(ESIndexName.KG_COMMUNITY_VECTOR_INDEX_NAME));
        } catch (Exception e) {
            logger.error("vectorizeCommunity error, communityId={}", community.getId(), e);
        } finally {
            ModelUsageSceneHolder.pop();
        }
    }

    /**
     * 按图谱ID删除全部社区报告向量数据
     * @param graphId 图谱ID
     */
    public void deleteByGraphId(Long graphId) {
        if (graphId == null) {
            return;
        }
        try {
            Query query = Query.of(q -> q.term(t -> t.field("graphId").value(graphId)));
            client.deleteByQuery(d -> d
                    .index(ESIndexName.KG_COMMUNITY_VECTOR_INDEX_NAME)
                    .query(query)
                    .ignoreUnavailable(true)
                    .refresh(true));
            logger.info("deleteByGraphId success, graphId={}", graphId);
        } catch (Exception e) {
            logger.error("deleteByGraphId error, graphId={}", graphId, e);
        }
    }

    /**
     * 语义检索社区报告
     * @param question 用户问题
     * @param graphIds 图谱ID列表
     * @param topK 召回数量
     * @return 社区报告列表
     */
    public List<KgCommunity> semanticSearch(String question, List<Long> graphIds, int topK) {
        List<KgCommunity> list = new ArrayList<>();
        if (StringUtil.isBlank(question)) {
            return list;
        }
        if (CollectionUtil.isEmpty(graphIds)) {
            return list;
        }
        if (topK <= 0) {
            return list;
        }
        try {
            ModelUsageSceneHolder.push(ModelUsageSceneEnum.RETRIEVE_VECTOR);
            EmbeddingModel embeddingModel = modelFactory.getDefaultEmbeddingModel();
            Response<Embedding> embedResp = embeddingModel.embed(question);
            Embedding embedding = embedResp.content();
            Query filter = this.graphIdFilter(graphIds);
            SearchRequest request = SearchRequest.of(b -> b
                    .index(ESIndexName.KG_COMMUNITY_VECTOR_INDEX_NAME)
                    .knn(k -> k
                            .field("embedding")
                            .queryVector(embedding.vectorAsList())
                            .k(topK)
                            .numCandidates(NUM_CANDIDATES)
                            .similarity(MIN_SIMILARITY)
                            .filter(filter))
                    .size(topK));
            SearchResponse<Map> response = client.search(request, Map.class);
            for (Hit<Map> hit : response.hits().hits()) {
                Map<String, Object> source = hit.source();
                if (source == null || source.get("id") == null) {
                    continue;
                }
                KgCommunity community = new KgCommunity();
                community.setId(((Number) source.get("id")).longValue());
                community.setGraphId(source.get("graphId") != null ? ((Number) source.get("graphId")).longValue() : null);
                community.setTitle((String) source.get("title"));
                community.setReport((String) source.get("report"));
                list.add(community);
            }
            logger.info("semanticSearch success, question={}, hit={}", question, list.size());
        } catch (Exception e) {
            logger.error("semanticSearch error, question={}", question, e);
        } finally {
            ModelUsageSceneHolder.pop();
        }
        return list;
    }

    /**
     * 构建向量化文本
     * @param title 社区主题名
     * @param report 社区综述报告
     * @return 向量化文本
     */
    private String buildEmbeddingText(String title, String report) {
        if (StringUtil.isNotBlank(title) && StringUtil.isNotBlank(report)) {
            return title + "：" + report;
        }
        return StringUtil.isNotBlank(title) ? title : report;
    }

    /**
     * 构造图谱范围过滤条件，恒含租户与数据权限
     * @param graphIds 图谱ID列表
     * @return 过滤Query
     */
    private Query graphIdFilter(List<Long> graphIds) {
        List<FieldValue> values = graphIds.stream()
                .map(id -> FieldValue.of(id.longValue()))
                .collect(Collectors.toList());
        Query scopeQuery = ESDataScope.scopeQuery();
        return Query.of(q -> q.bool(b -> {
            b.must(m -> m.terms(t -> t.field("graphId").terms(tv -> tv.value(values))));
            b.must(scopeQuery);
            return b;
        }));
    }
}