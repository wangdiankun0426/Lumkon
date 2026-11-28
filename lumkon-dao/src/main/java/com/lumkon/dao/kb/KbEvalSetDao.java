package com.lumkon.dao.kb;

import com.lumkon.common.bean.kb.entity.KbEvalSet;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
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
 * 检索评测集DAO
 */
public interface KbEvalSetDao extends BaseDao<KbEvalSet> {

    /**
     * 插入数据
     * @param kbEvalSet 数据对象
     * @return 影响行数
     */
    @Override
    int insert(KbEvalSet kbEvalSet);

    /**
     * 删除数据
     * @param kbEvalSet 数据对象
     * @return 影响行数
     */
    @Override
    int deleteById(KbEvalSet kbEvalSet);

    /**
     * 修改数据
     * @param kbEvalSet 数据对象
     * @return 影响行数
     */
    @Override
    int updateById(KbEvalSet kbEvalSet);

    /**
     * 查询数量
     * @param query 查询条件
     * @return 数量
     */
    int queryEvalSetCount(KbEvalSetQuery query);

    /**
     * 查询列表
     * @param query 查询条件
     * @return 列表
     */
    List<KbEvalSetResult> queryEvalSetList(KbEvalSetQuery query);

    /**
     * 查询单条
     * @param query 查询条件
     * @return 单条数据
     */
    KbEvalSetResult queryEvalSet(KbEvalSetQuery query);
}
