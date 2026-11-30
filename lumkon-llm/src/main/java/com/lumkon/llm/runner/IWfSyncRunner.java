package com.lumkon.llm.runner;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 工作流同步执行能力接口，实现位于工作流模块，供模型层工具与迭代节点按接口注入
 * 端口定义在模型层消费方模块，实现位于工作流模块，破除workflow与llm循环依赖
 */
public interface IWfSyncRunner {

    /**
     * 同步执行已发布工作流并收集结束节点输出
     * @param templateId 工作流模板id
     * @param inputText 输入文本
     * @return 同步执行结果
     */
    ResultData<WfSyncResult> runSync(Long templateId, String inputText);

    /**
     * 查询工作流实例执行结果
     * @param instanceId 实例id
     * @return 工作流执行结果
     */
    ResultData<WfSyncResult> querySyncResult(Long instanceId);
}