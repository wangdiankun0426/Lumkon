package com.lumkon.dao.kb;

import com.lumkon.common.bean.kb.entity.KbEvalRun;
import com.lumkon.common.bean.kb.query.KbEvalRunQuery;
import com.lumkon.common.bean.kb.result.KbEvalRunResult;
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
 * 检索评测运行DAO
 */
public interface KbEvalRunDao extends BaseDao<KbEvalRun> {

    /**
     * 插入数据
     * @param kbEvalRun 数据对象
     * @return 影响行数
     */
    @Override
    int insert(KbEvalRun kbEvalRun);

    /**
     * 删除数据
     * @param kbEvalRun 数据对象
     * @return 影响行数
     */
    @Override
    int deleteById(KbEvalRun kbEvalRun);

    /**
     * 修改数据
     * @param kbEvalRun 数据对象
     * @return 影响行数
     */
    @Override
    int updateById(KbEvalRun kbEvalRun);

    /**
     * 查询数量
     * @param query 查询条件
     * @return 数量
     */
    int queryEvalRunCount(KbEvalRunQuery query);

    /**
     * 查询列表
     * @param query 查询条件
     * @return 列表
     */
    List<KbEvalRunResult> queryEvalRunList(KbEvalRunQuery query);

    /**
     * 查询单条
     * @param query 查询条件
     * @return 单条数据
     */
    KbEvalRunResult queryEvalRun(KbEvalRunQuery query);
}
