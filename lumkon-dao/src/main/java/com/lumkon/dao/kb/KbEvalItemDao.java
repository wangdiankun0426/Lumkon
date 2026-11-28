package com.lumkon.dao.kb;

import com.lumkon.common.bean.kb.entity.KbEvalItem;
import com.lumkon.common.bean.kb.query.KbEvalItemQuery;
import com.lumkon.common.bean.kb.result.KbEvalItemCountResult;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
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
 * @since 2026-11-20 15:00:00
 * 检索评测题目DAO
 */
public interface KbEvalItemDao extends BaseDao<KbEvalItem> {

    /**
     * 插入数据
     * @param kbEvalItem 数据对象
     * @return 影响行数
     */
    @Override
    int insert(KbEvalItem kbEvalItem);

    /**
     * 删除数据
     * @param kbEvalItem 数据对象
     * @return 影响行数
     */
    @Override
    int deleteById(KbEvalItem kbEvalItem);

    /**
     * 修改数据
     * @param kbEvalItem 数据对象
     * @return 影响行数
     */
    @Override
    int updateById(KbEvalItem kbEvalItem);

    /**
     * 查询数量
     * @param query 查询条件
     * @return 数量
     */
    int queryEvalItemCount(KbEvalItemQuery query);

    /**
     * 查询列表
     * @param query 查询条件
     * @return 列表
     */
    List<KbEvalItemResult> queryEvalItemList(KbEvalItemQuery query);

    /**
     * 查询单条
     * @param query 查询条件
     * @return 单条数据
     */
    KbEvalItemResult queryEvalItem(KbEvalItemQuery query);

    /**
     * 按评测集分组统计有效题目数量
     * @param setIds 评测集id列表
     * @return 统计列表
     */
    List<KbEvalItemCountResult> queryEvalItemCountList(@Param("setIds") List<Long> setIds);

    /**
     * 按评测集id批量逻辑删除题目
     * @param setId 评测集id
     * @param updatedBy 修改人id
     * @return 影响行数
     */
    int deleteBySetId(@Param("setId") Long setId, @Param("updatedBy") Long updatedBy);
}
