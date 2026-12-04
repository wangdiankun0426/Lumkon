package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentIndex;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.common.enums.DocumentEventStatusEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dms.service.IDocumentChunkService;
import com.lumkon.dms.service.IDocumentIndexService;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/7/16 13:26
 */
@Service
@LogPrint
public class DocumentChunkServiceImpl extends BaseService<DocumentQuery, DocumentResult> implements IDocumentChunkService {
    private final static Logger logger = LoggerFactory.getLogger(DocumentChunkServiceImpl.class);
    @Autowired
    private IDocumentIndexService documentIndexService;
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private DocumentEventDao documentEventDao;
    @Autowired
    private KnowledgeDao knowledgeDao;

    /**
     * 分页查询文档分片列表
     * @param query 查询参数
     * @return 文档分块结果
     */
    @Override
    public ResultData<PageResult<DocumentIndex>> pageDocumentChunkList(DocumentQuery query) {
        return documentIndexService.pageDocumentChunkList(query);
    }

    /**
     * 分页查询文档分片QA列表
     * @param query 查询参数
     * @return 分块问答结果
     */
    @Override
    public ResultData<PageResult<DocumentIndex>> pageDocumentChunksQAList(DocumentQuery query) {
        return documentIndexService.pageDocumentChunksQAList(query);
    }

