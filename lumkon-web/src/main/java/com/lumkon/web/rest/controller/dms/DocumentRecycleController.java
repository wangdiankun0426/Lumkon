package com.lumkon.web.rest.controller.dms;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentRecycleQuery;
import com.lumkon.common.bean.dms.result.DocumentRecycleResult;
import com.lumkon.common.bean.dms.vo.DocumentRecycleVO;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.dms.service.IDocumentRecycleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档回收站控制器
 */
@RestController
@RequestMapping("dms/document")
public class DocumentRecycleController {
    @Autowired
    private IDocumentRecycleService documentRecycleService;

    /**
     * 分页查询当前用户的回收站文档
     * @param query 查询参数
     * @return 回收站分页结果
     */
    @RequiresPermi({"dms:document:query", "dms:myDocument:query"})
    @GetMapping("recyclePageList")
    public ResultData<PageResult<DocumentRecycleResult>> pageDocumentRecycleList(DocumentRecycleQuery query) {
        return documentRecycleService.pageMyDocumentRecycleList(query);
    }

    /**
     * 还原回收站文档
     * @param recycleVO 回收站操作参数
     * @return 还原结果
     */
    @RequiresPermi({"dms:document:update", "dms:myDocument:update"})
    @PostMapping("restore")
    public ResultData<Void> restoreDocument(DocumentRecycleVO recycleVO) {
        return documentRecycleService.restoreDocument(recycleVO);
    }

    /**
     * 彻底删除回收站文档
     * @param recycleVO 回收站操作参数
     * @return 彻底删除结果
     */
    @RequiresPermi({"dms:document:delete", "dms:myDocument:delete"})
    @PostMapping("purge")
    public ResultData<Void> purgeDocument(DocumentRecycleVO recycleVO) {
        return documentRecycleService.purgeDocument(recycleVO);
    }
}