package com.lumkon.kg.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.query.KgEntityQuery;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgEntityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.kg.vo.KgEntityVO;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.LogOperate;
import com.lumkon.dao.kg.KgEntityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.kg.KgRelationDao;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.bean.llm.ModelUsageSceneHolder;
import com.lumkon.kg.service.IKgEntityService;
import com.lumkon.kg.store.KgVectorStore;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.manage.BaseService;
import com.lumkon.prompt.PromptTemplateLoader;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.input.Prompt;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lumkon.common.utils.BeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-07-22 15:30:00
 * 知识图谱实体服务实现
 */
@Service
@LogPrint
public class KgEntityServiceImpl extends BaseService<KgEntityQuery, KgEntityResult> implements IKgEntityService {
    private final static Logger logger = LoggerFactory.getLogger(KgEntityServiceImpl.class);
    /**
     * 单批送模型判重的实体上限
     */
    private static final int MAX_RESOLVE_BATCH = 80;
    @Autowired
    private KgEntityDao kgEntityDao;
    @Autowired
    private KgRelationDao kgRelationDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    @Autowired
    private KgGraphStore kgGraphStore;
    @Autowired
    private KgVectorStore kgVectorStore;
    @Autowired
    private ModelFactory modelFactory;

    /**
     * 新增实体
     * @param kgEntityVO 实体数据
     * @return 新增结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KG_ENTITY_INSERT)
    public ResultData<Void> createKgEntity(KgEntityVO kgEntityVO) {
        ResultData<Void> result = new ResultData<>();
        if (kgEntityVO == null || kgEntityVO.getGraphId() == null || StringUtil.isBlank(kgEntityVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KgGraphQuery graphQuery = new KgGraphQuery();
        graphQuery.setId(kgEntityVO.getGraphId());
        super.scopeTenant(graphQuery);
        KgGraphResult kgGraphResult = kgGraphDao.queryKgGraph(graphQuery);
        if (kgGraphResult == null) {
            result.setErrorCode(ErrorCodeEnum.KG_GRAPH_NOT_EXIST);
            return result;
        }
        KgEntity kgEntity = new KgEntity();
        BeanUtil.copyProperties(kgEntityVO, kgEntity);
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            kgEntity.setTenantId(SessionHolder.getCurrentTenantId());
        }
        if (kgEntity.getStatus() == null) {
            kgEntity.setStatus(StatusEnum.NORMAL.getValue());
        }
        if (kgEntity.getSourceId() == null) {
            kgEntity.setSourceId(SessionHolder.getCurrentUserId());
        }
        int count = kgEntityDao.insertDB(kgEntity);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        Long id = kgEntity.getId();
        // 同步写入 Neo4j 节点
        try {
            KgEntity node = new KgEntity();
            node.setId(id);
            node.setGraphId(kgEntity.getGraphId());
            node.setName(kgEntity.getName());
            node.setType(kgEntity.getType());
            node.setDescription(kgEntity.getDescription());
            kgGraphStore.upsertEntity(node);
        } catch (Exception e) {
            logger.error("createKgEntity kgGraphStore error, id={}", id, e);
        }
        // 同步向量化实体写入ES
        try {
            kgVectorStore.vectorizeEntity(kgEntity);
        } catch (Exception e) {
            logger.error("createKgEntity vectorize error, id={}", id, e);
        }
        result.setObjId(kgEntity.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改实体
     * @param kgEntityVO 实体数据
     * @return 修改结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KG_ENTITY_UPDATE)
    public ResultData<Void> updateKgEntity(KgEntityVO kgEntityVO) {
        ResultData<Void> result = new ResultData<>();
        if (kgEntityVO == null || kgEntityVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KgEntityQuery query = new KgEntityQuery();
        query.setId(kgEntityVO.getId());
        super.scopeTenant(query);
        KgEntityResult kgEntityResult = kgEntityDao.queryKgEntity(query);
        if (kgEntityResult == null) {
            result.setErrorCode(ErrorCodeEnum.KG_ENTITY_NOT_EXIST);
            return result;
        }
        KgEntity kgEntity = new KgEntity();
        BeanUtil.copyProperties(kgEntityVO, kgEntity);
        int count = kgEntityDao.updateDBById(kgEntity);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        // 同步更新 Neo4j 节点属性
        try {
            KgEntityResult latest = kgEntityDao.queryKgEntity(query);
            if (latest != null) {
                KgEntity node = new KgEntity();
                node.setId(latest.getId());
                node.setGraphId(latest.getGraphId());
                node.setName(latest.getName());
                node.setType(latest.getType());
                node.setDescription(latest.getDescription());
                kgGraphStore.upsertEntity(node);
            }
        } catch (Exception e) {
            logger.error("updateKgEntity kgGraphStore error, id={}", kgEntityVO.getId(), e);
        }
        // 同步重新向量化实体
        try {
            KgEntityResult latest = kgEntityDao.queryKgEntity(query);
            if (latest != null) {
                KgEntity latestEntity = new KgEntity();
                latestEntity.setId(latest.getId());
                latestEntity.setGraphId(latest.getGraphId());
                latestEntity.setName(latest.getName());
                latestEntity.setType(latest.getType());
                latestEntity.setDescription(latest.getDescription());
                kgVectorStore.vectorizeEntity(latestEntity);
            }
        } catch (Exception e) {
            logger.error("updateKgEntity vectorize error, id={}", kgEntityVO.getId(), e);
        }
        result.setObjId(kgEntityVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除实体
     * @param kgEntityVO 实体数据
     * @return 删除结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KG_ENTITY_DELETE)
    public ResultData<Void> deleteKgEntity(KgEntityVO kgEntityVO) {
        ResultData<Void> result = new ResultData<>();
        if (kgEntityVO == null || kgEntityVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KgEntityQuery query = new KgEntityQuery();
        query.setId(kgEntityVO.getId());
        super.scopeTenant(query);
        KgEntityResult kgEntityResult = kgEntityDao.queryKgEntity(query);
        if (kgEntityResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        KgEntity kgEntity = new KgEntity();
        kgEntity.setId(kgEntityVO.getId());
        int count = kgEntityDao.deleteDBById(kgEntity);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        // 同步删除 Neo4j 节点及其关联边
        try {
            kgGraphStore.deleteByEntityId(kgEntityVO.getId());
        } catch (Exception e) {
            logger.error("deleteKgEntity kgGraphStore error, id={}", kgEntityVO.getId(), e);
        }
        // 同步删除ES实体向量
        try {
            kgVectorStore.deleteEntityVector(kgEntityVO.getId());
        } catch (Exception e) {
            logger.error("deleteKgEntity vectorize error, id={}", kgEntityVO.getId(), e);
        }
        result.setObjId(kgEntityVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询实体
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public ResultData<PageResult<KgEntityResult>> pageKgEntityList(KgEntityQuery query) {
        ResultData<PageResult<KgEntityResult>> result = new ResultData<>();
        if (query == null) {
            query = new KgEntityQuery();
        }
        PageResult<KgEntityResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询实体详情
     * @param query 查询条件
     * @return 详情
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KG_ENTITY_DETAIL)
    public ResultData<KgEntityResult> queryKgEntityDetail(KgEntityQuery query) {
        ResultData<KgEntityResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        KgEntityResult kgEntityResult = kgEntityDao.queryKgEntity(query);
        if (kgEntityResult == null) {
            result.setErrorCode(ErrorCodeEnum.KG_ENTITY_NOT_EXIST);
            return result;
        }
        result.setData(kgEntityResult);
        result.setObjId(kgEntityResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 合并实体
     * @param mainEntityId 主实体 id
     * @param mergedEntityIds 被合并的实体 id 列表
     * @return 合并结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KG_ENTITY_MERGE)
    public ResultData<Void> mergeKgEntity(Long mainEntityId, List<Long> mergedEntityIds) {
        ResultData<Void> result = new ResultData<>();
        if (mainEntityId == null || CollectionUtil.isEmpty(mergedEntityIds)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KgEntityQuery mainQuery = new KgEntityQuery();
        mainQuery.setId(mainEntityId);
        super.scopeTenant(mainQuery);
        KgEntityResult mainEntity = kgEntityDao.queryKgEntity(mainQuery);
        if (mainEntity == null) {
            result.setErrorCode(ErrorCodeEnum.KG_ENTITY_NOT_EXIST);
            return result;
        }
        // 去重并排除主实体自身
        Set<Long> mergedIds = new HashSet<>();
        for (Long mergedId : mergedEntityIds) {
            if (mergedId != null && !mergedId.equals(mainEntityId)) {
                mergedIds.add(mergedId);
            }
        }
        if (mergedIds.isEmpty()) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 预校验被合并实体与主实体属于同一图谱
        for (Long mergedId : mergedIds) {
            KgEntityQuery mergedQuery = new KgEntityQuery();
            mergedQuery.setId(mergedId);
            KgEntityResult mergedEntity = kgEntityDao.queryKgEntity(mergedQuery);
            if (mergedEntity == null || !mainEntity.getGraphId().equals(mergedEntity.getGraphId())) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                return result;
            }
        }
        for (Long mergedId : mergedIds) {
            // 把被合并实体的关系引用转移到主实体
            kgRelationDao.updateHeadEntityId(mergedId, mainEntityId);
            kgRelationDao.updateTailEntityId(mergedId, mainEntityId);
            // 软删除被合并实体
            KgEntity entity = new KgEntity();
            entity.setId(mergedId);
            entity.setStatus(StatusEnum.ABNORMAL.getValue());
            int i = kgEntityDao.updateDBById(entity);
            // Neo4j 迁移关系并删除旧节点，保持双库一致
            try {
                kgGraphStore.migrateRelations(mainEntityId, mergedId);
            } catch (Exception e) {
                logger.error("mergeKgEntity kgGraphStore error, mergedId={}", mergedId, e);
            }
            // ES 同步清理旧实体向量
            try {
                kgVectorStore.deleteEntityVector(mergedId);
            } catch (Exception e) {
                logger.error("mergeKgEntity vectorize error, mergedId={}", mergedId, e);
            }
        }
        result.setObjId(mainEntityId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * LLM实体消解，按类型分批判定同义实体并直接合并
     * @param graphId 图谱 id
     * @return 消解报告
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KG_ENTITY_RESOLVE)
    public ResultData<Map<String, Object>> resolveKgEntity(Long graphId) {
        ResultData<Map<String, Object>> result = new ResultData<>();
        if (graphId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KgGraphQuery graphQuery = new KgGraphQuery();
        graphQuery.setId(graphId);
        super.scopeTenant(graphQuery);
        KgGraphResult kgGraphResult = kgGraphDao.queryKgGraph(graphQuery);
        if (kgGraphResult == null) {
            result.setErrorCode(ErrorCodeEnum.KG_GRAPH_NOT_EXIST);
            return result;
        }
        KgEntityQuery entityQuery = new KgEntityQuery();
        entityQuery.setGraphId(graphId);
        entityQuery.setStatus(StatusEnum.NORMAL.getValue());
        entityQuery.setPage(false);
        List<KgEntityResult> entityList = kgEntityDao.queryKgEntityList(entityQuery);
        List<Map<String, Object>> details = new ArrayList<>();
        Map<String, Object> report = new HashMap<>();
        report.put("details", details);
        if (entityList.size() < 2) {
            report.put("groupCount", 0);
            report.put("mergedCount", 0);
            result.setData(report);
            result.setObjId(graphId);
            result.setCode(ResultData.OK);
            return result;
        }
        ChatModel chatModel = this.getResolveChatModel(kgGraphResult.getExtractModelId());
        Map<String, List<KgEntityResult>> typeGroups = this.groupEntitiesByType(entityList);
        int groupCount = 0;
        int mergedCount = 0;
        for (List<KgEntityResult> typeEntities : typeGroups.values()) {
            List<List<KgEntityResult>> batches = this.splitResolveBatches(typeEntities);
            for (List<KgEntityResult> batch : batches) {
                if (batch.size() < 2) {
                    continue;
                }
                List<Map<String, Object>> groups = this.resolveBatch(chatModel, batch);
                Map<String, KgEntityResult> batchMap = this.buildEntityNameMap(batch);
                for (Map<String, Object> group : groups) {
                    int merged = this.mergeResolvedGroup(group, batchMap, details);
                    if (merged > 0) {
                        groupCount++;
                        mergedCount += merged;
                    }
                }
            }
        }
        report.put("groupCount", groupCount);
        report.put("mergedCount", mergedCount);
        logger.info("resolveKgEntity success, graphId={}, groupCount={}, mergedCount={}", graphId, groupCount, mergedCount);
        result.setData(report);
        result.setObjId(graphId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<KgEntityResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
        list.forEach(ke -> {
            ke.setStatusName(StatusEnum.indexOf(ke.getStatus()).getDesc());
        });
        Set<Long> graphIds = new HashSet<>();
        for (KgEntityResult ke : list) {
            if (ke.getGraphId() != null) {
                graphIds.add(ke.getGraphId());
            }
        }
        Map<Long, String> graphNameMap = new HashMap<>();
        if (!graphIds.isEmpty()) {
            KgGraphQuery graphQuery = new KgGraphQuery();
            graphQuery.setIds(new ArrayList<>(graphIds));
            List<KgGraphResult> graphList = kgGraphDao.queryKgGraphList(graphQuery);
            for (KgGraphResult graph : graphList) {
                graphNameMap.put(graph.getId(), graph.getName());
            }
        }
        list.forEach(ke -> ke.setGraphName(graphNameMap.get(ke.getGraphId())));
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(KgEntityQuery query) {
        return kgEntityDao.queryKgEntityCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<KgEntityResult> queryList(KgEntityQuery query) {
        return kgEntityDao.queryKgEntityList(query);
    }

    /**
     * 获取消解用 ChatModel
     * @param extractModelId 抽取模型 id
     * @return ChatModel
     */
    private ChatModel getResolveChatModel(Long extractModelId) {
        if (extractModelId == null) {
            return modelFactory.getDefaultNoThinkChatModel();
        }
        return modelFactory.getChatModel(extractModelId);
    }

