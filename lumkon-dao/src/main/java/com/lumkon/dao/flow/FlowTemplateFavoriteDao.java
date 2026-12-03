package com.lumkon.dao.flow;

import com.lumkon.common.bean.flow.entity.FlowTemplateFavorite;
import com.lumkon.common.bean.flow.result.FlowTemplateResult;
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
 * @since 2026-12-03 14:00:00
 * 流程模板收藏数据访问
 */
public interface FlowTemplateFavoriteDao extends BaseDao<FlowTemplateFavorite> {

    /**
     * 插入收藏
     * @param favorite 收藏记录
     * @return 影响行数
     */
    @Override
    int insert(FlowTemplateFavorite favorite);

    /**
     * 逻辑删除收藏
     * @param favorite 收藏记录
     * @return 影响行数
     */
    @Override
    int deleteById(FlowTemplateFavorite favorite);

    /**
     * 按id更新收藏
     * @param favorite 收藏记录
     * @return 影响行数
     */
    @Override
    int updateById(FlowTemplateFavorite favorite);

    /**
     * 查询用户对指定模板的收藏记录，包含已删除记录用于恢复收藏
     * @param userId 用户id
     * @param templateId 模板id
     * @return 收藏记录
     */
    FlowTemplateFavorite queryFavorite(@Param("userId") Long userId, @Param("templateId") Long templateId);

    /**
     * 查询用户有效收藏的模板id列表
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @return 模板id列表
     */
    List<Long> queryFavoriteTemplateIds(@Param("userId") Long userId, @Param("tenantId") Long tenantId);

    /**
     * 查询用户收藏且已开启的模板列表
     * @param userId 用户id
     * @param tenantId 租户id，为空不过滤
     * @return 模板列表
     */
    List<FlowTemplateResult> queryFavoriteTemplateList(@Param("userId") Long userId, @Param("tenantId") Long tenantId);
}