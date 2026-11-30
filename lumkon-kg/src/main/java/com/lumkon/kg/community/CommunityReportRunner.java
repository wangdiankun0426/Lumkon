package com.lumkon.kg.community;

import com.lumkon.common.bean.base.SessionHolder;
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
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.SessionContextUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.kg.KgCommunityDao;
import com.lumkon.dao.kg.KgEntityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.kg.KgRelationDao;
import com.lumkon.kg.store.KgCommunityVectorStore;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.prompt.PromptTemplateLoader;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.input.Prompt;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 图谱社区报告异步生成器，Leiden 分组后逐社区调模型综述并向量化
 */
@Service
public class CommunityReportRunner {
    private final static Logger logger = LoggerFactory.getLogger(CommunityReportRunner.class);
    @Autowired
    private KgGraphDao kgGraphDao;
    @Autowired
    private KgCommunityDao kgCommunityDao;
    @Autowired
    private KgEntityDao kgEntityDao;
    @Autowired
    private KgRelationDao kgRelationDao;
    @Autowired
    private KgGraphStore kgGraphStore;
    @Autowired
    private KgCommunityVectorStore kgCommunityVectorStore;
    @Autowired
    private ModelFactory modelFactory;
    @Autowired
    private RedisService redisService;
    /**
     * 生成锁时长，超时自动释放防止死锁
     */
    private static final long LOCK_TTL_MINUTES = 30L;
    /**
     * 生成报告的最小社区实体数
     */
    private static final int MIN_COMMUNITY_ENTITY = 2;
    /**
     * 社区主题名最大长度
     */
    private static final int MAX_TITLE_LENGTH = 128;

    /**
     * 异步生成社区报告，清旧报告后按社区分组逐个综述，单社区失败跳过不中断
     * @param graphId 图谱id
     * @param graph 图谱配置
     * @param snapshot 触发请求的会话快照
     */
    @Async("asyncTaskExecutor")
    public void execute(Long graphId, KgGraphResult graph, SessionSnapshot snapshot) {
        if (graphId == null || graph == null) {
            logger.warn("communityReport skipped, graphId={}", graphId);
            return;
        }
        String lockKey = ObjectCacheKey.KG_COMMUNITY_LOCK + graphId;
        boolean locked = redisService.setIfAbsent(lockKey, "1", LOCK_TTL_MINUTES, TimeUnit.MINUTES);
        if (!locked) {
            logger.warn("communityReport skipped, lock busy, graphId={}", graphId);
            return;
        }
        SessionContextUtil.apply(snapshot);
        TraceLogUtil.generateTrackId("community" + graphId);
        try {
            this.updateCommunityStatus(graphId, KgCommunityStatusEnum.RUNNING.getValue(), null);
            Long userId = SessionHolder.getCurrentUserId();
            kgCommunityDao.deleteByGraphId(graphId, userId);
            kgCommunityVectorStore.deleteByGraphId(graphId);
            Map<Integer, List<Long>> communities = kgGraphStore.findCommunities(graphId);
            Map<Long, KgEntityResult> entityMap = this.queryEntityMap(graphId);
            List<KgRelationResult> relationList = this.queryRelationList(graphId);
            int successCount = 0;
            for (Map.Entry<Integer, List<Long>> entry : communities.entrySet()) {
                List<Long> entityIds = entry.getValue();
                if (entityIds.size() < MIN_COMMUNITY_ENTITY) {
                    continue;
                }
                try {
                    boolean generated = this.generateOneCommunity(graphId, entry.getKey(), entityIds, entityMap, relationList, graph.getExtractModelId());
                    if (generated) {
                        successCount++;
                    }
                } catch (Exception e) {
                    logger.error("communityReport item error, graphId={}, communityId={}", graphId, entry.getKey(), e);
                }
            }
            if (successCount > 0) {
                Timestamp now = new Timestamp(System.currentTimeMillis());
                this.updateCommunityStatus(graphId, KgCommunityStatusEnum.GENERATED.getValue(), now);
            } else {
                this.updateCommunityStatus(graphId, KgCommunityStatusEnum.FAILED.getValue(), null);
            }
            logger.info("communityReport finished, graphId={}, communityCount={}, successCount={}", graphId, communities.size(), successCount);
        } catch (Exception e) {
            logger.error("communityReport error, graphId={}", graphId, e);
            this.updateCommunityStatus(graphId, KgCommunityStatusEnum.FAILED.getValue(), null);
        } finally {
            redisService.del(lockKey);
            SessionContextUtil.clear();
            TraceLogUtil.removeTrackId();
        }
    }

