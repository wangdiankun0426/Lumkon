package com.lumkon.web.rest.controller.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentCategoryQuery;
import com.lumkon.common.bean.dms.tree.DocumentCategoryTree;
import com.lumkon.common.bean.dms.vo.DocumentCategoryVO;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.dms.service.IDocumentCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 19:40:00
 * 文档分类控制器，知识库与图谱文档目录树管理
 */
@RestController
@RequestMapping("dms/category")
public class DocumentCategoryController {
    @Autowired
    private IDocumentCategoryService documentCategoryService;

    /**
     * 查询归属对象下的分类树
     * @param query 查询参数
     * @return 分类树列表
     */
    @RequiresPermi({"dms:category:query", "dms:myCategory:query"})
    @GetMapping("treeList")
    public ResultData<List<DocumentCategoryTree>> queryCategoryTreeList(DocumentCategoryQuery query) {
        return documentCategoryService.queryCategoryTreeList(query);
    }

    /**
     * 新增分类
     * @param vo 分类参数
     * @return 新增结果
     */
    @RequiresPermi({"dms:category:create", "dms:myCategory:create"})
    @PostMapping("create")
    public ResultData<Void> createCategory(DocumentCategoryVO vo) {
        return documentCategoryService.createCategory(vo);
    }

    /**
     * 修改分类
     * @param vo 分类参数
     * @return 修改结果
     */
    @RequiresPermi({"dms:category:update", "dms:myCategory:update"})
    @PostMapping("update")
    public ResultData<Void> updateCategory(DocumentCategoryVO vo) {
        return documentCategoryService.updateCategory(vo);
    }

    /**
     * 删除分类
     * @param vo 分类参数
     * @return 删除结果
     */
    @RequiresPermi({"dms:category:delete", "dms:myCategory:delete"})
    @PostMapping("delete")
    public ResultData<Void> deleteCategory(DocumentCategoryVO vo) {
        return documentCategoryService.deleteCategory(vo);
    }
}
