package com.lumkon.dao.dms;

import com.lumkon.common.bean.dms.entity.DocumentFollow;
import com.lumkon.common.bean.dms.query.DocumentFollowQuery;
import com.lumkon.common.bean.home.result.FollowDocumentResult;
import com.lumkon.dao.BaseDao;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 10:00:00
 * 文档关注数据访问
 */
public interface DocumentFollowDao extends BaseDao<DocumentFollow> {

    /**
     * 插入关注
     * @param follow 关注记录
     * @return 影响行数
     */
    @Override
    int insert(DocumentFollow follow);

    /**
     * 逻辑删除关注
     * @param follow 关注记录
     * @return 影响行数
     */
    @Override
    int deleteById(DocumentFollow follow);

    /**
     * 按id更新关注
     * @param follow 关注记录
     * @return 影响行数
     */
    @Override
    int updateById(DocumentFollow follow);

    /**
     * 查询用户对指定文档的关注记录，包含已删除记录用于恢复关注
     * @param userId 用户id
     * @param docId 文档id
     * @return 关注记录
     */
    DocumentFollow queryFollow(@Param("userId") Long userId, @Param("docId") Long docId);

    /**
     * 查询用户有效关注的文档id列表
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @return 文档id列表
     */
    List<Long> queryFollowDocIds(@Param("userId") Long userId, @Param("tenantId") Long tenantId);

    /**
     * 查询关注指定文档的有效用户id列表
     * @param docId 文档id
     * @return 用户id列表
     */
    List<Long> queryFollowUserIds(@Param("docId") Long docId);

    /**
     * 查询用户有效关注的文档列表，按关注时间倒序
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @param limit 返回条数
     * @return 关注文档列表
     */
    List<FollowDocumentResult> queryFollowDocumentList(@Param("userId") Long userId,
                                                       @Param("tenantId") Long tenantId,
                                                       @Param("limit") Integer limit);

    /**
     * 统计用户有效关注的文档数量
     * @param query 查询参数
     * @return 文档数量
     */
    int queryFollowDocumentCount(DocumentFollowQuery query);

    /**
     * 分页查询用户有效关注的文档列表，按关注时间倒序
     * @param query 查询参数
     * @return 关注文档列表
     */
    List<FollowDocumentResult> queryFollowDocumentPageList(DocumentFollowQuery query);
}