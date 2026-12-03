package com.lumkon.dao.dms;

import com.lumkon.common.bean.dms.entity.Document;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentCountResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.home.result.DocumentUploadTrendResult;
import com.lumkon.dao.BaseDao;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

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
public interface DocumentDao extends BaseDao<Document> {
    /**
     * 插入数据
     * @param document
     * @return
     */
    @Override
    int insert(Document document);

    /**
     * 删除数据
     * @param document
     * @return
     */
    @Override
    int deleteById(Document document);

    /**
     * 修改数据
     * @param document
     * @return
     */
    @Override
    int updateById(Document document);

    /**
     * 查询数量
     * @param query
     * @return
     */
    int queryDocumentCount(DocumentQuery query);

    /**
     * 查询列表
     * @param query
     * @return
     */
    List<DocumentResult> queryDocumentList(DocumentQuery query);

    /**
     * 查询单条
     * @param query
     * @return
     */
    DocumentResult queryDocument(DocumentQuery query);

    /**
     * 查询最大id
     * @return
     */
    @Select("select max(id) from dms_document")
    Long queryDocumentMaxId();

    /**
     * 按归属对象id列表分组统计文档数量
     * @param baseIds 归属对象id列表
     * @return 每条记录包含 baseId 与对应文档数量
     */
    List<DocumentCountResult> queryDocumentCountByBaseIds(@Param("baseIds") List<Long> baseIds);

    /**
     * 按归属对象分组统计各分类下的有效文档数量，categoryId 为空的行为未分类计数
     * @param baseId 归属对象id
     * @return 每条记录包含 categoryId 与对应文档数量
     */
    List<DocumentCountResult> queryDocumentCountGroupByCategory(@Param("baseId") Long baseId);

    /**
     * 按分类码前缀批量重编文档冗余分类码，码值仅在归属对象内唯一必须按归属限定，用于分类换父级后穿透口径保持
     * @param baseId 归属对象id
     * @param oldCode 原节点码
     * @param newCode 新节点码
     * @return 更新数量
     */
    int replaceCategoryCodePrefix(@Param("baseId") Long baseId, @Param("oldCode") String oldCode, @Param("newCode") String newCode);

    /**
     * 统计指定归属对象下的有效文档数量
     * @param baseId 归属对象id
     * @return 文档数量
     */
    @Select("select count(1) from dms_document where base_id = #{baseId} and delete_flag = 1")
    int queryDocumentCountByBaseId(@Param("baseId") Long baseId);

    /**
     * 按天统计指定用户上传的文档数量
     * @param ownerId 上传用户id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 按天统计结果
     */
    List<DocumentUploadTrendResult> queryUploadTrend(@Param("ownerId") Long ownerId,
                                                     @Param("startTime") String startTime,
                                                     @Param("endTime") String endTime);
}
