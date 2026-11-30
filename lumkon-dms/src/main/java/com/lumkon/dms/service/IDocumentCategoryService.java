package com.lumkon.dms.service;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentCategoryQuery;
import com.lumkon.common.bean.dms.result.DocumentCategoryResult;
import com.lumkon.common.bean.dms.tree.DocumentCategoryTree;
import com.lumkon.common.bean.dms.vo.DocumentCategoryVO;

import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类服务，知识库与图谱归属对象下的多级目录树
 */
public interface IDocumentCategoryService {

    /**
     * 新增分类
     * @param vo 分类参数
     * @return 新增结果
     */
    ResultData<Void> createCategory(DocumentCategoryVO vo);

    /**
     * 修改分类
     * @param vo 分类参数
     * @return 修改结果
     */
    ResultData<Void> updateCategory(DocumentCategoryVO vo);

    /**
     * 删除分类
     * @param vo 分类参数
     * @return 删除结果
     */
    ResultData<Void> deleteCategory(DocumentCategoryVO vo);

    /**
     * 查询归属对象下的分类树
     * @param query 查询参数
     * @return 分类树列表
     */
    ResultData<List<DocumentCategoryTree>> queryCategoryTreeList(DocumentCategoryQuery query);

    /**
     * 批量查询分类名称映射
     * @param categoryIds 分类id列表
     * @return id到名称的映射
     */
    Map<Long, String> getCategoryNameMap(List<Long> categoryIds);

    /**
     * 按id查询有效分类，不存在或已删除返回null
     * @param id 分类id
     * @return 分类数据
     */
    DocumentCategoryResult queryCategoryById(Long id);

    /**
     * 确保归属对象下指定父级存在同名分类，存在则复用，否则新建
     * @param ownerId 归属对象id
     * @param prtId 父分类id，根传0
     * @param name 分类名称
     * @return 分类id，创建失败返回null
     */
    Long ensureCategory(Long ownerId, Long prtId, String name);

    /**
     * 查询归属对象指定父级下的同名有效分类
     * @param ownerId 归属对象id
     * @param prtId 父分类id，根传0
     * @param name 分类名称
     * @return 分类数据，不存在返回null
     */
    DocumentCategoryResult queryCategoryByName(Long ownerId, Long prtId, String name);
}
