package com.lumkon.dao.kg;

import com.lumkon.common.bean.kg.entity.KgCommunity;
import com.lumkon.common.bean.kg.query.KgCommunityQuery;
import com.lumkon.common.bean.kg.result.KgCommunityResult;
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
 * @since 2026-11-21 15:00:00
 * 知识图谱社区报告DAO，子表无租户与部门列，归属经图谱收口
 */
public interface KgCommunityDao extends BaseDao<KgCommunity> {

    /**
     * 查询社区报告数量
     * @param query 查询参数
     * @return 数量
     */
    int queryKgCommunityCount(KgCommunityQuery query);

    /**
     * 查询社区报告列表
     * @param query 查询参数
     * @return 社区报告列表
     */
    List<KgCommunityResult> queryKgCommunityList(KgCommunityQuery query);

    /**
     * 查询单个社区报告
     * @param query 查询参数
     * @return 社区报告
     */
    KgCommunityResult queryKgCommunity(KgCommunityQuery query);

    /**
     * 按图谱id批量逻辑删除社区报告
     * @param graphId 图谱id
     * @param updatedBy 修改人id
     * @return 删除数量
     */
    int deleteByGraphId(@Param("graphId") Long graphId, @Param("updatedBy") Long updatedBy);
}