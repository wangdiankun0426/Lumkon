package com.lumkon.task.service.impl;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionSnapshot;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.kg.dto.KgEntityTypeSchema;
import com.lumkon.common.bean.kg.dto.KgRelationTypeSchema;
import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.entity.KgRelation;
import com.lumkon.common.bean.kg.entity.RelationEdge;
import com.lumkon.common.bean.kg.query.KgEntityQuery;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.query.KgRelationQuery;
import com.lumkon.common.bean.kg.result.KgEntityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.kg.result.KgRelationResult;
import com.lumkon.common.constant.ESIndexName;
import com.lumkon.common.utils.*;
import com.lumkon.common.llm.ModelUsageSceneHolder;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dao.kg.KgEntityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.kg.KgRelationDao;
import com.lumkon.common.enums.DegradePointEnum;
import com.lumkon.common.enums.DocumentEventStatusEnum;
import com.lumkon.common.enums.KgSourceTypeEnum;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import com.lumkon.kb.store.KbVectorStore;
import com.lumkon.kg.store.KgVectorStore;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.task.service.IDocumentTaskService;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.input.Prompt;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.IndexQueryBuilder;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/12/7 下午11:24
 */
@Service
public class DocumentTaskServiceImpl implements IDocumentTaskService {
    private final static Logger logger = LoggerFactory.getLogger(DocumentTaskServiceImpl.class);
    /**
     * 默认实体类型 schema
     */
    private static final String DEFAULT_ENTITY_TYPES = "[{\"name\":\"人物\"},{\"name\":\"组织\"},{\"name\":\"地点\"},{\"name\":\"概念\"},{\"name\":\"事件\"}]";
    /**
     * 默认关系类型 schema
     */
    private static final String DEFAULT_RELATION_TYPES = "[{\"name\":\"相关\"},{\"name\":\"属于\"},{\"name\":\"位于\"},{\"name\":\"参与\"},{\"name\":\"产生\"}]";
    @Autowired
    private DocumentEventDao documentEventDao;
    @Autowired
    private ElasticsearchOperations elasticsearchOperations;
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private KbVectorStore kbVectorStore;
    @Autowired
    private KgEntityDao kgEntityDao;
    @Autowired
    private KgRelationDao kgRelationDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    @Autowired
    private ModelFactory modelFactory;
    @Autowired
    private KgGraphStore kgGraphStore;
    @Autowired
    private KgVectorStore kgVectorStore;
    private final Lock contentLock = new ReentrantLock();
    private final Lock indexLock = new ReentrantLock();
    private final Lock chunkLock = new ReentrantLock();
    private final Lock vectorLock = new ReentrantLock();
    private final Lock graphLock = new ReentrantLock();
    @Autowired
    private FileUtil fileUtil;
    @Autowired
    private OCRUtil ocrUtil;
    @Autowired
    private DegradeMetricsCollector degradeMetricsCollector;

