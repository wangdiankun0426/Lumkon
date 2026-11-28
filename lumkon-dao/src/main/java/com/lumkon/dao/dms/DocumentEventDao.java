package com.lumkon.dao.dms;

import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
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
 * @since 2024-12-07 22:55:32
 */
public interface DocumentEventDao extends BaseDao<DocumentEvent> {
    /**
     * 插入数据
     * @param documentEvent
     * @return
     */
    @Override
    int insert(DocumentEvent documentEvent);

    /**
     * 删除数据
     * @param documentEvent
     * @return
     */
    @Override
    int deleteById(DocumentEvent documentEvent);

    /**
     * 修改数据
     * @param documentEvent
     * @return
     */
    @Override
    int updateById(DocumentEvent documentEvent);

    /**
     * 查询数量
     * @param query
     * @return
     */
    int queryDocumentEventCount(DocumentEventQuery query);

    /**
     * 查询列表
     * @param query
     * @return
     */
    List<DocumentEventResult> queryDocumentEventList(DocumentEventQuery query);

    /**
     * 查询单条
     * @param query
     * @return
     */
    DocumentEventResult queryDocumentEvent(DocumentEventQuery query);

    /**
     * 重置图谱下已完成分块文档事件的图谱构建状态为待处理，供重新抽取后由定时任务重建
     * @param graphId 图谱 id
     * @param documentType 文档所属父对象类型值
     * @param pendingStatus 待处理状态值
     * @param successStatus 分块成功状态值
     * @return 重置条数
     */
    int resetGraphStatusByGraphId(@Param("graphId") Long graphId, @Param("documentType") Integer documentType,
                                  @Param("pendingStatus") Integer pendingStatus, @Param("successStatus") Integer successStatus);
}