    /**
     * 更新图谱社区报告状态
     * @param graphId 图谱id
     * @param communityStatus 社区报告状态
     * @param communityDt 生成时间
     */
    private void updateCommunityStatus(Long graphId, Integer communityStatus, Timestamp communityDt) {
        KgGraph kgGraph = new KgGraph();
        kgGraph.setId(graphId);
        kgGraph.setCommunityStatus(communityStatus);
        kgGraph.setCommunityDt(communityDt);
        kgGraphDao.updateDBById(kgGraph);
    }

    /**
     * 查询图谱有效实体并按id建索引
     * @param graphId 图谱id
     * @return 实体索引
     */
    private Map<Long, KgEntityResult> queryEntityMap(Long graphId) {
        KgEntityQuery entityQuery = new KgEntityQuery();
        entityQuery.setGraphId(graphId);
        entityQuery.setStatus(StatusEnum.NORMAL.getValue());
        entityQuery.setPage(false);
        List<KgEntityResult> entityList = kgEntityDao.queryKgEntityList(entityQuery);
        Map<Long, KgEntityResult> entityMap = new HashMap<>();
        for (KgEntityResult entity : entityList) {
            entityMap.put(entity.getId(), entity);
        }
        return entityMap;
    }

    /**
     * 查询图谱有效关系列表
     * @param graphId 图谱id
     * @return 关系列表
     */
    private List<KgRelationResult> queryRelationList(Long graphId) {
        KgRelationQuery relationQuery = new KgRelationQuery();
        relationQuery.setGraphId(graphId);
        relationQuery.setStatus(StatusEnum.NORMAL.getValue());
        relationQuery.setPage(false);
        return kgRelationDao.queryKgRelationList(relationQuery);
    }

