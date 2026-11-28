package com.lumkon.web.rest.controller.workflow;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.vo.WfTemplateVO;
import com.lumkon.workflow.service.IWorkflowService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 10:00:00
 * workFlow管理Controller
 */
@RestController
@RequestMapping("workflow")
public class WorkflowController {

    @Autowired
    private IWorkflowService workflowService;

    /**
     * 创建workFlow
     */
    @RequiresPermi("workflow:def:create")
    @PostMapping("create")
    public ResultData<Void> createWorkflow(WfTemplateVO templateVO) {
        return workflowService.createWorkflow(templateVO);
    }

    /**
     * 修改workFlow基本信息
     */
    @RequiresPermi("workflow:def:update")
    @PostMapping("update")
    public ResultData<Void> updateWorkflow(WfTemplateVO templateVO) {
        return workflowService.updateWorkflow(templateVO);
    }

    /**
     * 删除workFlow
     */
    @RequiresPermi("workflow:def:delete")
    @PostMapping("delete")
    public ResultData<Void> deleteWorkflow(WfTemplateVO templateVO) {
        return workflowService.deleteWorkflow(templateVO);
    }

    /**
     * 分页查询workFlow列表
     */
    @RequiresPermi("workflow:def:query")
    @GetMapping("pageList")
    public ResultData<PageResult<WfTemplateResult>> pageWorkflowList(WfTemplateQuery query) {
        return workflowService.pageWorkflowList(query);
    }

    /**
     * 查询workFlow详情
     */
    @RequiresPermi("workflow:def:detail")
    @GetMapping("detail")
    public ResultData<WfTemplateResult> queryWorkflowDetail(WfTemplateQuery query) {
        return workflowService.queryWorkflowDetail(query);
    }

    /**
     * 导出workFlow DSL
     */
    @RequiresPermi("workflow:def:query")
    @GetMapping("export")
    public ResultData<String> exportWorkflow(WfTemplateVO templateVO) {
        return workflowService.exportWorkflow(templateVO);
    }

    /**
     * 导入workFlow DSL
     */
    @RequiresPermi("workflow:def:create")
    @PostMapping("import")
    public ResultData<Void> importWorkflow(@RequestBody WfTemplateVO templateVO) {
        return workflowService.importWorkflow(templateVO);
    }

}
