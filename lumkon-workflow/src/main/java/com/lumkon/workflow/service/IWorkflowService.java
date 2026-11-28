package com.lumkon.workflow.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.vo.WfTemplateVO;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 10:00:00
 * workFlow模板Service接口
 */
public interface IWorkflowService {

    /**
     * 创建工作流
     * @param templateVO
     * @return
     */
    ResultData<Void> createWorkflow(WfTemplateVO templateVO);

    /**
     * 修改工作流
     * @param templateVO
     * @return
     */
    ResultData<Void> updateWorkflow(WfTemplateVO templateVO);

    /**
     * 删除工作流
     * @param templateVO
     * @return
     */
    ResultData<Void> deleteWorkflow(WfTemplateVO templateVO);

    /**
     * 分页查询工作流
     * @param query
     * @return
     */
    ResultData<PageResult<WfTemplateResult>> pageWorkflowList(WfTemplateQuery query);

    /**
     * 查询工作流详情
     * @param query
     * @return
     */
    ResultData<WfTemplateResult> queryWorkflowDetail(WfTemplateQuery query);

    /**
     * 统计可用工作流数量，与工作流列表同口径
     * @param query 查询参数
     * @return 数量结果
     */
    ResultData<Integer> countMyWorkflows(WfTemplateQuery query);

    /**
     * 导出工作流DSL
     * @param templateVO 模板参数
     * @return YAML文本
     */
    ResultData<String> exportWorkflow(WfTemplateVO templateVO);

    /**
     * 导入工作流DSL新建模板
     * @param templateVO 模板参数
     * @return 导入结果
     */
    ResultData<Void> importWorkflow(WfTemplateVO templateVO);

}
