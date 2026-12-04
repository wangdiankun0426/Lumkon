package com.lumkon.dms.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentFollowQuery;
import com.lumkon.common.bean.dms.vo.DocumentFollowVO;
import com.lumkon.common.bean.home.result.FollowDocumentResult;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 11:30:00
 * 文档关注服务
 */
public interface IDocumentFollowService {

    /**
     * 关注文档
     * @param followVO 关注参数
     * @return 关注结果
     */
    ResultData<Void> followDocument(DocumentFollowVO followVO);

    /**
     * 取消关注文档
     * @param followVO 关注参数
     * @return 取消结果
     */
    ResultData<Void> unfollowDocument(DocumentFollowVO followVO);

    /**
     * 查询当前用户关注的文档列表
     * @param limit 返回条数
     * @return 关注文档列表
     */
    List<FollowDocumentResult> queryMyFollowDocuments(Integer limit);

    /**
     * 分页查询当前用户关注的文档列表
     * @param query 查询参数
     * @return 关注文档分页结果
     */
    ResultData<PageResult<FollowDocumentResult>> pageMyFollowDocumentList(DocumentFollowQuery query);

    /**
     * 查询用户有效关注的文档id列表
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @return 文档id列表
     */
    List<Long> queryFollowDocIds(Long userId, Long tenantId);

    /**
     * 查询关注指定文档的有效用户id列表
     * @param docId 文档id
     * @return 用户id列表
     */
    List<Long> queryFollowUserIds(Long docId);
}