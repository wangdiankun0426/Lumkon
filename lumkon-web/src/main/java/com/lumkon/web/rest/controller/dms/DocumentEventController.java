package com.lumkon.web.rest.controller.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.vo.DocumentEventVO;
import com.lumkon.dms.service.IDocumentEventService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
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
 * @since 2025/8/18 12:42
 */
@RestController
@RequestMapping("dms/document/event")
public class DocumentEventController {
    @Autowired
    private IDocumentEventService documentEventService;

    /**
     * 查询文档事件详情
     * @param query 查询参数
     * @return 文档事件详情
     */
    @RequiresPermi({"dms:event:detail", "dms:myEvent:detail"})
    @GetMapping("detail")
    public ResultData<DocumentEventResult> queryDocumentEventDetail(DocumentEventQuery query) {
        return documentEventService.queryDocumentEventDetail(query);
    }

    /**
     * 修改文档事件
     * @param documentEventVO 文档事件参数
     * @return 修改结果
     */
    @RequiresPermi({"dms:event:update", "dms:myEvent:update"})
    @PostMapping("update")
    public ResultData<Void> updateDocumentEvent(DocumentEventVO documentEventVO) {
        return documentEventService.updateDocumentEvent(documentEventVO);
    }
}
