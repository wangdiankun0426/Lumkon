package com.lumkon.dao.kb;

import com.lumkon.common.bean.kb.entity.KbEvalRunItem;
import com.lumkon.common.bean.kb.query.KbEvalRunItemQuery;
import com.lumkon.common.bean.kb.result.KbEvalRunItemResult;
import com.lumkon.dao.BaseDao;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 检索评测运行题目明细DAO
 */
public interface KbEvalRunItemDao extends BaseDao<KbEvalRunItem> {

    /**
     * 插入数据
     * @param kbEvalRunItem 数据对象
     * @return 影响行数
     */
    @Override
    int insert(KbEvalRunItem kbEvalRunItem);

    /**
     * 删除数据
     * @param kbEvalRunItem 数据对象
     * @return 影响行数
     */
    @Override
    int deleteById(KbEvalRunItem kbEvalRunItem);

    /**
     * 修改数据
     * @param kbEvalRunItem 数据对象
     * @return 影响行数
     */
    @Override
    int updateById(KbEvalRunItem kbEvalRunItem);

    /**
     * 查询数量
     * @param query 查询条件
     * @return 数量
     */
    int queryEvalRunItemCount(KbEvalRunItemQuery query);

    /**
     * 查询列表
     * @param query 查询条件
     * @return 列表
     */
    List<KbEvalRunItemResult> queryEvalRunItemList(KbEvalRunItemQuery query);

    /**
     * 查询单条
     * @param query 查询条件
     * @return 单条数据
     */
    KbEvalRunItemResult queryEvalRunItem(KbEvalRunItemQuery query);
}
