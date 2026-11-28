package com.lumkon.workflow.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.home.result.DashboardHotResult;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.query.WfInstanceQuery;
import com.lumkon.common.bean.workflow.query.WfInstanceNodeQuery;
import com.lumkon.common.bean.workflow.result.WfInstanceResult;
import com.lumkon.common.bean.workflow.result.WfInstanceNodeResult;
import com.lumkon.common.bean.workflow.result.WfInstanceReviewResult;
import com.lumkon.common.bean.workflow.vo.WfReviewVO;
import com.lumkon.common.bean.workflow.vo.WfRunVO;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 15:00:00
 * workFlow实例Service接口
 */
public interface IWorkflowInstanceService {

    /**
     * 分页查询运行实例
     *
     * @param query 查询参数
     * @return 分页结果
     */
    ResultData<PageResult<WfInstanceResult>> pageInstanceHistory(WfInstanceQuery query);

    /**
     * 查询运行实例详情
     *
     * @param query 查询参数
     * @return 实例详情
     */
    ResultData<WfInstanceResult> queryInstanceDetail(WfInstanceQuery query);

    /**
     * 查询实例节点执行记录
     *
     * @param query 查询参数
     * @return 节点执行记录列表
     */
    ResultData<List<WfInstanceNodeResult>> queryInstanceNodes(WfInstanceNodeQuery query);

    /**
     * 运行工作流，REST 入口专用，一律按表单触发
     *
     * @param runVO 运行入参
     * @return 运行实例
     */
    ResultData<WfInstance> runWorkflow(WfRunVO runVO);

    /**
     * 运行工作流并指定可信触发类型，仅供智能体等服务端内部链路调用，REST 禁止调用
     *
     * @param runVO 运行入参
     * @param trustedTriggerType 可信触发类型
     * @return 运行实例
     */
    ResultData<WfInstance> runWorkflow(WfRunVO runVO, Integer trustedTriggerType);

    /**
     * 查询我常用的工作流
     *
     * @param limit 条数
     * @return 热门工作流列表
     */
    List<DashboardHotResult> queryMyHotWorkflows(int limit);

    /**
     * 提交人工审核，通过恢复执行，驳回终止实例
     *
     * @param reviewVO 审核入参
     * @return 审核结果
     */
    ResultData<Void> reviewInstance(WfReviewVO reviewVO);

    /**
     * 分页查询待我审核的运行实例
     *
     * @param query 查询参数
     * @return 分页结果
     */
    ResultData<PageResult<WfInstanceReviewResult>> pageMyReviewList(WfInstanceQuery query);
}