    /**
     * 查询文档分块统计信息
     * @param docId 文档ID
     * @return 统计信息
     */
    @Override
    public ResultData<Map<String, Object>> getDocumentChunkStats(Long docId) {
        ResultData<Map<String, Object>> result = new ResultData<>();
        if (docId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        try {
            ResultData<Long> countResult = documentIndexService.queryDocumentChunkCount(docId);
            if (countResult.getCode() != ResultData.OK) {
                result.setCode(countResult.getCode());
                return result;
            }
            Long chunkCount = countResult.getData();
            // 查询文档信息获取分块策略
            DocumentQuery documentQuery = new DocumentQuery();
            documentQuery.setId(docId);
            super.scopeTenant(documentQuery);
            DocumentResult document = documentDao.queryDocument(documentQuery);
            String chunkStrategy = "paragraph";
            if (document != null && ObjectTypeEnum.KNOWLEDGE.getValue().equals(document.getBaseType()) && document.getBaseId() != null) {
                KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
                knowledgeQuery.setId(document.getBaseId());
                KnowledgeResult knowledge = knowledgeDao.queryKnowledge(knowledgeQuery);
                if (knowledge != null && knowledge.getChunkStrategy() != null) {
                    chunkStrategy = knowledge.getChunkStrategy();
                }
            }
            // 构建统计信息
            Map<String, Object> stats = new HashMap<>();
            stats.put("chunkCount", chunkCount);
            stats.put("chunkStrategy", chunkStrategy);
            result.setData(stats);
            result.setCode(ResultData.OK);
        } catch (Exception e) {
            logger.error("getDocumentChunkStats error, docId={}", docId, e);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
        }
        return result;
    }

    /**
     * 重新分块文档
     * @param docId 文档ID
     * @return 操作结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_EVENT_UPDATE)
    public ResultData<Void> rechunkDocument(Long docId) {
        ResultData<Void> result = new ResultData<>();
        if (docId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        try {
            // 查询文档信息
            DocumentQuery documentQuery = new DocumentQuery();
            documentQuery.setId(docId);
            super.scopeTenant(documentQuery);
            DocumentResult document = documentDao.queryDocument(documentQuery);
            if (document == null) {
                result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
                return result;
            }
            // 查询文档事件
            DocumentEventQuery eventQuery = new DocumentEventQuery();
            eventQuery.setDocId(docId);
            DocumentEventResult eventResult = documentEventDao.queryDocumentEvent(eventQuery);
            if (eventResult == null) {
                result.setErrorCode(ErrorCodeEnum.DOCUMENT_EVENT_NOT_EXIST);
                return result;
            }
            // 重置分块、向量化、图谱状态为待处理
            DocumentEvent updateEvent = new DocumentEvent();
            updateEvent.setId(eventResult.getId());
            updateEvent.setChunkStatus(DocumentEventStatusEnum.PENDING.getValue());
            updateEvent.setChunkRemark("手动触发重新分块");
            // 个人库与共享库不做向量化与图谱抽取，保持未执行
            if (ObjectTypeEnum.USER.getValue().equals(document.getBaseType())
                    || ObjectTypeEnum.TENANT.getValue().equals(document.getBaseType())) {
                updateEvent.setVectorStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
                updateEvent.setGraphStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
            } else {
                updateEvent.setVectorStatus(DocumentEventStatusEnum.PENDING.getValue());
                updateEvent.setVectorRemark("等待重新分块完成");
                updateEvent.setGraphStatus(DocumentEventStatusEnum.PENDING.getValue());
                updateEvent.setGraphRemark("等待重新分块完成");
            }
            int count = documentEventDao.updateDBById(updateEvent);
            if (count < 1) {
                logger.error("rechunkDocument update event fail, docId={}", docId);
                result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
                return result;
            }
            logger.info("rechunkDocument success, docId={}, eventId={}", docId, eventResult.getId());
            result.setCode(ResultData.OK);
        } catch (Exception e) {
            logger.error("rechunkDocument error, docId={}", docId, e);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
        }
        result.setObjId(docId);
        return result;
    }

    /**
     * 编辑分块内容
     * 更新ES分块内容后，重置向量化、图谱状态触发重新处理
     * @param docId 文档ID
     * @param chunkIndex 分块序号
     * @param content 分块内容
     * @return 操作结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_CHUNK_EDIT)
    public ResultData<Void> updateChunk(Long docId, Integer chunkIndex, String content) {
        ResultData<Void> result = new ResultData<>();
        if (docId == null || chunkIndex == null || StringUtil.isBlank(content)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        try {
            ResultData<DocumentIndex> chunkResult = documentIndexService.queryDocumentChunk(docId, chunkIndex);
            if (chunkResult.getCode() != ResultData.OK) {
                result.setCode(chunkResult.getCode());
                return result;
            }
            DocumentIndex chunkMap = chunkResult.getData();
            if (chunkMap == null || chunkMap.get("id") == null) {
                result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
                return result;
            }
            String chunkId = String.valueOf(chunkMap.get("id"));
            ResultData<Void> updateResult = documentIndexService.updateDocumentChunkContent(chunkId, content);
            if (updateResult.getCode() != ResultData.OK) {
                result.setCode(updateResult.getCode());
                return result;
            }
            // 重置向量化、图谱状态
            resetEventStatus(docId);
            logger.info("updateChunk success, docId={}, chunkIndex={}", docId, chunkIndex);
            result.setCode(ResultData.OK);
        } catch (Exception e) {
            logger.error("updateChunk error, docId={}, chunkIndex={}", docId, chunkIndex, e);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
        }
        result.setObjId(docId);
        return result;
    }

    /**
     * 重置文档事件向量化、图谱状态为待处理
     * @param docId 文档ID
     */
    private void resetEventStatus(Long docId) {
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(docId);
        super.scopeTenant(documentQuery);
        DocumentResult document = documentDao.queryDocument(documentQuery);
        if (document == null) {
            return;
        }
        DocumentEventQuery eventQuery = new DocumentEventQuery();
        eventQuery.setDocId(docId);
        DocumentEventResult eventResult = documentEventDao.queryDocumentEvent(eventQuery);
        if (eventResult == null) {
            return;
        }
        DocumentEvent updateEvent = new DocumentEvent();
        updateEvent.setId(eventResult.getId());
        // 个人库与共享库不做向量化与图谱抽取，保持未执行
        if (ObjectTypeEnum.USER.getValue().equals(document.getBaseType())
                || ObjectTypeEnum.TENANT.getValue().equals(document.getBaseType())) {
            updateEvent.setVectorStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
            updateEvent.setGraphStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
        } else {
            updateEvent.setVectorStatus(DocumentEventStatusEnum.PENDING.getValue());
            updateEvent.setVectorRemark("分块内容已编辑，等待重新向量化");
            updateEvent.setGraphStatus(DocumentEventStatusEnum.PENDING.getValue());
            updateEvent.setGraphRemark("分块内容已编辑，等待重新处理");
        }
        documentEventDao.updateDBById(updateEvent);
    }

}
