package com.lumkon.common.workflow;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.dto.WfAgentRunRequest;
import com.lumkon.common.bean.workflow.dto.WfAgentToolDefinition;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 智能体工作流运行能力接口
 */
public interface IWfAgentRunner {

    /**
     * 查询可装配给智能体的工作流工具定义
     * @param workflowIds 工作流id列表
     * @return 工具定义列表
     */
    ResultData<List<WfAgentToolDefinition>> queryAgentToolList(List<Long> workflowIds);

    /**
     * 异步启动工作流并在限定时间内等待执行状态
     * @param request 运行请求
     * @return 工作流执行结果
     */
    ResultData<WfSyncResult> runAgent(WfAgentRunRequest request);
}
