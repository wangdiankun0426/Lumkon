package com.lumkon.dms.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentIndex;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档索引服务
 */
public interface IDocumentIndexService {

    /**
     * 分页查询文档分片列表
     * @param query 查询参数
     * @return 文档分片结果
     */
    ResultData<PageResult<DocumentIndex>> pageDocumentChunkList(DocumentQuery query);

    /**
     * 分页查询文档分片QA列表
     * @param query 查询参数
     * @return 文档分片qa结果
     */
    ResultData<PageResult<DocumentIndex>> pageDocumentChunksQAList(DocumentQuery query);

    /**
     * 查询文档分块数量
     * @param docId 文档id
     * @return 分块数量
     */
    ResultData<Long> queryDocumentChunkCount(Long docId);

    /**
     * 按文档id与分块序号查询分块
     * @param docId 文档id
     * @param chunkIndex 分块序号
     * @return 分块数据
     */
    ResultData<DocumentIndex> queryDocumentChunk(Long docId, Integer chunkIndex);

    /**
     * 更新分块内容
     * @param chunkId 分块索引id
     * @param content 分块内容
     * @return 更新结果
     */
    ResultData<Void> updateDocumentChunkContent(String chunkId, String content);

    /**
     * 更新文档在全部索引中的删除标记
     * @param docId 文档id
     * @param deleteFlag 删除标记
     * @return 更新结果
     */
    ResultData<Void> updateDocumentDeleteFlag(Long docId, Integer deleteFlag);
}