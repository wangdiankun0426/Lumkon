package com.lumkon.dao.dms;

import com.lumkon.common.bean.dms.entity.DocumentFavorite;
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
 * @since 2026-12-03 18:00:00
 * 文档收藏数据访问
 */
public interface DocumentFavoriteDao extends BaseDao<DocumentFavorite> {

    /**
     * 插入收藏
     * @param favorite 收藏记录
     * @return 影响行数
     */
    @Override
    int insert(DocumentFavorite favorite);

    /**
     * 逻辑删除收藏
     * @param favorite 收藏记录
     * @return 影响行数
     */
    @Override
    int deleteById(DocumentFavorite favorite);

    /**
     * 按id更新收藏
     * @param favorite 收藏记录
     * @return 影响行数
     */
    @Override
    int updateById(DocumentFavorite favorite);

    /**
     * 查询用户对指定文档的收藏记录，包含已删除记录用于恢复收藏
     * @param userId 用户id
     * @param docId 文档id
     * @return 收藏记录
     */
    DocumentFavorite queryFavorite(@Param("userId") Long userId, @Param("docId") Long docId);

    /**
     * 查询用户有效收藏的文档id列表
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @return 文档id列表
     */
    List<Long> queryFavoriteDocIds(@Param("userId") Long userId, @Param("tenantId") Long tenantId);
}