    /**
     * 文档内容任务
     *
     * @return  异步返回结果，包含操作是否成功的状态信息
     */
    @Override
    @Async("asyncTaskExecutor")
    public CompletableFuture<ResultData<Void>> executeContentTask() {
        ResultData<Void> result = new ResultData<>();
        if (contentLock.tryLock()) {
            try {
                logger.info("executeContentTask start");
                DocumentEventQuery eventQuery = new DocumentEventQuery();
                eventQuery.setContentStatus(DocumentEventStatusEnum.PENDING.getValue());
                List<DocumentEventResult> documentEventList = documentEventDao.queryDocumentEventList(eventQuery);
                if (CollectionUtil.isEmpty(documentEventList)) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                Map<Long, DocumentResult> docMap =  this.convertDocumentMap(documentEventList);
                if (docMap == null) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                for (DocumentEventResult documentEventResult : documentEventList) {
                    Long docId = documentEventResult.getDocId();
                    if (!docMap.containsKey(docId)) {
                        DocumentEvent documentEvent = new DocumentEvent();
                        documentEvent.setId(documentEventResult.getId());
                        documentEvent.setContentStatus(DocumentEventStatusEnum.FAIL.getValue());
                        documentEvent.setContentRemark("文档不存在");
                        documentEvent.setUpdatedBy(101L);
                        documentEventDao.updateDBById(documentEvent);
                        continue;
                    }
                    DocumentResult documentResult = docMap.get(docId);
                    String filePath = documentResult.getPath();
                    String txtPath;
                    if (this.isImageFile(filePath)) {
                        txtPath = this.describeImage(filePath);
                    } else {
                        txtPath = fileUtil.convertToTxt(filePath);
                    }
                    DocumentEvent documentEvent = new DocumentEvent();
                    documentEvent.setId(documentEventResult.getId());
                    if (StringUtil.isBlank(txtPath)) {
                        documentEvent.setContentStatus(DocumentEventStatusEnum.FAIL.getValue());
                        documentEvent.setContentRemark("提取文档内容失败");
                    } else {
                        File file = new File(txtPath);
                        if (!file.exists()) {
                            documentEvent.setContentStatus(DocumentEventStatusEnum.FAIL.getValue());
                            documentEvent.setContentRemark("提取文档内容失败");
                        } else {
                            documentEvent.setContentStatus(DocumentEventStatusEnum.SUCCESS.getValue());
                            documentEvent.setContentRemark("索引创建成功");
                        }
                    }
                    documentEvent.setUpdatedBy(101L);
                    documentEventDao.updateDBById(documentEvent);
                }
                result.setCode(ResultData.OK);
                logger.info("executeContentTask success");
            } catch (Exception e) {
                logger.error("executeContentTask error", e);
            } finally {
                contentLock.unlock();
            }
        } else {
            logger.warn("executeContentTask is already running, skipping this execution.");
        }
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 创建文档索引任务
     *
     * @return 异步返回结果，包含操作是否成功的状态信息
     */
    @Override
    @Async("asyncTaskExecutor")
    public CompletableFuture<ResultData<Void>> executeIndexTask() {
        ResultData<Void> result = new ResultData<>();
        if (indexLock.tryLock()) {
            try {
                logger.info("executeIndexTask start");
                DocumentEventQuery eventQuery = new DocumentEventQuery();
                eventQuery.setNoContentStatus(DocumentEventStatusEnum.PENDING.getValue());
                eventQuery.setIndexStatus(DocumentEventStatusEnum.PENDING.getValue());
                List<DocumentEventResult> documentEventList = documentEventDao.queryDocumentEventList(eventQuery);
                if (CollectionUtil.isEmpty(documentEventList)) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                Map<Long, DocumentResult> docMap = this.convertDocumentMap(documentEventList);
                if (docMap == null) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                for (DocumentEventResult documentEventResult : documentEventList) {
                    Long docId = documentEventResult.getDocId();
                    if (!docMap.containsKey(docId)) {
                        DocumentEvent documentEvent = new DocumentEvent();
                        documentEvent.setId(documentEventResult.getId());
                        documentEvent.setIndexStatus(DocumentEventStatusEnum.FAIL.getValue());
                        documentEvent.setIndexRemark("文档不存在");
                        documentEvent.setUpdatedBy(101L);
                        documentEventDao.updateDBById(documentEvent);
                        continue;
                    }
                    DocumentResult documentResult = docMap.get(docId);
                    Map<String, Object> document = new HashMap<>();
                    document.put("id", documentResult.getId());
                    document.put("prtId", documentResult.getPrtId());
                    document.put("documentType", documentResult.getDocumentType());
                    document.put("categoryId", documentResult.getCategoryId() == null ? 0L : documentResult.getCategoryId());
                    document.put("categoryCode", documentResult.getCategoryCode() == null ? "" : documentResult.getCategoryCode());
                    document.put("name", documentResult.getName());
                    document.put("ext", documentResult.getExt());
                    document.put("ownerId", documentResult.getOwnerId());
                    document.put("size", documentResult.getSize());
                    document.put("sizeStr", documentResult.getSizeStr());
                    String content = "";
                    String filePath = documentResult.getPath();
                    String txtPath = fileUtil.generateTxtFile(filePath);
                    ResultData<String> txtData = TextUtil.getFromText(txtPath, true);
                    if (txtData.getCode() == ResultData.OK) {
                        content = txtData.getData();
                    }
                    document.put("content", content);
                    document.put("tenantId", documentResult.getTenantId());
                    document.put("deptId", documentResult.getDeptId());
                    document.put("createdBy", documentResult.getCreatedBy());
                    document.put("createdDt", documentResult.getCreatedDt().getTime());
                    document.put("updatedBy", documentResult.getUpdatedBy());
                    document.put("updatedDt", documentResult.getUpdatedDt().getTime());
                    this.createOrUpdateDocument(docId.toString(), document);
                    DocumentEvent documentEvent = new DocumentEvent();
                    documentEvent.setId(documentEventResult.getId());
                    documentEvent.setIndexStatus(DocumentEventStatusEnum.SUCCESS.getValue());
                    documentEvent.setIndexRemark("索引创建成功");
                    documentEvent.setUpdatedBy(101L);
                    documentEventDao.updateDBById(documentEvent);
                }
                result.setCode(ResultData.OK);
                logger.info("executeIndexTask success");
            } catch (Exception e) {
                logger.error("executeIndexTask error", e);
            } finally {
                indexLock.unlock();
            }
        } else {
            logger.warn("executeIndexTask is already running, skipping this execution.");
        }
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 文档分块任务
     * @return 异步返回结果，包含操作是否成功的状态信息
     */
    @Override
    @Async("asyncTaskExecutor")
    public CompletableFuture<ResultData<Void>> executeChunkTask() {
        ResultData<Void> result = new ResultData<>();
        if (chunkLock.tryLock()) {
            try {
                logger.info("executeChunkTask start");
                DocumentEventQuery eventQuery = new DocumentEventQuery();
                eventQuery.setNoContentStatus(DocumentEventStatusEnum.PENDING.getValue());
                eventQuery.setChunkStatus(DocumentEventStatusEnum.PENDING.getValue());
                List<DocumentEventResult> documentEventList = documentEventDao.queryDocumentEventList(eventQuery);
                if (CollectionUtil.isEmpty(documentEventList)) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                Map<Long, DocumentResult> docMap = this.convertDocumentMap(documentEventList);
                if (docMap == null) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                for (DocumentEventResult documentEventResult : documentEventList) {
                    Long docId = documentEventResult.getDocId();
                    if (!docMap.containsKey(docId)) {
                        DocumentEvent documentEvent = new DocumentEvent();
                        documentEvent.setId(documentEventResult.getId());
                        documentEvent.setChunkStatus(DocumentEventStatusEnum.FAIL.getValue());
                        documentEvent.setChunkRemark("文档不存在");
                        documentEvent.setUpdatedBy(101L);
                        documentEventDao.updateDBById(documentEvent);
                        continue;
                    }
                    DocumentResult documentResult = docMap.get(docId);
                    String content = null;
                    String filePath = documentResult.getPath();
                    String txtPath = fileUtil.generateTxtFile(filePath);
                    ResultData<String> txtData = TextUtil.getFromText(txtPath, true);
                    if (txtData.getCode() == ResultData.OK) {
                        content = txtData.getData();
                    }
                    if (StringUtil.isBlank(content)) {
                        DocumentEvent documentEvent = new DocumentEvent();
                        documentEvent.setId(documentEventResult.getId());
                        documentEvent.setChunkStatus(DocumentEventStatusEnum.FAIL.getValue());
                        documentEvent.setChunkRemark("文档内容不存在");
                        documentEvent.setUpdatedBy(101L);
                        documentEventDao.updateDBById(documentEvent);
                        continue;
                    }
                    kbVectorStore.addChunk(documentResult, content);
                    DocumentEvent documentEvent = new DocumentEvent();
                    documentEvent.setId(documentEventResult.getId());
                    documentEvent.setChunkStatus(DocumentEventStatusEnum.SUCCESS.getValue());
                    documentEvent.setChunkRemark("分块成功");
                    documentEvent.setUpdatedBy(101L);
                    documentEventDao.updateDBById(documentEvent);
                }
                result.setCode(ResultData.OK);
                logger.info("executeChunkTask success");
            } catch (Exception e) {
                logger.error("executeChunkTask error", e);
            } finally {
                chunkLock.unlock();
            }
        } else {
            logger.warn("executeChunkTask is already running, skipping this execution.");
        }
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 文档向量化任务
     * @return 异步返回结果，包含操作是否成功的状态信息
     */
    @Override
    @Async("asyncTaskExecutor")
    public CompletableFuture<ResultData<Void>> executeVectorTask() {
        ResultData<Void> result = new ResultData<>();
        if (vectorLock.tryLock()) {
            try {
                logger.info("executeVectorTask start");
                DocumentEventQuery eventQuery = new DocumentEventQuery();
                eventQuery.setNoChunkStatus(DocumentEventStatusEnum.PENDING.getValue());
                eventQuery.setVectorStatus(DocumentEventStatusEnum.PENDING.getValue());
                List<DocumentEventResult> documentEventList = documentEventDao.queryDocumentEventList(eventQuery);
                if (CollectionUtil.isEmpty(documentEventList)) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                Map<Long, DocumentResult> docMap = this.convertDocumentMap(documentEventList);
                if (docMap == null) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                for (DocumentEventResult documentEventResult : documentEventList) {
                    Long docId = documentEventResult.getDocId();
                    if (!docMap.containsKey(docId)) {
                        DocumentEvent documentEvent = new DocumentEvent();
                        documentEvent.setId(documentEventResult.getId());
                        documentEvent.setVectorStatus(DocumentEventStatusEnum.FAIL.getValue());
                        documentEvent.setVectorRemark("文档不存在");
                        documentEvent.setUpdatedBy(101L);
                        documentEventDao.updateDBById(documentEvent);
                        continue;
                    }
                    DocumentResult documentResult = docMap.get(docId);
                    SessionSnapshot snapshot = this.buildDocumentSnapshot(documentResult);
                    SessionContextUtil.runWith(snapshot, () -> kbVectorStore.addVector(documentResult));
                    DocumentEvent documentEvent = new DocumentEvent();
                    documentEvent.setId(documentEventResult.getId());
                    documentEvent.setVectorStatus(DocumentEventStatusEnum.SUCCESS.getValue());
                    documentEvent.setVectorRemark("向量化成功");
                    documentEvent.setUpdatedBy(101L);
                    documentEventDao.updateDBById(documentEvent);
                }
                result.setCode(ResultData.OK);
                logger.info("executeVectorTask success");
            } catch (Exception e) {
                logger.error("executeVectorTask error", e);
            } finally {
                vectorLock.unlock();
            }
        } else {
            logger.warn("executeVectorTask is already running, skipping this execution.");
        }
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 知识图谱构建任务
     * @return 异步返回结果，包含操作是否成功的状态信息
     */
    @Override
    @Async("asyncTaskExecutor")
    public CompletableFuture<ResultData<Void>> executeGraphTask() {
        ResultData<Void> result = new ResultData<>();
        if (graphLock.tryLock()) {
            try {
                logger.info("executeGraphTask start");
                DocumentEventQuery eventQuery = new DocumentEventQuery();
                eventQuery.setNoChunkStatus(DocumentEventStatusEnum.PENDING.getValue());
                eventQuery.setGraphStatus(DocumentEventStatusEnum.PENDING.getValue());
                List<DocumentEventResult> documentEventList = documentEventDao.queryDocumentEventList(eventQuery);
                if (CollectionUtil.isEmpty(documentEventList)) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                Map<Long, DocumentResult> docMap = this.convertDocumentMap(documentEventList);
                if (docMap == null) {
                    result.setCode(ResultData.OK);
                    return CompletableFuture.completedFuture(result);
                }
                for (DocumentEventResult documentEventResult : documentEventList) {
                    Long docId = documentEventResult.getDocId();
                    if (!docMap.containsKey(docId)) {
                        this.updateGraphStatus(documentEventResult.getId(), DocumentEventStatusEnum.FAIL.getValue(), "文档不存在");
                        continue;
                    }
                    DocumentResult documentResult = docMap.get(docId);
                    SessionSnapshot snapshot = this.buildDocumentSnapshot(documentResult);
                    SessionContextUtil.runWith(snapshot,
                            () -> this.processDocumentEvent(documentEventResult.getId(), documentResult));
                }
                result.setCode(ResultData.OK);
                logger.info("executeGraphTask success");
            } catch (Exception e) {
                logger.error("executeGraphTask error", e);
            } finally {
                graphLock.unlock();
            }
        } else {
            logger.warn("executeGraphTask is already running, skipping this execution.");
        }
        return CompletableFuture.completedFuture(result);
    }

    /**
     * 处理单个文档事件，分块抽取实体与关系并写入存储
     * @param eventId 文档事件 id
     * @param documentResult 文档信息
     */
    private void processDocumentEvent(Long eventId, DocumentResult documentResult) {
        Long docId = documentResult.getId();
        Long graphId = documentResult.getPrtId();
        if (graphId == null || graphId <= 0) {
            this.updateGraphStatus(eventId, DocumentEventStatusEnum.FAIL.getValue(), "图谱id为空");
            return;
        }
        KgGraphResult kgGraphResult = this.queryKgGraph(graphId);
        if (kgGraphResult == null) {
            this.updateGraphStatus(eventId, DocumentEventStatusEnum.FAIL.getValue(), "图谱不存在");
            return;
        }
        List<String> chunks = kbVectorStore.queryParentChunkContents(docId);
        if (CollectionUtil.isEmpty(chunks)) {
            this.updateGraphStatus(eventId, DocumentEventStatusEnum.FAIL.getValue(), "分块数据不存在");
            return;
        }
        try {
            // 预载图谱存量实体与关系键，跨文档同名复用、同三元组不重复落库
            Map<String, KgEntityResult> existingEntityMap = this.queryExistingEntityMap(graphId);
            Set<String> existingRelationKeys = this.queryExistingRelationKeys(graphId);
            // 分块抽取实体，按名称去重累加
            Map<String, KgEntity> entityMap = new LinkedHashMap<>();
            int entityFailCount = 0;
            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                try {
                    List<KgEntity> chunkEntities = this.extractEntities(chunk, kgGraphResult.getEntityTypes(), kgGraphResult.getExtractModelId());
                    for (KgEntity entity : chunkEntities) {
                        if (entity == null || StringUtil.isBlank(entity.getName())) {
                            continue;
                        }
                        entityMap.putIfAbsent(entity.getName(), entity);
                    }
                } catch (Exception e) {
                    entityFailCount++;
                    logger.error("extractEntities chunk error, docId={}, chunkIndex={}/total={}", docId, i, chunks.size(), e);
                }
            }
            if (entityMap.isEmpty() && entityFailCount == chunks.size()) {
                this.updateGraphStatus(eventId, DocumentEventStatusEnum.FAIL.getValue(), "抽取实体失败");
                return;
            }
            // 同名命中存量实体复用 id，仅新增实体入库
            List<KgEntity> entities = new ArrayList<>(entityMap.values());
            int reusedCount = this.mergeExistingEntities(entities, existingEntityMap);
            List<KgEntity> newEntities = new ArrayList<>();
            for (KgEntity entity : entities) {
                if (entity.getId() == null) {
                    newEntities.add(entity);
                }
            }
            this.saveEntities(newEntities, graphId, docId);
            if (reusedCount > 0) {
                logger.info("processDocumentEvent entity reused, docId={}, reusedCount={}", docId, reusedCount);
            }
            // 分块抽取关系，按头尾实体+关系类型去重累加
            Map<String, KgRelation> relationMap = new LinkedHashMap<>();
            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                try {
                    List<KgRelation> chunkRelations = this.extractRelations(chunk, entities, kgGraphResult.getRelationTypes(), kgGraphResult.getExtractModelId());
                    for (KgRelation relation : chunkRelations) {
                        if (relation == null || relation.getHeadEntityId() == null || relation.getTailEntityId() == null) {
                            continue;
                        }
                        String key = relation.getHeadEntityId() + "_" + relation.getTailEntityId() + "_" + relation.getRelationType();
                        relationMap.putIfAbsent(key, relation);
                    }
                } catch (Exception e) {
                    logger.error("extractRelations chunk error, docId={}, chunkIndex={}/total={}", docId, i, chunks.size(), e);
                }
            }
            // 命中存量三元组的关系跳过，其余持久化
            List<KgRelation> relations = new ArrayList<>(relationMap.values());
            int skippedCount = this.filterExistingRelations(relations, existingRelationKeys);
            this.saveRelations(relations, graphId, docId, documentResult.getTenantId());
            if (skippedCount > 0) {
                logger.info("processDocumentEvent relation skipped, docId={}, skippedCount={}", docId, skippedCount);
            }
            String remark = String.format("构建知识图谱成功,分块%d,实体%d,关系%d", chunks.size(), entities.size(), relations.size());
            this.updateGraphStatus(eventId, DocumentEventStatusEnum.SUCCESS.getValue(), remark);
        } catch (Exception e) {
            logger.error("processDocumentEvent error, docId={}", docId, e);
            String remark = e.getMessage() == null ? "构建知识图谱异常" : e.getMessage();
            this.updateGraphStatus(eventId, DocumentEventStatusEnum.FAIL.getValue(), remark);
        }
    }

    /**
     * 从文本中抽取实体
     * @param text 原始文本
     * @param entityTypes 实体类型 schema
     * @param extractModelId 抽取模型 id
     * @return 实体列表
     */
    private List<KgEntity> extractEntities(String text, String entityTypes, Long extractModelId) {
        List<KgEntity> list = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return list;
        }
        String types = (entityTypes == null || entityTypes.isBlank()) ? DEFAULT_ENTITY_TYPES : entityTypes;
        List<KgEntityTypeSchema> typeSchemas = KgSchemaUtil.parseEntityTypes(types);
        if (CollectionUtil.isEmpty(typeSchemas)) {
            typeSchemas = KgSchemaUtil.parseEntityTypes(DEFAULT_ENTITY_TYPES);
        }
        String typesText = KgSchemaUtil.buildEntityTypesText(typeSchemas);
        Set<String> validTypes = new HashSet<>();
        for (KgEntityTypeSchema schema : typeSchemas) {
            validTypes.add(schema.getName());
        }
        Map<String, Object> variables = new HashMap<>();
        variables.put("entityTypes", typesText);
        variables.put("document", text);
        Prompt prompt = com.lumkon.prompt.PromptTemplateLoader.create("prompts/kg-entity-extract.txt", variables);
        ChatModel chatModel = this.getChatModel(extractModelId);
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.KG_EXTRACT);
        String response;
        try {
            response = this.chatExtract(chatModel, prompt);
        } finally {
            ModelUsageSceneHolder.pop();
        }
        List<KgEntity> entities = this.parseEntities(response, text, validTypes);
        logger.info("extractEntities success, count={}", entities.size());
        return entities;
    }

