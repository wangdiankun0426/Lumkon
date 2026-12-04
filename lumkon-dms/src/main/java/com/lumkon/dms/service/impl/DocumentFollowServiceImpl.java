package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.DocumentFollow;
import com.lumkon.common.bean.dms.query.DocumentFollowQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.vo.DocumentFollowVO;
import com.lumkon.common.bean.home.result.FollowDocumentResult;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentFollowDao;
import com.lumkon.dms.service.IDocumentFollowService;
import com.lumkon.manage.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 11:30:00
 * 文档关注服务实现
 */
@Service
@LogPrint
public class DocumentFollowServiceImpl extends BaseService<DocumentQuery, DocumentResult> implements IDocumentFollowService {
    @Autowired
    private DocumentFollowDao documentFollowDao;
    @Autowired
    private DocumentDao documentDao;

    /**
     * 关注文档，重复关注幂等，已取消的关注重新置为有效
     * @param followVO 关注参数
     * @return 关注结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_FOLLOW)
    public ResultData<Void> followDocument(DocumentFollowVO followVO) {
        ResultData<Void> result = new ResultData<>();
        if (followVO == null || followVO.getDocId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Long docId = followVO.getDocId();
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(docId);
        super.scopeTenant(documentQuery);
        DocumentResult documentResult = documentDao.queryDocument(documentQuery);
        if (documentResult == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        DocumentFollow existing = documentFollowDao.queryFollow(userId, docId);
        if (existing == null) {
            DocumentFollow follow = new DocumentFollow();
            follow.setUserId(userId);
            follow.setDocId(docId);
            follow.setTenantId(documentResult.getTenantId());
            try {
                int count = documentFollowDao.insertDB(follow);
                if (count < 1) {
                    result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
                    return result;
                }
            } catch (DuplicateKeyException exception) {
                // 并发重复关注同一文档，唯一键兜底按已关注处理
                result.setObjId(docId);
                result.setCode(ResultData.OK);
                return result;
            }
        } else if (!DeleteFlagEnum.NORMAL.getValue().equals(existing.getDeleteFlag())) {
            DocumentFollow follow = new DocumentFollow();
            follow.setId(existing.getId());
            follow.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
            int count = documentFollowDao.updateDBById(follow);
            if (count < 1) {
                result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
                return result;
            }
        }
        result.setObjId(docId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 取消关注文档，未关注时直接返回成功
     * @param followVO 关注参数
     * @return 取消结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_UNFOLLOW)
    public ResultData<Void> unfollowDocument(DocumentFollowVO followVO) {
        ResultData<Void> result = new ResultData<>();
        if (followVO == null || followVO.getDocId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        DocumentFollow existing = documentFollowDao.queryFollow(userId, followVO.getDocId());
        if (existing == null || !DeleteFlagEnum.NORMAL.getValue().equals(existing.getDeleteFlag())) {
            result.setObjId(followVO.getDocId());
            result.setCode(ResultData.OK);
            return result;
        }
        DocumentFollow follow = new DocumentFollow();
        follow.setId(existing.getId());
        int count = documentFollowDao.deleteDBById(follow);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setObjId(followVO.getDocId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询当前用户关注的文档列表
     * @param limit 返回条数
     * @return 关注文档列表
     */
    @Override
    public List<FollowDocumentResult> queryMyFollowDocuments(Integer limit) {
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null || limit == null || limit <= 0) {
            return new ArrayList<>();
        }
        Long tenantId = SessionHolder.isSysAdmin() ? null : SessionHolder.getCurrentTenantId();
        return documentFollowDao.queryFollowDocumentList(userId, tenantId, limit);
    }

    /**
     * 分页查询当前用户关注的文档列表
     * @param query 查询参数
     * @return 关注文档分页结果
     */
    @Override
    public ResultData<PageResult<FollowDocumentResult>> pageMyFollowDocumentList(DocumentFollowQuery query) {
        ResultData<PageResult<FollowDocumentResult>> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (query == null) {
            query = new DocumentFollowQuery();
        }
        query.setUserId(userId);
        query.setTenantId(SessionHolder.isSysAdmin() ? null : SessionHolder.getCurrentTenantId());
        int count = documentFollowDao.queryFollowDocumentCount(query);
        List<FollowDocumentResult> rows = documentFollowDao.queryFollowDocumentPageList(query);
        PageResult<FollowDocumentResult> pageResult = new PageResult<>();
        pageResult.setRows(rows);
        pageResult.setTotal(count);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询用户有效关注的文档id列表
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @return 文档id列表
     */
    @Override
    public List<Long> queryFollowDocIds(Long userId, Long tenantId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        return documentFollowDao.queryFollowDocIds(userId, tenantId);
    }

    /**
     * 查询关注指定文档的有效用户id列表
     * @param docId 文档id
     * @return 用户id列表
     */
    @Override
    public List<Long> queryFollowUserIds(Long docId) {
        if (docId == null) {
            return new ArrayList<>();
        }
        return documentFollowDao.queryFollowUserIds(docId);
    }
}