package com.lumkon.web.rest.controller.dms;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentFollowQuery;
import com.lumkon.common.bean.dms.vo.DocumentFollowVO;
import com.lumkon.common.bean.home.result.FollowDocumentResult;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.dms.service.IDocumentFollowService;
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
 * @since 2026-12-04 11:30:00
 * 文档关注控制器
 */
@RestController
@RequestMapping("dms/document")
public class DocumentFollowController {
    @Autowired
    private IDocumentFollowService documentFollowService;

    /**
     * 关注文档
     * @param followVO 关注参数
     * @return 关注结果
     */
    @RequiresPermi({"dms:document:query", "dms:myDocument:query"})
    @PostMapping("follow")
    public ResultData<Void> followDocument(DocumentFollowVO followVO) {
        return documentFollowService.followDocument(followVO);
    }

    /**
     * 取消关注文档
     * @param followVO 关注参数
     * @return 取消结果
     */
    @RequiresPermi({"dms:document:query", "dms:myDocument:query"})
    @PostMapping("unfollow")
    public ResultData<Void> unfollowDocument(DocumentFollowVO followVO) {
        return documentFollowService.unfollowDocument(followVO);
    }

    /**
     * 分页查询当前用户关注的文档列表
     * @param query 查询参数
     * @return 关注文档分页结果
     */
    @RequiresPermi({"dms:document:query", "dms:myDocument:query"})
    @GetMapping("followPageList")
    public ResultData<PageResult<FollowDocumentResult>> pageFollowDocumentList(DocumentFollowQuery query) {
        return documentFollowService.pageMyFollowDocumentList(query);
    }
}