    /**
     * 从文本中抽取实体间关系
     * @param text 原始文本
     * @param entities 已抽取的实体列表
     * @param relationTypes 关系类型 schema
     * @param extractModelId 抽取模型 id
     * @return 关系列表
     */
    private List<KgRelation> extractRelations(String text, List<KgEntity> entities, String relationTypes, Long extractModelId) {
        List<KgRelation> list = new ArrayList<>();
        if (text == null || text.isBlank() || entities == null || entities.isEmpty()) {
            return list;
        }
        String types = (relationTypes == null || relationTypes.isBlank()) ? DEFAULT_RELATION_TYPES : relationTypes;
        List<KgRelationTypeSchema> relationSchemas = KgSchemaUtil.parseRelationTypes(types);
        if (CollectionUtil.isEmpty(relationSchemas)) {
            relationSchemas = KgSchemaUtil.parseRelationTypes(DEFAULT_RELATION_TYPES);
        }
        String typesText = KgSchemaUtil.buildRelationTypesText(relationSchemas);
        String entityListText = entities.stream()
                .map(e -> e.getName() + "(" + (e.getType() == null ? "未分类" : e.getType()) + ")")
                .collect(Collectors.joining("、"));
        Map<String, Object> variables = new HashMap<>();
        variables.put("relationTypes", typesText);
        variables.put("entities", entityListText);
        variables.put("document", text);
        Prompt prompt = com.lumkon.prompt.PromptTemplateLoader.create("prompts/kg-relation-extract.txt", variables);
        ChatModel chatModel = this.getChatModel(extractModelId);
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.KG_EXTRACT);
        String response;
        try {
            response = this.chatExtract(chatModel, prompt);
        } finally {
            ModelUsageSceneHolder.pop();
        }
        Map<String, KgEntity> entityMap = entities.stream()
                .collect(Collectors.toMap(KgEntity::getName, e -> e, (a, b) -> a));
        List<KgRelation> relations = this.parseRelations(response, entityMap, text, relationSchemas);
        logger.info("extractRelations success, count={}", relations.size());
        return relations;
    }

    /**
     * 获取 ChatModel 实例
     * @param extractModelId 抽取模型 id
     * @return ChatModel
     */
    private ChatModel getChatModel(Long extractModelId) {
        if (extractModelId == null) {
            return modelFactory.getDefaultNoThinkChatModel();
        }
        return modelFactory.getChatModel(extractModelId);
    }

    /**
     * 请求级 temperature=0 调模型，保证抽取结果确定性
     * @param chatModel 模型
     * @param prompt 提示词
     * @return 模型回复文本
     */
    private String chatExtract(ChatModel chatModel, Prompt prompt) {
        String text = prompt.text();
        UserMessage userMessage = UserMessage.from(text);
        OpenAiChatRequestParameters parameters = OpenAiChatRequestParameters.builder().temperature(0.0).build();
        ChatRequest request = ChatRequest.builder().messages(userMessage).parameters(parameters).build();
        ChatResponse chatResponse = chatModel.chat(request);
        AiMessage aiMessage = chatResponse.aiMessage();
        return aiMessage.text();
    }

    /**
     * 解析 LLM 返回的实体 JSON，evidence 回验不通过或类型越界的实体丢弃
     * @param response LLM 响应文本
     * @param sourceText 抽取源文本
     * @param validTypes 合法实体类型名集合，null 表示不校验
     * @return 实体列表
     */
    private List<KgEntity> parseEntities(String response, String sourceText, Set<String> validTypes) {
        List<KgEntity> list = new ArrayList<>();
        List<Map<String, Object>> array = this.parseJsonArray(response);
        if (array == null) {
            return list;
        }
        String normalizedSource = this.normalizeText(sourceText);
        int rejected = 0;
        for (Map<String, Object> obj : array) {
            if (obj == null) {
                continue;
            }
            String name = MapUtil.getStringVal(obj, "name");
            if (name == null || name.isBlank()) {
                continue;
            }
            String evidence = MapUtil.getStringVal(obj, "evidence");
            if (!this.matchEvidence(evidence, normalizedSource)) {
                rejected++;
                logger.info("kg evidence rejected, type=entity, name={}", name);
                continue;
            }
            String type = MapUtil.getStringVal(obj, "type");
            if (validTypes != null && !validTypes.contains(type)) {
                rejected++;
                logger.info("kg schema rejected, type=entity, reason=typeOutOfRange, name={}", name);
                continue;
            }
            KgEntity entity = new KgEntity();
            entity.setName(name);
            entity.setType(type);
            entity.setDescription(MapUtil.getStringVal(obj, "description"));
            entity.setStatus(StatusEnum.NORMAL.getValue());
            list.add(entity);
        }
        if (rejected > 0) {
            logger.info("parseEntities filtered, kept={}, rejected={}", list.size(), rejected);
        }
        return list;
    }

    /**
     * 解析 LLM 返回的关系 JSON，evidence 回验不通过、类型越界或端点不匹配的关系丢弃
     * @param response LLM 响应文本
     * @param entityMap 实体名称到实体的映射
     * @param sourceText 抽取源文本
     * @param relationSchemas 关系类型 schema 列表，null 表示不校验
     * @return 关系列表
     */
    private List<KgRelation> parseRelations(String response, Map<String, KgEntity> entityMap, String sourceText, List<KgRelationTypeSchema> relationSchemas) {
        List<KgRelation> list = new ArrayList<>();
        List<Map<String, Object>> array = this.parseJsonArray(response);
        if (array == null) {
            return list;
        }
        Map<String, KgRelationTypeSchema> schemaMap = new HashMap<>();
        if (relationSchemas != null) {
            for (KgRelationTypeSchema schema : relationSchemas) {
                schemaMap.put(schema.getName(), schema);
            }
        }
        String normalizedSource = this.normalizeText(sourceText);
        int rejected = 0;
        for (Map<String, Object> obj : array) {
            if (obj == null) {
                continue;
            }
            String head = MapUtil.getStringVal(obj, "head");
            String tail = MapUtil.getStringVal(obj, "tail");
            String relationType = MapUtil.getStringVal(obj, "relationType");
            if (head == null || tail == null || relationType == null) {
                continue;
            }
            String evidence = MapUtil.getStringVal(obj, "evidence");
            if (!this.matchEvidence(evidence, normalizedSource)) {
                rejected++;
                logger.info("kg evidence rejected, type=relation, head={}, tail={}", head, tail);
                continue;
            }
            KgEntity headEntity = entityMap.get(head);
            KgEntity tailEntity = entityMap.get(tail);
            if (headEntity == null || tailEntity == null) {
                continue;
            }
            KgRelationTypeSchema schema = schemaMap.get(relationType);
            if (relationSchemas != null && schema == null) {
                rejected++;
                logger.info("kg schema rejected, type=relation, reason=typeOutOfRange, head={}, tail={}, relationType={}", head, tail, relationType);
                continue;
            }
            if (schema != null) {
                String headType = headEntity.getType();
                String tailType = tailEntity.getType();
                boolean matched = this.matchRelationEndpoints(schema, headType, tailType);
                if (!matched) {
                    rejected++;
                    boolean reversed = this.isDirectionReversed(schema, headType, tailType);
                    String reason = reversed ? "directionReversed" : "endpointMismatch";
                    logger.info("kg schema rejected, type=relation, reason={}, head={}, tail={}, relationType={}", reason, head, tail, relationType);
                    continue;
                }
            }
            KgRelation relation = new KgRelation();
            relation.setHeadEntityId(headEntity.getId());
            relation.setTailEntityId(tailEntity.getId());
            relation.setRelationType(relationType);
            Double weight = MapUtil.getDoubleVal(obj, "weight", null);
            relation.setWeight(weight == null ? 1.0 : weight);
            relation.setConfidence(MapUtil.getDoubleVal(obj, "confidence", null));
            relation.setSourceType(KgSourceTypeEnum.LLM.getValue());
            relation.setStatus(StatusEnum.NORMAL.getValue());
            list.add(relation);
        }
        if (rejected > 0) {
            logger.info("parseRelations filtered, kept={}, rejected={}", list.size(), rejected);
        }
        return list;
    }

    /**
     * 校验关系头尾实体类型是否匹配 schema 端点约束，端点为空表示不限
     * @param schema 关系类型 schema
     * @param headType 头实体类型
     * @param tailType 尾实体类型
     * @return 匹配结果
     */
    private boolean matchRelationEndpoints(KgRelationTypeSchema schema, String headType, String tailType) {
        String expectHead = schema.getHeadType();
        String expectTail = schema.getTailType();
        boolean headOk = StringUtil.isBlank(expectHead) || expectHead.equals(headType);
        boolean tailOk = StringUtil.isBlank(expectTail) || expectTail.equals(tailType);
        return headOk && tailOk;
    }

    /**
     * 判断头尾类型是否恰好与 schema 端点互换
     * @param schema 关系类型 schema
     * @param headType 头实体类型
     * @param tailType 尾实体类型
     * @return 方向倒置判定
     */
    private boolean isDirectionReversed(KgRelationTypeSchema schema, String headType, String tailType) {
        String expectHead = schema.getHeadType();
        String expectTail = schema.getTailType();
        if (StringUtil.isBlank(expectHead) || StringUtil.isBlank(expectTail)) {
            return false;
        }
        return expectTail.equals(headType) && expectHead.equals(tailType);
    }

    /**
     * 回验 evidence 是否存在于归一化后的源文本
     * @param evidence 模型输出的原文片段
     * @param normalizedSource 归一化源文本
     * @return 回验结果
     */
    private boolean matchEvidence(String evidence, String normalizedSource) {
        if (evidence == null || evidence.isBlank()) {
            return false;
        }
        if (normalizedSource == null || normalizedSource.isEmpty()) {
            return false;
        }
        String normalizedEvidence = this.normalizeText(evidence);
        if (normalizedEvidence.isEmpty()) {
            return false;
        }
        return normalizedSource.contains(normalizedEvidence);
    }

    /**
     * 去除全部空白字符，消除换行与空格差异对原文回验的干扰
     * @param text 原始文本
     * @return 归一化文本
     */
    private String normalizeText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("[\\s\\u3000]+", "");
    }

    /**
     * 解析 JSON 数组，兼容模型可能返回的代码块包裹
     * @param response LLM 响应文本
     * @return 对象map列表，解析失败返回 null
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
     * 批量持久化实体到 MySQL 与 Neo4j
     * @param entities 实体列表（执行完成后 id 已回填）
     * @param graphId 图谱 id
     * @param docId 文档 id
     */
    private void saveEntities(List<KgEntity> entities, Long graphId, Long docId) {
        for (KgEntity entity : entities) {
            entity.setGraphId(graphId);
            entity.setSourceId(docId);
            entity.setStatus(StatusEnum.NORMAL.getValue());
            entity.setCreatedBy(101L);
            entity.setUpdatedBy(101L);
            int count = kgEntityDao.insertDB(entity);
            if (count < 1) {
                logger.error("insertKgEntity fail, name={}", entity.getName());
                continue;
            }
            try {
                kgGraphStore.upsertEntity(entity);
            } catch (Exception e) {
                logger.error("upsertEntity error, id={}", entity.getId(), e);
            }
            // 同步向量化实体描述写入ES
            try {
                kgVectorStore.vectorizeEntity(entity);
            } catch (Exception e) {
                logger.error("vectorizeEntity error, id={}", entity.getId(), e);
            }
        }
        logger.info("saveEntities success, docId={}, count={}", docId, entities.size());
    }

    /**
     * 批量持久化关系到 MySQL 与 Neo4j
     * @param relations 关系列表
     * @param graphId 图谱 id
     * @param docId 文档 id
     */
    private void saveRelations(List<KgRelation> relations, Long graphId, Long docId, Long tenantId) {
        for (KgRelation relation : relations) {
            relation.setTenantId(tenantId);
            relation.setGraphId(graphId);
            relation.setSourceId(docId);
            if (relation.getSourceType() == null) {
                relation.setSourceType(KgSourceTypeEnum.LLM.getValue());
            }
            relation.setStatus(StatusEnum.NORMAL.getValue());
            relation.setCreatedBy(101L);
            relation.setUpdatedBy(101L);
            int count = kgRelationDao.insertDB(relation);
            if (count < 1) {
                logger.error("insertKgRelation fail, type={}", relation.getRelationType());
                continue;
            }
            try {
                RelationEdge edge = new RelationEdge();
                edge.setId(relation.getId());
                edge.setGraphId(graphId);
                edge.setHeadEntityId(relation.getHeadEntityId());
                edge.setTailEntityId(relation.getTailEntityId());
                edge.setRelationType(relation.getRelationType());
                edge.setWeight(relation.getWeight());
                kgGraphStore.upsertRelation(edge);
            } catch (Exception e) {
                logger.error("upsertRelation error, id={}", relation.getId(), e);
            }
        }
        logger.info("saveRelations success, docId={}, count={}", docId, relations.size());
    }

    /**
     * 查询图谱存量正常实体，构建名称映射
     * @param graphId 图谱 id
     * @return 名称到存量实体的映射
     */
    private Map<String, KgEntityResult> queryExistingEntityMap(Long graphId) {
        KgEntityQuery query = new KgEntityQuery();
        query.setGraphId(graphId);
        query.setStatus(StatusEnum.NORMAL.getValue());
        query.setPage(false);
        List<KgEntityResult> entityList = kgEntityDao.queryKgEntityList(query);
        Map<String, KgEntityResult> map = new HashMap<>();
        for (KgEntityResult entity : entityList) {
            map.putIfAbsent(entity.getName(), entity);
        }
        return map;
    }

    /**
     * 查询图谱存量正常关系，构建头尾实体加关系类型的键集合
     * @param graphId 图谱 id
     * @return 三元组键集合
     */
    private Set<String> queryExistingRelationKeys(Long graphId) {
        KgRelationQuery query = new KgRelationQuery();
        query.setGraphId(graphId);
        query.setStatus(StatusEnum.NORMAL.getValue());
        query.setPage(false);
        List<KgRelationResult> relationList = kgRelationDao.queryKgRelationList(query);
        Set<String> keys = new HashSet<>();
        for (KgRelationResult relation : relationList) {
            String key = relation.getHeadEntityId() + "_" + relation.getTailEntityId() + "_" + relation.getRelationType();
            keys.add(key);
        }
        return keys;
    }

    /**
     * 同名命中存量实体时复用其 id，未命中的保持 id 为空待入库
     * @param entities 本次抽取的实体列表
     * @param existingEntityMap 存量实体名称映射
     * @return 复用数量
     */
    private int mergeExistingEntities(List<KgEntity> entities, Map<String, KgEntityResult> existingEntityMap) {
        int reused = 0;
        for (KgEntity entity : entities) {
            KgEntityResult existing = existingEntityMap.get(entity.getName());
            if (existing != null) {
                entity.setId(existing.getId());
                reused++;
            }
        }
        return reused;
    }

    /**
     * 移除命中存量三元组键的关系
     * @param relations 本次抽取的关系列表
     * @param existingRelationKeys 存量三元组键集合
     * @return 跳过数量
     */
    private int filterExistingRelations(List<KgRelation> relations, Set<String> existingRelationKeys) {
        int skipped = 0;
        Iterator<KgRelation> iterator = relations.iterator();
        while (iterator.hasNext()) {
            KgRelation relation = iterator.next();
            String key = relation.getHeadEntityId() + "_" + relation.getTailEntityId() + "_" + relation.getRelationType();
            if (existingRelationKeys.contains(key)) {
                iterator.remove();
                skipped++;
            }
        }
        return skipped;
    }

    /**
     * 查询图谱详情
     * @param graphId 图谱 id
     * @return 图谱详情
     */
    private KgGraphResult queryKgGraph(Long graphId) {
        KgGraphQuery query = new KgGraphQuery();
        query.setId(graphId);
        return kgGraphDao.queryKgGraph(query);
    }

    /**
     * 更新文档事件的图谱构建状态
     * @param eventId 事件 id
     * @param status 状态值
     * @param remark 备注
     */
    private void updateGraphStatus(Long eventId, Integer status, String remark) {
        DocumentEvent documentEvent = new DocumentEvent();
        documentEvent.setId(eventId);
        documentEvent.setGraphStatus(status);
        documentEvent.setGraphRemark(remark);
        documentEvent.setUpdatedBy(101L);
        documentEventDao.updateDBById(documentEvent);
    }

    /**
     * 创建或更新文档
     * @param id 文档ID
     * @param document  文档
     */
    private void createOrUpdateDocument(String id, Map<String, Object> document) {
        IndexOperations indexOps = elasticsearchOperations.indexOps(IndexCoordinates.of(ESIndexName.DOCUMENT_INDEX_NAME));
        if (!indexOps.exists()) {
            logger.error("createOrUpdateDocument error, es index not exist");
            return;
        }
        // 使用 IndexQuery 设置 ID 和文档内容
        IndexQuery indexQuery = new IndexQueryBuilder()
                .withId(id)
                .withSource(JsonUtil.toString(document))
                .build();
        String index = elasticsearchOperations.index(indexQuery, IndexCoordinates.of(ESIndexName.DOCUMENT_INDEX_NAME));
        logger.info("createOrUpdateDocument success, index={}, docId={}", index, id);
    }

    /**
     * 获取文档信息Map
     * @param documentEventList 文档事件列表
     * @return 文档信息Map
     */
    private Map<Long, DocumentResult> convertDocumentMap(List<DocumentEventResult> documentEventList) {
        if (CollectionUtil.isEmpty(documentEventList)) {
            return null;
        }
        List<Long> docIds = documentEventList.stream().map(DocumentEventResult::getDocId).collect(Collectors.toList());
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setIds(docIds);
        documentQuery.setPage(false);
        List<DocumentResult> documentResults = documentDao.queryDocumentList(documentQuery);
        if (CollectionUtil.isEmpty(documentResults)) {
            return null;
        }
        return documentResults.stream().collect(Collectors.toMap(DocumentResult::getId, v -> v));
    }

    /**
     * 按文档归属人构造会话快照，身份缺失时回落系统快照保证模型用量与入库租户非空
     * @param document 文档信息
     * @return 会话快照
     */
    private SessionSnapshot buildDocumentSnapshot(DocumentResult document) {
        Long userId = document.getOwnerId() != null ? document.getOwnerId() : document.getCreatedBy();
        if (document.getTenantId() == null || userId == null) {
            logger.warn("document owner missing, fallback to system snapshot, docId={}", document.getId());
            return SessionContextUtil.system();
        }
        return SessionContextUtil.basic(document.getTenantId(), userId, document.getDeptId());
    }

    /**
     * 判断文件是否为图片
     * @param filePath 文件路径
     * @return 是图片返回true
     */
    private boolean isImageFile(String filePath) {
        String ext = fileUtil.getFileExt(filePath);
        if (ext == null) {
            return false;
        }
        String lowerExt = ext.toLowerCase();
        return "jpg".equals(lowerExt) || "jpeg".equals(lowerExt) || "png".equals(lowerExt);
    }

    /**
     * 图片内容解析，视觉模型描述在前拼接OCR原文，无视觉模型或调用异常回退OCR并记降级
     * @param filePath 图片路径
     * @return txt文件路径
     */
    private String describeImage(String filePath) {
        if (StringUtil.isBlank(filePath)) {
            return null;
        }
        String txtPath = fileUtil.generateTxtFile(filePath);
        if (StringUtil.isBlank(txtPath)) {
            return null;
        }
        String ocrContent = ocrUtil.readImgContent(filePath);
        ChatModel visionModel = modelFactory.getDefaultVisionChatModel();
        if (visionModel == null) {
            logger.warn("describeImage no vision model, fallback to ocr, filePath={}", filePath);
            degradeMetricsCollector.record(DegradePointEnum.IMAGE_DESCRIBE_FALLBACK, true);
            TextUtil.writeToText(txtPath, ocrContent);
            return txtPath;
        }
        String content;
        try {
            String description = this.chatDescribe(visionModel, filePath);
            degradeMetricsCollector.record(DegradePointEnum.IMAGE_DESCRIBE_FALLBACK, false);
            content = description;
            if (StringUtil.isNotBlank(ocrContent)) {
                content = description + "\n" + ocrContent;
            }
        } catch (Exception e) {
            logger.error("describeImage vision error, fallback to ocr, filePath={}", filePath, e);
            degradeMetricsCollector.record(DegradePointEnum.IMAGE_DESCRIBE_FALLBACK, true);
            content = ocrContent;
        }
        TextUtil.writeToText(txtPath, content);
        return txtPath;
    }

    /**
     * 视觉模型同步描述图片，请求级 temperature=0 保证描述稳定
     * @param chatModel 视觉模型
     * @param filePath 图片路径
     * @return 描述文本
     */
    private String chatDescribe(ChatModel chatModel, String filePath) throws IOException {
        Path path = Path.of(filePath);
        byte[] imageBytes = Files.readAllBytes(path);
        String base64 = Base64.getEncoder().encodeToString(imageBytes);
        String mimeType = this.resolveImageMimeType(filePath);
        ImageContent imageContent = ImageContent.from(base64, mimeType);
        Map<String, Object> variables = new HashMap<>();
        Prompt prompt = com.lumkon.prompt.PromptTemplateLoader.create("prompts/image-describe.txt", variables);
        String promptText = prompt.text();
        TextContent textContent = TextContent.from(promptText);
        List<Content> contents = new ArrayList<>();
        contents.add(textContent);
        contents.add(imageContent);
        UserMessage userMessage = UserMessage.from(contents);
        OpenAiChatRequestParameters parameters = OpenAiChatRequestParameters.builder().temperature(0.0).build();
        ChatRequest request = ChatRequest.builder().messages(userMessage).parameters(parameters).build();
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.IMAGE_DESCRIBE);
        try {
            ChatResponse chatResponse = chatModel.chat(request);
            AiMessage aiMessage = chatResponse.aiMessage();
            return aiMessage.text();
        } finally {
            ModelUsageSceneHolder.pop();
        }
    }

    /**
     * 按图片后缀解析媒体类型
     * @param filePath 图片路径
     * @return 媒体类型
     */
    private String resolveImageMimeType(String filePath) {
        String ext = fileUtil.getFileExt(filePath);
        if ("png".equalsIgnoreCase(ext)) {
            return "image/png";
        }
        return "image/jpeg";
    }

}
