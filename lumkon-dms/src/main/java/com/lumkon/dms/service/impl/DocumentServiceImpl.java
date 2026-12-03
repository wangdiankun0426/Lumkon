package com.lumkon.dms.service.impl;

import com.lumkon.common.enums.AuditEventEnum;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.Document;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.entity.DocumentFavorite;
import com.lumkon.common.bean.dms.entity.DocumentVersion;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentCategoryResult;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.dms.vo.DocumentFavoriteVO;
import com.lumkon.common.bean.dms.vo.DocumentVO;
import com.lumkon.common.bean.home.result.DocumentUploadTrendResult;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.sys.query.AttachmentQuery;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.common.enums.*;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dao.dms.DocumentFavoriteDao;
import com.lumkon.dao.dms.DocumentVersionDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.dms.AttachmentDao;
import com.lumkon.dms.service.IDocumentCategoryService;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lumkon.common.utils.BeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.*;


/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024-12-07 19:08:01
 */
@Service
@LogPrint
public class DocumentServiceImpl extends BaseService<DocumentQuery, DocumentResult> implements IDocumentService {
    private final static Logger logger = LoggerFactory.getLogger(DocumentServiceImpl.class);
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private DocumentEventDao documentEventDao;
    @Autowired
    private DocumentVersionDao documentVersionDao;
    @Autowired
    private DocumentFavoriteDao documentFavoriteDao;
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    @Autowired
    private AttachmentDao attachmentDao;
    @Value("${docs.file.path}")
    private String docsPath;
    @Autowired
    private FileUtil fileUtil;
    @Autowired
    private IDocumentCategoryService documentCategoryService;

