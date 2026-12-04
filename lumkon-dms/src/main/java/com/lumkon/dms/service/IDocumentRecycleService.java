package com.lumkon.dms.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentRecycleQuery;
import com.lumkon.common.bean.dms.result.DocumentRecycleResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.vo.DocumentRecycleVO;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档回收站服务
 */
public interface IDocumentRecycleService {

    /**
     * 将删除的共享库或个人库文档加入回收站
     * @param documentResult 被删除的文档
     * @return 加入结果
     */
    ResultData<Void> addDocumentRecycle(DocumentResult documentResult);

    /**
     * 分页查询当前用户的回收站文档
     * @param query 查询参数
     * @return 回收站分页结果
     */
    ResultData<PageResult<DocumentRecycleResult>> pageMyDocumentRecycleList(DocumentRecycleQuery query);

    /**
     * 还原回收站文档
     * @param recycleVO 回收站操作参数
     * @return 还原结果
     */
    ResultData<Void> restoreDocument(DocumentRecycleVO recycleVO);

    /**
     * 彻底删除回收站文档
     * @param recycleVO 回收站操作参数
     * @return 彻底删除结果
     */
    ResultData<Void> purgeDocument(DocumentRecycleVO recycleVO);
}