package com.lumkon.dao.dms;

import com.lumkon.common.bean.dms.entity.DocumentRecycle;
import com.lumkon.common.bean.dms.query.DocumentRecycleQuery;
import com.lumkon.common.bean.dms.result.DocumentRecycleResult;
import com.lumkon.dao.BaseDao;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档回收站数据访问
 */
public interface DocumentRecycleDao extends BaseDao<DocumentRecycle> {

    /**
     * 插入回收站记录
     * @param recycle 回收站记录
     * @return 影响行数
     */
    @Override
    int insert(DocumentRecycle recycle);

    /**
     * 逻辑删除回收站记录
     * @param recycle 回收站记录
     * @return 影响行数
     */
    @Override
    int deleteById(DocumentRecycle recycle);

    /**
     * 按id更新回收站记录
     * @param recycle 回收站记录
     * @return 影响行数
     */
    @Override
    int updateById(DocumentRecycle recycle);

    /**
     * 查询单条有效回收站记录
     * @param query 查询参数
     * @return 回收站记录
     */
    DocumentRecycleResult queryDocumentRecycle(DocumentRecycleQuery query);

    /**
     * 统计当前用户有效回收站记录数量
     * @param query 查询参数
     * @return 记录数量
     */
    int queryDocumentRecycleCount(DocumentRecycleQuery query);

    /**
     * 分页查询当前用户有效回收站记录，按删除时间倒序
     * @param query 查询参数
     * @return 回收站记录列表
     */
    List<DocumentRecycleResult> queryDocumentRecycleList(DocumentRecycleQuery query);
}