    /**
     * 根据系统附件归档文档并挂到分类
     * @param attId 附件id
     * @param prtId 父ID
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 归档结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_INSERT)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Long> fileDocument(Long attId, Long prtId, Long categoryId) {
        ResultData<Long> result = new ResultData<>();
        if (attId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        AttachmentQuery attachmentQuery = new AttachmentQuery();
        attachmentQuery.setId(attId);
        super.scopeTenant(attachmentQuery);
        AttachmentResult attachment = attachmentDao.queryAttachment(attachmentQuery);
        if (attachment == null) {
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        if (prtId == null) {
            prtId = 0L;
        }
        String newPath = fileUtil.generateFilePath(docsPath, UUID.randomUUID() + "." + attachment.getExt());
        if (newPath == null) {
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        boolean bo = fileUtil.copyFile(attachment.getPath(), newPath);
        if (!bo) {
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        // 复制实体文件 pdf格式
        fileUtil.copyCompanionFile(attachment.getPath(), newPath, "pdf");
        // 复制实体文件 txt格式
        fileUtil.copyCompanionFile(attachment.getPath(), newPath, "txt");
        Document document = new Document();
        document.setBaseId(prtId);
        ObjectTypeEnum objEnum = super.getObjEnum(prtId);
        document.setBaseType(objEnum.getValue());
        document.setName(attachment.getName());
        document.setExt(attachment.getExt());
        document.setSize(attachment.getSize());
        document.setPath(newPath);
        document.setOwnerId(attachment.getOwnerId());
        document.setDeptId(attachment.getDeptId());
        document.setTenantId(attachment.getTenantId());
        boolean categoryInvalid = this.applyCategory(document, prtId, categoryId);
        if (categoryInvalid) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
            return result;
        }
        return this.doCreateDocument(document);
    }

    /**
     * 直接创建文档并挂到分类
     * @param name 名称
     * @param ext 拓展名
     * @param size 大小
     * @param path 存储路径
     * @param prtId 父ID
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 创建结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_INSERT)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Long> createDocument(String name, String ext, Long size, String path, Long prtId, Long categoryId) {
        ResultData<Long> result = new ResultData<>();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(ext) || size == null || StringUtil.isBlank(path) || prtId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Document document = new Document();
        document.setBaseId(prtId);
        ObjectTypeEnum objEnum = super.getObjEnum(prtId);
        document.setBaseType(objEnum.getValue());
        document.setName(name);
        document.setExt(ext);
        document.setSize(size);
        document.setPath(path);
        document.setOwnerId(SessionHolder.getCurrentUserId());
        boolean categoryInvalid = this.applyCategory(document, prtId, categoryId);
        if (categoryInvalid) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
            return result;
        }
        return this.doCreateDocument(document);
    }

    /**
     * 创建文档及默认1版本
     * @param document 文档
     * @return 创建结果
     */
    private ResultData<Long> doCreateDocument(Document document) {
        ResultData<Long> result = new ResultData<>();
        Long docId = super.genObjectId(ObjectTypeEnum.DOCUMENT);
        document.setId(docId);
        Long userId = SessionHolder.getCurrentUserId() == null ? document.getOwnerId() : SessionHolder.getCurrentUserId();
        Long deptId = SessionHolder.getCurrentDeptId() == null ? document.getDeptId() : SessionHolder.getCurrentDeptId();
        Long tenantId = SessionHolder.getCurrentTenantId() == null ? document.getTenantId() : SessionHolder.getCurrentTenantId();
        document.setCreatedBy(userId);
        document.setUpdatedBy(userId);
        document.setDeptId(deptId);
        document.setTenantId(tenantId);
        int count = documentDao.insertDB(document);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        ObjectTypeEnum objEnum = super.getObjEnum(document.getBaseId());
        DocumentEvent event = new DocumentEvent();
        event.setDocId(docId);
        event.setContentStatus(DocumentEventStatusEnum.PENDING.getValue());
        event.setIndexStatus(DocumentEventStatusEnum.PENDING.getValue());
        event.setChunkStatus(DocumentEventStatusEnum.PENDING.getValue());
        event.setVectorStatus(DocumentEventStatusEnum.PENDING.getValue());
        if (objEnum != ObjectTypeEnum.KNOWLEDGE) {
            event.setVectorStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
        }
        event.setGraphStatus(DocumentEventStatusEnum.PENDING.getValue());
        if (objEnum != ObjectTypeEnum.KG_GRAPH) {
            event.setGraphStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
        }
        event.setCreatedBy(userId);
        event.setUpdatedBy(userId);
        count = documentEventDao.insertDB(event);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        // 构造默认1版本
        DocumentVersion documentVersion = new DocumentVersion();
        documentVersion.setDocId(docId);
        documentVersion.setVersionNo(1);
        documentVersion.setName(document.getName());
        documentVersion.setSize(document.getSize());
        documentVersion.setPath(document.getPath());
        documentVersion.setExt(document.getExt());
        documentVersion.setCreatedBy(userId);
        documentVersion.setUpdatedBy(userId);
        count = documentVersionDao.insertDB(documentVersion);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        result.setData(docId);
        result.setObjId(docId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改文档
     * @param documentVO 修改的文档
     * @return 修改结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_UPDATE)
    public ResultData<Void> updateDocument(DocumentVO documentVO) {
        ResultData<Void> result = new ResultData<>();
        if (documentVO == null || documentVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(documentVO.getId());
        super.scopeTenant(documentQuery);
        DocumentResult documentResult = documentDao.queryDocument(documentQuery);
        if (documentResult == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        Document document = new Document();
        BeanUtil.copyProperties(documentVO, document);
        // 存储路径与文件大小由版本上传链路维护，禁止外部修改
        document.setPath(null);
        document.setSize(null);
        int count = documentDao.updateDBById(document);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setObjId(documentVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除文档
     * @param documentVO 删除的文档
     * @return 删除结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_DELETE)
    public ResultData<Void> deleteDocument(DocumentVO documentVO) {
        ResultData<Void> result = new ResultData<>();
        if (documentVO == null || documentVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(documentVO.getId());
        super.scopeTenant(documentQuery);
        DocumentResult documentResult = documentDao.queryDocument(documentQuery);
        if (documentResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        Document document = new Document();
        document.setId(documentVO.getId());
        int count = documentDao.deleteDBById(document);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setObjId(documentVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询文档
     * @param query 查询参数
     * @return 文档列表
     */
    @Override
    @DataScope
    public ResultData<PageResult<DocumentResult>> pageDocumentList(DocumentQuery query) {
        ResultData<PageResult<DocumentResult>> result = new ResultData<>();
        if (query == null) {
            query = new DocumentQuery();
        }
        // 收藏筛选用户固定取当前会话，防止请求注入他人收藏
        if (Boolean.TRUE.equals(query.getFavorite())) {
            query.setFavoriteUserId(SessionHolder.getCurrentUserId());
        } else {
            query.setFavoriteUserId(null);
        }
        PageResult<DocumentResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询文档详情
     * @param query 查询参数
     * @return 文档详情
     */
    @Override
    public ResultData<DocumentResult> queryDocumentDetail(DocumentQuery query) {
        ResultData<DocumentResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        DocumentResult documentResult = documentDao.queryDocument(query);
        if (documentResult == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        documentResult.setPath(null);
        documentResult.setOwnerName(super.getObjName(documentResult.getOwnerId()));
        super.supplyCreatedByName(documentResult);
        super.supplyUpdatedByName(documentResult);
        Long baseId = documentResult.getBaseId();
        Integer baseType = documentResult.getBaseType();
        String prtName = this.queryPrtName(baseType, baseId);
        documentResult.setPrtName(prtName);
        if (documentResult.getCategoryId() != null) {
            DocumentCategoryResult category = documentCategoryService.queryCategoryById(documentResult.getCategoryId());
            if (category != null) {
                documentResult.setCategoryName(category.getName());
            }
        }
        result.setData(documentResult);
        result.setObjId(documentResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 下载文档
     * @param query 查询参数
     * @return 文档结果
     */
    @Override
    public ResultData<DocumentResult> downloadDocument(DocumentQuery query) {
        ResultData<DocumentResult> result = new ResultData<>();
        if (query == null || query.getId() == null || StringUtil.isBlank(query.getExt())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        DocumentResult documentResult = documentDao.queryDocument(query);
        if (documentResult == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        String filePath = fileUtil.getFileNameWithoutExt(documentResult.getPath())+"."+query.getExt();
        File file = new File(filePath);
        if (!file.exists()) {
            logger.error("downloadDocument file not exist, filePath={}",filePath);
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        documentResult.setPath(filePath);
        result.setData(documentResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 批量删除文档
     * @param ids 文档ID列表
     * @return 删除结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_DELETE)
    public ResultData<Void> batchDelDocument(List<Long> ids) {
        ResultData<Void> result = new ResultData<>();
        if (CollectionUtil.isEmpty(ids)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        for (Long id : ids) {
            try {
                DocumentQuery documentQuery = new DocumentQuery();
                documentQuery.setId(id);
                super.scopeTenant(documentQuery);
                DocumentResult documentResult = documentDao.queryDocument(documentQuery);
                if (documentResult == null) {
                    continue;
                }
                Document document = new Document();
                document.setId(id);
                documentDao.deleteDBById(document);
            } catch (Exception e) {
                logger.error("batchDeleteDocument error, id={}", id, e);
            }
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 批量重置文档事件
     * @param ids 文档ID列表
     * @return 处理结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_EVENT_UPDATE)
    public ResultData<Void> batchResetEvent(List<Long> ids) {
        ResultData<Void> result = new ResultData<>();
        if (CollectionUtil.isEmpty(ids)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        for (Long id : ids) {
            try {
                DocumentQuery documentQuery = new DocumentQuery();
                documentQuery.setId(id);
                super.scopeTenant(documentQuery);
                DocumentResult documentResult = documentDao.queryDocument(documentQuery);
                if (documentResult == null) {
                    continue;
                }
                DocumentEventQuery eventQuery = new DocumentEventQuery();
                eventQuery.setDocId(id);
                DocumentEventResult eventResult = documentEventDao.queryDocumentEvent(eventQuery);
                if (eventResult != null) {
                    DocumentEvent updateEvent = new DocumentEvent();
                    updateEvent.setId(eventResult.getId());
                    updateEvent.setContentStatus(DocumentEventStatusEnum.PENDING.getValue());
                    updateEvent.setIndexStatus(DocumentEventStatusEnum.PENDING.getValue());
                    updateEvent.setChunkStatus(DocumentEventStatusEnum.PENDING.getValue());
                    // 个人资料库与共享资料库不做向量化与图谱抽取，重置时保持未执行
                    boolean libraryDocument = ObjectTypeEnum.USER.getValue().equals(documentResult.getBaseType())
                            || ObjectTypeEnum.TENANT.getValue().equals(documentResult.getBaseType());
                    if (libraryDocument) {
                        updateEvent.setVectorStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
                        updateEvent.setGraphStatus(DocumentEventStatusEnum.NO_EXECUTE.getValue());
                    } else {
                        updateEvent.setVectorStatus(DocumentEventStatusEnum.PENDING.getValue());
                        updateEvent.setGraphStatus(DocumentEventStatusEnum.PENDING.getValue());
                    }
                    documentEventDao.updateDBById(updateEvent);
                }
            } catch (Exception e) {
                logger.error("batchResetEvent error, id={}", id, e);
            }
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 收藏文档，重复收藏幂等，已取消的收藏重新置为有效
     * @param favoriteVO 收藏参数
     * @return 收藏结果
     */
    @Override
    public ResultData<Void> favoriteDocument(DocumentFavoriteVO favoriteVO) {
        ResultData<Void> result = new ResultData<>();
        if (favoriteVO == null || favoriteVO.getDocId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long docId = favoriteVO.getDocId();
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(docId);
        super.scopeTenant(documentQuery);
        DocumentResult documentResult = documentDao.queryDocument(documentQuery);
        if (documentResult == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        DocumentFavorite existing = documentFavoriteDao.queryFavorite(userId, docId);
        if (existing == null) {
            DocumentFavorite favorite = new DocumentFavorite();
            favorite.setUserId(userId);
            favorite.setDocId(docId);
            favorite.setTenantId(documentResult.getTenantId());
            try {
                int count = documentFavoriteDao.insertDB(favorite);
                if (count < 1) {
                    result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
                    return result;
                }
            } catch (DuplicateKeyException exception) {
                // 并发重复收藏同一文档，唯一键兜底按已收藏处理
                result.setCode(ResultData.OK);
                return result;
            }
        } else if (!DeleteFlagEnum.NORMAL.getValue().equals(existing.getDeleteFlag())) {
            DocumentFavorite favorite = new DocumentFavorite();
            favorite.setId(existing.getId());
            favorite.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
            int count = documentFavoriteDao.updateDBById(favorite);
            if (count < 1) {
                result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
                return result;
            }
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 取消收藏文档，未收藏时直接返回成功
     * @param favoriteVO 收藏参数
     * @return 取消结果
     */
    @Override
    public ResultData<Void> unfavoriteDocument(DocumentFavoriteVO favoriteVO) {
        ResultData<Void> result = new ResultData<>();
        if (favoriteVO == null || favoriteVO.getDocId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        DocumentFavorite existing = documentFavoriteDao.queryFavorite(userId, favoriteVO.getDocId());
        if (existing == null || !DeleteFlagEnum.NORMAL.getValue().equals(existing.getDeleteFlag())) {
            result.setCode(ResultData.OK);
            return result;
        }
        DocumentFavorite favorite = new DocumentFavorite();
        favorite.setId(existing.getId());
        int count = documentFavoriteDao.deleteDBById(favorite);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表数据
     */
    @Override
    protected void supplyList(List<DocumentResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        Set<Long> knowledgeIds = new HashSet<>();
        Set<Long> graphIds = new HashSet<>();
        for (DocumentResult documentResult : list) {
            Long baseId = documentResult.getBaseId();
            if (baseId == null || baseId <= 0) {
                continue;
            }
            Integer baseType = documentResult.getBaseType();
            if (ObjectTypeEnum.KG_GRAPH.getValue().equals(baseType)) {
                graphIds.add(baseId);
            } else if (ObjectTypeEnum.KNOWLEDGE.getValue().equals(baseType)) {
                knowledgeIds.add(baseId);
            }
        }
        Map<Long, String> prtNameMap = new HashMap<>();
        if (!knowledgeIds.isEmpty()) {
            KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
            knowledgeQuery.setIds(new ArrayList<>(knowledgeIds));
            List<KnowledgeResult> knowledgeResults = knowledgeDao.queryKnowledgeList(knowledgeQuery);
            for (KnowledgeResult kr : knowledgeResults) {
                prtNameMap.put(kr.getId(), kr.getName());
            }
        }
        if (!graphIds.isEmpty()) {
            KgGraphQuery kgGraphQuery = new KgGraphQuery();
            kgGraphQuery.setIds(new ArrayList<>(graphIds));
            List<KgGraphResult> kgGraphResults = kgGraphDao.queryKgGraphList(kgGraphQuery);
            for (KgGraphResult gr : kgGraphResults) {
                prtNameMap.put(gr.getId(), gr.getName());
            }
        }
        Set<Long> categoryIds = new HashSet<>();
        for (DocumentResult documentResult : list) {
            if (documentResult.getCategoryId() != null) {
                categoryIds.add(documentResult.getCategoryId());
            }
        }
        Map<Long, String> categoryNameMap = documentCategoryService.getCategoryNameMap(new ArrayList<>(categoryIds));
        Long userId = SessionHolder.getCurrentUserId();
        Set<Long> favoriteDocIds = new HashSet<>();
        if (userId != null) {
            Long tenantId = SessionHolder.isSysAdmin() ? null : SessionHolder.getCurrentTenantId();
            List<Long> favoriteIds = documentFavoriteDao.queryFavoriteDocIds(userId, tenantId);
            favoriteDocIds.addAll(favoriteIds);
        }
        for (DocumentResult documentResult : list) {
            documentResult.setPath(null);
            documentResult.setOwnerName(super.getObjName(documentResult.getOwnerId()));
            documentResult.setPrtName(prtNameMap.get(documentResult.getBaseId()));
            documentResult.setCategoryName(categoryNameMap.get(documentResult.getCategoryId()));
            documentResult.setFavorite(favoriteDocIds.contains(documentResult.getId()));
        }
    }

    /**
     * 根据文档归属类型查询父级名称
     * @param baseType 归属对象类型
     * @param baseId 归属对象id
     * @return 父级名称，查询不到返回 null
     */
    private String queryPrtName(Integer baseType, Long baseId) {
        if (baseId == null || baseId <= 0) {
            return null;
        }
        if (ObjectTypeEnum.KG_GRAPH.getValue().equals(baseType)) {
            KgGraphQuery kgGraphQuery = new KgGraphQuery();
            kgGraphQuery.setId(baseId);
            KgGraphResult kgGraphResult = kgGraphDao.queryKgGraph(kgGraphQuery);
            return kgGraphResult == null ? null : kgGraphResult.getName();
        }
        if (!ObjectTypeEnum.KNOWLEDGE.getValue().equals(baseType)) {
            return null;
        }
        KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
        knowledgeQuery.setId(baseId);
        KnowledgeResult knowledgeResult = knowledgeDao.queryKnowledge(knowledgeQuery);
        return knowledgeResult == null ? null : knowledgeResult.getName();
    }

    /**
     * 给文档挂接分类id与分类码，分类不存在或不属于该归属对象时返回true
     * @param document 文档实体
     * @param prtId 归属对象id
     * @param categoryId 分类id
     * @return 校验是否不通过
     */
    private boolean applyCategory(Document document, Long prtId, Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            return false;
        }
        DocumentCategoryResult category = documentCategoryService.queryCategoryById(categoryId);
        if (category == null || !category.getBaseId().equals(prtId)) {
            return true;
        }
        document.setCategoryId(category.getId());
        document.setCategoryCode(category.getCode());
        return false;
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return  数量
     */
    @Override
    protected int queryCount(DocumentQuery query) {
        return documentDao.queryDocumentCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表数据
     */
    @Override
    protected List<DocumentResult> queryList(DocumentQuery query) {
        return documentDao.queryDocumentList(query);
    }

    /**
     * 查询最大id
     * @return 最大id
     */
    @Override
    protected Long queryMaxId() {
        return documentDao.queryDocumentMaxId();
    }

    /**
     * 统计我的个人资料库文档数量
     * @return 文档数量
     */
    @Override
    public int countMyDocuments() {
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            return 0;
        }
        return documentDao.queryDocumentCountByBaseId(userId);
    }

    /**
     * 按天统计我上传的文档数量
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 按天统计结果
     */
    @Override
    public List<DocumentUploadTrendResult> queryMyUploadTrend(String startTime, String endTime) {
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            return new ArrayList<>();
        }
        return documentDao.queryUploadTrend(userId, startTime, endTime);
    }
}
