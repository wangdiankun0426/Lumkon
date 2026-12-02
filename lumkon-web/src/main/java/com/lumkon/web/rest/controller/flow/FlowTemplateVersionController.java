package com.lumkon.web.rest.controller.flow;

import com.lumkon.common.bean.flow.query.FlowTemplateVersionQuery;
import com.lumkon.common.bean.flow.result.FlowTemplateVersionResult;
import com.lumkon.common.bean.flow.vo.FlowTemplateVersionVO;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.flow.service.IFlowTemplateVersionService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025-11-01 13:33:32
 */
@RestController
@RequestMapping("flow/template/version")
public class FlowTemplateVersionController {

    @Autowired
    private IFlowTemplateVersionService templateVersionService;

    /**
     * 创建流程模板版本
     * @param templateVersionVO 模板版本信息
     * @return 创建结果
     */
    @RequiresPermi("flow:templateVersion:create")
    @PostMapping("create")
    public ResultData<Void> createTemplateVersion(@RequestBody FlowTemplateVersionVO templateVersionVO) {
        return templateVersionService.createTemplateVersion(templateVersionVO);
    }

    /**
     * 分页查询流程模板版本
     * @param query 查询参数
     * @return 版本分页结果
     */
    @RequiresPermi("flow:templateVersion:query")
    @GetMapping("pageList")
    public ResultData<PageResult<FlowTemplateVersionResult>> pageTemplateVersionList(FlowTemplateVersionQuery query) {
        return templateVersionService.pageTemplateVersionList(query);
    }

    /**
     * 查询流程模板版本详情
     * @param query 查询参数
     * @return 查询结果
     */
    @RequiresPermi("flow:templateVersion:detail")
    @GetMapping("detail")
    public ResultData<FlowTemplateVersionResult> queryTemplateVersionDetail(FlowTemplateVersionQuery query) {
        return templateVersionService.queryTemplateVersionDetail(query);
    }
}
