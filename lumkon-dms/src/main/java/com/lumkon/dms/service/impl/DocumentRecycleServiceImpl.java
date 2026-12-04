package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.Document;
import com.lumkon.common.bean.dms.entity.DocumentRecycle;
import com.lumkon.common.bean.dms.query.DocumentRecycleQuery;
import com.lumkon.common.bean.dms.result.DocumentRecycleResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.vo.DocumentRecycleVO;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentRecycleDao;
import com.lumkon.dms.service.IDocumentIndexService;
import com.lumkon.dms.service.IDocumentRecycleService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档回收站服务实现
 */
@Service
@LogPrint
public class DocumentRecycleServiceImpl extends BaseService<DocumentRecycleQuery, DocumentRecycleResult> implements IDocumentRecycleService {
    private final static Logger logger = LoggerFactory.getLogger(DocumentRecycleServiceImpl.class);
    @Autowired
    private DocumentRecycleDao documentRecycleDao;
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private IDocumentIndexService documentIndexService;

    /**
     * 将删除的共享库或个人库文档加入回收站，知识库与图谱文档不进入回收站
     * @param documentResult 被删除的文档
     * @return 加入结果
     */
    @Override
    public ResultData<Void> addDocumentRecycle(DocumentResult documentResult) {
        ResultData<Void> result = new ResultData<>();
        if (documentResult == null || documentResult.getId() == null || documentResult.getBaseType() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Integer baseType = documentResult.getBaseType();
        boolean recyclable = ObjectTypeEnum.USER.getValue().equals(baseType) || ObjectTypeEnum.TENANT.getValue().equals(baseType);
        if (!recyclable) {
            result.setCode(ResultData.OK);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        DocumentRecycle recycle = new DocumentRecycle();
        Long tenantId = documentResult.getTenantId() == null ? SessionHolder.getCurrentTenantId() : documentResult.getTenantId();
        recycle.setTenantId(tenantId);
        recycle.setUserId(userId);
        recycle.setDocId(documentResult.getId());
        int count = documentRecycleDao.insertDB(recycle);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        result.setObjId(documentResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询当前用户的回收站文档
     * @param query 查询参数
     * @return 回收站分页结果
     */
    @Override
    public ResultData<PageResult<DocumentRecycleResult>> pageMyDocumentRecycleList(DocumentRecycleQuery query) {
        ResultData<PageResult<DocumentRecycleResult>> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (query == null) {
            query = new DocumentRecycleQuery();
        }
        query.setUserId(userId);
        query.setTenantId(SessionHolder.isSysAdmin() ? null : SessionHolder.getCurrentTenantId());
        int count = documentRecycleDao.queryDocumentRecycleCount(query);
        List<DocumentRecycleResult> rows = documentRecycleDao.queryDocumentRecycleList(query);
        PageResult<DocumentRecycleResult> pageResult = new PageResult<>();
        pageResult.setRows(rows);
        pageResult.setTotal(count);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 还原回收站文档，恢复文档删除标记并将回收站记录置为无效
     * @param recycleVO 回收站操作参数
     * @return 还原结果
     */
    @Override
    public ResultData<Void> restoreDocument(DocumentRecycleVO recycleVO) {
        ResultData<Void> result = new ResultData<>();
        DocumentRecycleResult recycle = this.queryMyDocumentRecycle(recycleVO);
        if (recycle == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_RECYCLE_NOT_EXIST);
            return result;
        }
        if (recycle.getDocId() == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_RECYCLE_NOT_EXIST);
            return result;
        }
        Document document = new Document();
        document.setId(recycle.getDocId());
        document.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        int documentCount = documentDao.updateDBById(document);
        if (documentCount < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        DocumentRecycle recycleUpdate = new DocumentRecycle();
        recycleUpdate.setId(recycle.getId());
        recycleUpdate.setDeleteFlag(DeleteFlagEnum.DELETED.getValue());
        int recycleCount = documentRecycleDao.updateDBById(recycleUpdate);
        if (recycleCount < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        ResultData<Void> indexResult = documentIndexService.updateDocumentDeleteFlag(recycle.getDocId(), DeleteFlagEnum.NORMAL.getValue());
        if (indexResult.getCode() != ResultData.OK) {
            logger.warn("restore document index flag failed, docId={}, code={}", recycle.getDocId(), indexResult.getCode());
        }
        result.setObjId(recycle.getDocId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 彻底删除回收站文档，仅将回收站记录置为无效
     * @param recycleVO 回收站操作参数
     * @return 彻底删除结果
     */
    @Override
    public ResultData<Void> purgeDocument(DocumentRecycleVO recycleVO) {
        ResultData<Void> result = new ResultData<>();
        DocumentRecycleResult recycle = this.queryMyDocumentRecycle(recycleVO);
        if (recycle == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_RECYCLE_NOT_EXIST);
            return result;
        }
        DocumentRecycle recycleUpdate = new DocumentRecycle();
        recycleUpdate.setId(recycle.getId());
        recycleUpdate.setDeleteFlag(DeleteFlagEnum.DELETED.getValue());
        int count = documentRecycleDao.updateDBById(recycleUpdate);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setObjId(recycle.getDocId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询当前用户的有效回收站记录
     * @param recycleVO 回收站操作参数
     * @return 回收站记录，参数非法或不存在返回null
     */
    private DocumentRecycleResult queryMyDocumentRecycle(DocumentRecycleVO recycleVO) {
        if (recycleVO == null || recycleVO.getId() == null) {
            return null;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            return null;
        }
        DocumentRecycleQuery query = new DocumentRecycleQuery();
        query.setId(recycleVO.getId());
        query.setUserId(userId);
        query.setTenantId(SessionHolder.isSysAdmin() ? null : SessionHolder.getCurrentTenantId());
        return documentRecycleDao.queryDocumentRecycle(query);
    }
}