    /**
     * 按实体类型分组
     * @param entityList 实体列表
     * @return 类型到实体列表的映射
     */
    private Map<String, List<KgEntityResult>> groupEntitiesByType(List<KgEntityResult> entityList) {
        Map<String, List<KgEntityResult>> groups = new LinkedHashMap<>();
        for (KgEntityResult entity : entityList) {
            String type = entity.getType();
            if (type == null) {
                type = "";
            }
            List<KgEntityResult> group = groups.get(type);
            if (group == null) {
                group = new ArrayList<>();
                groups.put(type, group);
            }
            group.add(entity);
        }
        return groups;
    }

    /**
     * 按单批上限切分实体批次
     * @param entityList 同类型实体列表
     * @return 批次列表
     */
    private List<List<KgEntityResult>> splitResolveBatches(List<KgEntityResult> entityList) {
        List<List<KgEntityResult>> batches = new ArrayList<>();
        for (int i = 0; i < entityList.size(); i += MAX_RESOLVE_BATCH) {
            int end = Math.min(i + MAX_RESOLVE_BATCH, entityList.size());
            List<KgEntityResult> sub = entityList.subList(i, end);
            List<KgEntityResult> batch = new ArrayList<>(sub);
            batches.add(batch);
        }
        return batches;
    }

