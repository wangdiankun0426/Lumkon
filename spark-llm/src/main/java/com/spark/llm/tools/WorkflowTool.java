package com.spark.llm.tools;

import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.workflow.dto.WfSyncResult;
import com.spark.common.bean.workflow.query.WfTemplateQuery;
import com.spark.common.bean.workflow.result.WfTemplateResult;
import com.spark.common.enums.ModelUsageSceneEnum;
import com.spark.common.enums.StatusEnum;
import com.spark.common.llm.ModelUsageSceneHolder;
import com.spark.common.utils.CollectionUtil;
import com.spark.common.utils.JsonUtil;
import com.spark.common.utils.MapUtil;
import com.spark.common.utils.StringUtil;
import com.spark.common.workflow.IWfSyncRunner;
import com.spark.dao.workflow.WfTemplateDao;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.service.tool.ToolExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 工作流工具：把已发布工作流装配为Agent可调用工具，同步执行并返回结束节点输出文本
 */
@Component
public class WorkflowTool {
    private static final Logger logger = LoggerFactory.getLogger(WorkflowTool.class);
    @Autowired
    private WfTemplateDao wfTemplateDao;
    /**
     * 懒加载打破agentFactory经DAG执行器回到自身的循环依赖
     */
    @Autowired
    @Lazy
    private IWfSyncRunner wfSyncRunner;

    /**
     * 按工作流ID列表装配工具，仅开启且已发布的模板可装配
     * @param workflowIds 工作流ID列表
     * @return 工具规格与执行器映射
     */
    public Map<ToolSpecification, ToolExecutor> forAgent(List<Long> workflowIds) {
        Map<ToolSpecification, ToolExecutor> toolMap = new HashMap<>();
        if (CollectionUtil.isEmpty(workflowIds)) {
            return toolMap;
        }
        WfTemplateQuery query = new WfTemplateQuery();
        query.setIds(workflowIds);
        query.setStatus(StatusEnum.NORMAL.getValue());
        query.setPage(false);
        List<WfTemplateResult> templates = wfTemplateDao.queryTemplateList(query);
        if (CollectionUtil.isEmpty(templates)) {
            return toolMap;
        }
        for (WfTemplateResult template : templates) {
            if (template.getRevId() == null) {
                continue;
            }
            ToolSpecification specification = this.buildSpec(template);
            Long templateId = template.getId();
            ToolExecutor executor = (request, memoryId) -> this.runWorkflow(templateId, request);
            toolMap.put(specification, executor);
        }
        logger.info("workflow tools assembled, count={}", toolMap.size());
        return toolMap;
    }

    /**
     * 构建工具规格，名称为wf_前缀加模板id，单必填文本入参input
     * @param template 工作流模板
     * @return 工具规格
     */
    private ToolSpecification buildSpec(WfTemplateResult template) {
        String description = template.getName();
        if (StringUtil.isNotBlank(template.getDescription())) {
            description = description + "：" + template.getDescription();
        }
        description = description + "。传入input参数作为任务文本，返回工作流执行结果。";
        JsonObjectSchema parameters = JsonObjectSchema.builder()
                .addStringProperty("input", "任务输入文本")
                .required("input")
                .build();
        return ToolSpecification.builder()
                .name("wf_" + template.getId())
                .description(description)
                .parameters(parameters)
                .build();
    }

    /**
     * 执行工作流工具调用，失败返回中文错误文案交由模型决策
     * @param templateId 工作流模板id
     * @param request 工具调用请求
     * @return 执行结果文本
     */
    private String runWorkflow(Long templateId, ToolExecutionRequest request) {
        Map<String, String> arguments = JsonUtil.parseMap(request.arguments());
        String input = MapUtil.getStringVal(arguments, "input");
        if (StringUtil.isBlank(input)) {
            return "输入参数input不能为空";
        }
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.WORKFLOW_TOOL);
        try {
            ResultData<WfSyncResult> runResult = wfSyncRunner.runSync(templateId, input);
            if (runResult.getCode() != ResultData.OK) {
                String errorMsg = runResult.getMessage();
                logger.warn("workflow tool execute failed, templateId={}, errMsg={}", templateId, errorMsg);
                return "工作流执行失败: " + errorMsg;
            }
            WfSyncResult syncResult = runResult.getData();
            String text = syncResult == null ? null : syncResult.getText();
            if (StringUtil.isBlank(text)) {
                return "工作流执行成功，无输出内容";
            }
            return text;
        } finally {
            ModelUsageSceneHolder.pop();
        }
    }
}