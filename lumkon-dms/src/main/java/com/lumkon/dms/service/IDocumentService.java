package com.lumkon.dms.service;

import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.vo.DocumentFavoriteVO;
import com.lumkon.common.bean.dms.vo.DocumentVO;
import com.lumkon.common.bean.home.result.DocumentUploadTrendResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024-12-07 19:08:01
 */
public interface IDocumentService {

    /**
     * 根据系统附件归档文档
     * @param attId 附件id
     * @param prtId 父ID
     * @return 归档结果
     */
    default ResultData<Long> fileDocument(Long attId, Long prtId) {
        return this.fileDocument(attId, prtId, null);
    }

    /**
     * 根据系统附件归档文档并挂到分类
     * @param attId 附件id
     * @param prtId 父ID
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 归档结果
     */
    ResultData<Long> fileDocument(Long attId, Long prtId, Long categoryId);

    /**
     * 直接创建文档
     * @param name 名称
     * @param ext 拓展名
     * @param size 大小
     * @param path 存储路径
     * @param prtId 父ID
     * @return 创建结果
     */
    default ResultData<Long> createDocument(String name, String ext, Long size, String path, Long prtId) {
        return this.createDocument(name, ext, size, path, prtId, null);
    }

    /**
     * 直接创建文档并挂到分类
     * @param name 名称
     * @param ext 拓展名
     * @param size 大小
     * @param path 存储路径
     * @param prtId 父ID
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 创建结果
     */
    ResultData<Long> createDocument(String name, String ext, Long size, String path, Long prtId, Long categoryId);

    /**
     * 修改文档
     * @param documentVO 修改的文档
     * @return 修改结果
     */
    ResultData<Void> updateDocument(DocumentVO documentVO);

    /**
     * 删除文档
     * @param documentVO 删除的文档
     * @return 删除结果
     */
    ResultData<Void> deleteDocument(DocumentVO documentVO);

    /**
     * 分页查询文档
     * @param query 查询参数
     * @return 文档列表
     */
    ResultData<PageResult<DocumentResult>> pageDocumentList(DocumentQuery query);

    /**
     * 查询文档详情
     * @param query 查询参数
     * @return 文档详情
     */
    ResultData<DocumentResult> queryDocumentDetail(DocumentQuery query);

    /**
     * 下载文档
     * @param query 查询参数
     * @return 文档结果
     */
    ResultData<DocumentResult> downloadDocument(DocumentQuery query);

    /**
     * 批量删除文档
     * @param ids 文档ID列表
     * @return 删除结果
     */
    ResultData<Void> batchDelDocument(List<Long> ids);

    /**
     * 批量重置文档事件
     * @param ids 文档ID列表
     * @return 处理结果
     */
    ResultData<Void> batchResetEvent(List<Long> ids);

    /**
     * 收藏文档
     * @param favoriteVO 收藏参数
     * @return 收藏结果
     */
    ResultData<Void> favoriteDocument(DocumentFavoriteVO favoriteVO);

    /**
     * 取消收藏文档
     * @param favoriteVO 收藏参数
     * @return 取消结果
     */
    ResultData<Void> unfavoriteDocument(DocumentFavoriteVO favoriteVO);

    /**
     * 统计我的个人资料库文档数量
     * @return 文档数量
     */
    int countMyDocuments();

    /**
     * 按天统计我上传的文档数量
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 按天统计结果
     */
    List<DocumentUploadTrendResult> queryMyUploadTrend(String startTime, String endTime);
}