    /**
     * 构建批次内名称到实体的映射
     * @param batch 实体批次
     * @return 名称映射
     */
    private Map<String, KgEntityResult> buildEntityNameMap(List<KgEntityResult> batch) {
        Map<String, KgEntityResult> map = new HashMap<>();
        for (KgEntityResult entity : batch) {
            map.putIfAbsent(entity.getName(), entity);
        }
        return map;
    }

    /**
     * 单批送模型判定同义实体组
     * @param chatModel 模型
     * @param batch 实体批次
     * @return 合并组列表
     */
    private List<Map<String, Object>> resolveBatch(ChatModel chatModel, List<KgEntityResult> batch) {
        StringBuilder builder = new StringBuilder();
        for (KgEntityResult entity : batch) {
            builder.append("- ").append(entity.getName());
            String type = entity.getType();
            if (StringUtil.isNotBlank(type)) {
                builder.append("（类型：").append(type).append("）");
            }
            String description = entity.getDescription();
            if (StringUtil.isNotBlank(description)) {
                builder.append("：").append(description);
            }
            builder.append('\n');
        }
        String entitiesText = builder.toString();
        Map<String, Object> variables = new HashMap<>();
        variables.put("entities", entitiesText);
        Prompt prompt = PromptTemplateLoader.create("prompts/kg-entity-resolve.txt", variables);
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.KG_RESOLVE);
        String response;
        try {
            response = this.chatResolve(chatModel, prompt);
        } catch (Exception e) {
            logger.error("resolveBatch chat error, batchSize={}", batch.size(), e);
            return new ArrayList<>();
        } finally {
            ModelUsageSceneHolder.pop();
        }
        List<Map<String, Object>> groups = this.parseJsonArray(response);
        if (groups == null) {
            return new ArrayList<>();
        }
        return groups;
    }

    /**
     * 请求级 temperature=0 调模型，保证消解判定确定性
     * @param chatModel 模型
     * @param prompt 提示词
     * @return 模型回复文本
     */
    private String chatResolve(ChatModel chatModel, Prompt prompt) {
        String text = prompt.text();
        UserMessage userMessage = UserMessage.from(text);
        OpenAiChatRequestParameters parameters = OpenAiChatRequestParameters.builder().temperature(0.0).build();
        ChatRequest request = ChatRequest.builder().messages(userMessage).parameters(parameters).build();
        ChatResponse chatResponse = chatModel.chat(request);
        AiMessage aiMessage = chatResponse.aiMessage();
        return aiMessage.text();
    }

    /**
     * 解析模型回复的 JSON 数组
     * @param response 模型回复
     * @return 数组列表，解析失败返回 null
     */
    private List<Map<String, Object>> parseJsonArray(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }
        String trimmed = response.trim();
        // 兼容 ```json ... ``` 代码块包裹
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf('\n');
            int end = trimmed.lastIndexOf("```");
            if (start > 0 && end > start) {
                trimmed = trimmed.substring(start + 1, end).trim();
            }
        }
        try {
            return JsonUtil.toMapList(trimmed);
        } catch (Exception e) {
            logger.error("parseJsonArray fail, response={}", response, e);
            return null;
        }
    }

    /**
     * 校验并执行单个合并组，名称必须命中本批实体
     * @param group 模型给出的合并组
     * @param batchMap 本批名称映射
     * @param details 报告明细列表
     * @return 实际合并的实体数
     */
    private int mergeResolvedGroup(Map<String, Object> group, Map<String, KgEntityResult> batchMap, List<Map<String, Object>> details) {
        String mainName = MapUtil.getStringVal(group, "main");
        if (StringUtil.isBlank(mainName)) {
            return 0;
        }
        KgEntityResult mainEntity = batchMap.get(mainName);
        if (mainEntity == null) {
            logger.warn("mergeResolvedGroup main not found, main={}", mainName);
            return 0;
        }
        Object mergedValue = group.get("merged");
        if (!(mergedValue instanceof List)) {
            return 0;
        }
        List<?> mergedNames = (List<?>) mergedValue;
        List<Long> mergedIds = new ArrayList<>();
        List<String> mergedNameList = new ArrayList<>();
        for (Object nameValue : mergedNames) {
            if (!(nameValue instanceof String)) {
                continue;
            }
            String mergedName = (String) nameValue;
            if (mergedName.equals(mainName)) {
                continue;
            }
            KgEntityResult mergedEntity = batchMap.get(mergedName);
            if (mergedEntity == null) {
                continue;
            }
            Long mergedId = mergedEntity.getId();
            if (mergedIds.contains(mergedId)) {
                continue;
            }
            mergedIds.add(mergedId);
            mergedNameList.add(mergedName);
        }
        if (mergedIds.isEmpty()) {
            return 0;
        }
        Long mainEntityId = mainEntity.getId();
        ResultData<Void> mergeResult = this.mergeKgEntity(mainEntityId, mergedIds);
        if (mergeResult.getCode() != ResultData.OK) {
            logger.warn("mergeResolvedGroup merge fail, main={}, code={}", mainName, mergeResult.getCode());
            return 0;
        }
        String reason = MapUtil.getStringVal(group, "reason");
        Map<String, Object> detail = new HashMap<>();
        detail.put("main", mainName);
        detail.put("merged", mergedNameList);
        detail.put("reason", reason);
        details.add(detail);
        return mergedIds.size();
    }
}