    /**
     * 生成单个社区报告，模型综述成功后落库并向量化
     * @param graphId 图谱id
     * @param communityId 社区编号
     * @param entityIds 社区实体id列表
     * @param entityMap 图谱实体索引
     * @param relationList 图谱关系列表
     * @param extractModelId 抽取模型id
     * @return 是否生成成功
     */
    private boolean generateOneCommunity(Long graphId, Integer communityId, List<Long> entityIds,
                                         Map<Long, KgEntityResult> entityMap, List<KgRelationResult> relationList, Long extractModelId) {
        Set<Long> communityEntityIds = new HashSet<>(entityIds);
        String entitiesText = this.buildEntitiesText(entityIds, entityMap);
        if (StringUtil.isBlank(entitiesText)) {
            return false;
        }
        String relationsText = this.buildRelationsText(communityEntityIds, entityMap, relationList);
        Map<String, Object> variables = new HashMap<>();
        variables.put("entities", entitiesText);
        variables.put("relations", relationsText);
        Prompt prompt = PromptTemplateLoader.create("prompts/kg-community-report.txt", variables);
        ChatModel chatModel = this.getChatModel(extractModelId);
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.KG_COMMUNITY_REPORT);
        String response;
        try {
            response = this.chatReport(chatModel, prompt);
        } finally {
            ModelUsageSceneHolder.pop();
        }
        Map<String, Object> reportMap = this.parseJsonObject(response);
        if (reportMap == null) {
            logger.warn("communityReport parse fail, graphId={}, communityId={}", graphId, communityId);
            return false;
        }
        String report = MapUtil.getStringVal(reportMap, "report");
        if (StringUtil.isBlank(report)) {
            logger.warn("communityReport blank report, graphId={}, communityId={}", graphId, communityId);
            return false;
        }
        String title = MapUtil.getStringVal(reportMap, "title");
        if (StringUtil.isBlank(title)) {
            title = "社区" + communityId;
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            title = title.substring(0, MAX_TITLE_LENGTH);
        }
        KgCommunity community = new KgCommunity();
        community.setGraphId(graphId);
        community.setCommunityId(communityId);
        community.setTitle(title);
        community.setReport(report);
        community.setEntityCount(entityIds.size());
        int count = kgCommunityDao.insertDB(community);
        if (count < 1) {
            return false;
        }
        kgCommunityVectorStore.vectorizeCommunity(community);
        return true;
    }

    /**
     * 构建社区实体文本
     * @param entityIds 社区实体id列表
     * @param entityMap 图谱实体索引
     * @return 实体文本
     */
    private String buildEntitiesText(List<Long> entityIds, Map<Long, KgEntityResult> entityMap) {
        List<String> lines = new ArrayList<>();
        for (Long entityId : entityIds) {
            KgEntityResult entity = entityMap.get(entityId);
            if (entity == null || StringUtil.isBlank(entity.getName())) {
                continue;
            }
            if (StringUtil.isNotBlank(entity.getDescription())) {
                lines.add(entity.getName() + "：" + entity.getDescription());
            } else {
                lines.add(entity.getName());
            }
        }
        return String.join("\n", lines);
    }

    /**
     * 构建社区内部关系文本，仅保留两端均在社区内的关系
     * @param communityEntityIds 社区实体id集合
     * @param entityMap 图谱实体索引
     * @param relationList 图谱关系列表
     * @return 关系文本
     */
    private String buildRelationsText(Set<Long> communityEntityIds, Map<Long, KgEntityResult> entityMap, List<KgRelationResult> relationList) {
        List<String> lines = new ArrayList<>();
        for (KgRelationResult relation : relationList) {
            boolean headIn = communityEntityIds.contains(relation.getHeadEntityId());
            boolean tailIn = communityEntityIds.contains(relation.getTailEntityId());
            if (!headIn || !tailIn) {
                continue;
            }
            KgEntityResult head = entityMap.get(relation.getHeadEntityId());
            KgEntityResult tail = entityMap.get(relation.getTailEntityId());
            if (head == null || tail == null) {
                continue;
            }
            String relationType = StringUtil.isBlank(relation.getRelationType()) ? "相关" : relation.getRelationType();
            lines.add(head.getName() + " -[" + relationType + "]-> " + tail.getName());
        }
        if (lines.isEmpty()) {
            return "无";
        }
        return String.join("\n", lines);
    }

    /**
     * 获取 ChatModel 实例，未配置抽取模型走默认
     * @param extractModelId 抽取模型id
     * @return ChatModel
     */
    private ChatModel getChatModel(Long extractModelId) {
        if (extractModelId == null) {
            return modelFactory.getDefaultNoThinkChatModel();
        }
        return modelFactory.getChatModel(extractModelId);
    }

    /**
     * 请求级 temperature=0 调模型，保证综述结果确定性
     * @param chatModel 模型
     * @param prompt 提示词
     * @return 模型回复文本
     */
    private String chatReport(ChatModel chatModel, Prompt prompt) {
        String text = prompt.text();
        UserMessage userMessage = UserMessage.from(text);
        OpenAiChatRequestParameters parameters = OpenAiChatRequestParameters.builder().temperature(0.0).build();
        ChatRequest request = ChatRequest.builder().messages(userMessage).parameters(parameters).build();
        ChatResponse chatResponse = chatModel.chat(request);
        AiMessage aiMessage = chatResponse.aiMessage();
        return aiMessage.text();
    }

    /**
     * 解析 LLM 返回的 JSON 对象，兼容代码块包裹
     * @param response LLM 响应文本
     * @return 动态map
     */
    private Map<String, Object> parseJsonObject(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }
        String trimmed = response.trim();
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf('\n');
            int end = trimmed.lastIndexOf("```");
            if (start > 0 && end > start) {
                trimmed = trimmed.substring(start + 1, end).trim();
            }
        }
        try {
            return JsonUtil.toMap(trimmed);
        } catch (Exception e) {
            logger.error("parseJsonObject fail, graphId response invalid", e);
            return null;
        }
    }
}