package com.lumkon.dao.dms;

import com.lumkon.common.bean.dms.entity.DocumentCategory;
import com.lumkon.common.bean.dms.query.DocumentCategoryQuery;
import com.lumkon.common.bean.dms.result.DocumentCategoryResult;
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
 * @since 2026-11-30 18:30:00
 * 文档分类数据访问
 */
public interface DocumentCategoryDao extends BaseDao<DocumentCategory> {

    /**
     * 插入数据
     * @param documentCategory 分类实体
     * @return 插入数量
     */
    @Override
    int insert(DocumentCategory documentCategory);

    /**
     * 逻辑删除数据
     * @param documentCategory 分类实体
     * @return 删除数量
     */
    @Override
    int deleteById(DocumentCategory documentCategory);

    /**
     * 修改数据
     * @param documentCategory 分类实体
     * @return 修改数量
     */
    @Override
    int updateById(DocumentCategory documentCategory);

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    int queryDocumentCategoryCount(DocumentCategoryQuery query);

    /**
     * 查询列表
     * @param query 查询参数
     * @return 分类列表
     */
    List<DocumentCategoryResult> queryDocumentCategoryList(DocumentCategoryQuery query);

    /**
     * 查询单条
     * @param query 查询参数
     * @return 分类
     */
    DocumentCategoryResult queryDocumentCategory(DocumentCategoryQuery query);

    /**
     * 查询当前最大id
     * @return 最大id
     */
    @Select("select max(id) from dms_document_category")
    Long queryDocumentCategoryMaxId();

    /**
     * 查询同归属同父级下的最大层级节点码，含已删除行避免码值复用
     * @param ownerId 归属对象id
     * @param prtId 父分类id
     * @return 最大code，无记录返回null
     */
    String queryDocumentCategoryMaxCode(@Param("ownerId") Long ownerId, @Param("prtId") Long prtId);

    /**
     * 按码前缀批量重编分类自身及全部后代节点码，用于分类换父级
     * @param ownerId 归属对象id
     * @param oldCode 原节点码
     * @param newCode 新节点码
     * @param updatedBy 修改人id
     * @return 更新数量
     */
    int replaceCodePrefix(@Param("ownerId") Long ownerId, @Param("oldCode") String oldCode, @Param("newCode") String newCode, @Param("updatedBy") Long updatedBy);
}
