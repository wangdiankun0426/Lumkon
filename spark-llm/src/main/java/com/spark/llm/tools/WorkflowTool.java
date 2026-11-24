package com.spark.llm.tools;

import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.workflow.dto.WfAgentRunRequest;
import com.spark.common.bean.workflow.dto.WfAgentToolDefinition;
import com.spark.common.bean.workflow.dto.WfAgentToolField;
import com.spark.common.bean.workflow.dto.WfSyncResult;
import com.spark.common.enums.ModelUsageSceneEnum;
import com.spark.common.enums.WorkflowInstanceStatusEnum;
import com.spark.common.llm.ModelUsageSceneHolder;
import com.spark.common.utils.CollectionUtil;
import com.spark.common.utils.EncryptUtil;
import com.spark.common.utils.JsonUtil;
import com.spark.common.utils.MapUtil;
import com.spark.common.utils.StringUtil;
import com.spark.common.workflow.IWfAgentRunner;
import com.spark.common.workflow.WorkflowCallStackHolder;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.service.tool.ToolExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 工作流工具：把已发布工作流装配为结构化Agent工具并返回可追踪执行状态
 */
@Component
public class WorkflowTool {
    private static final Logger logger = LoggerFactory.getLogger(WorkflowTool.class);
    private static final int MAX_OUTPUT_TEXT_LENGTH = 4000;
    @Autowired
    @Lazy
    private IWfAgentRunner wfAgentRunner;
    @Autowired
    private WorkflowExecutionRegistry executionRegistry;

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
        ResultData<List<WfAgentToolDefinition>> definitionResult = wfAgentRunner.queryAgentToolList(workflowIds);
        if (definitionResult.getCode() != ResultData.OK) {
            String errorMsg = definitionResult.getMessage();
            logger.warn("workflow tools assemble failed, errMsg={}", errorMsg);
            return toolMap;
        }
        List<WfAgentToolDefinition> definitions = definitionResult.getData();
        if (CollectionUtil.isEmpty(definitions)) {
            return toolMap;
        }
        for (WfAgentToolDefinition definition : definitions) {
            ToolSpecification specification = this.buildSpec(definition);
            ToolExecutor executor = (request, memoryId) -> this.runWorkflow(definition, request, memoryId);
            toolMap.put(specification, executor);
        }
        logger.info("workflow tools assembled, count={}", toolMap.size());
        return toolMap;
    }

    /**
     * 构建工具规格，表单工作流使用结构化values参数
     * @param definition 工作流工具定义
     * @return 工具规格
     */
    private ToolSpecification buildSpec(WfAgentToolDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("工作流工具定义不能为空");
        }
        String description = definition.getName();
        String definitionDescription = definition.getDescription();
        if (StringUtil.isNotBlank(definitionDescription)) {
            description = description + "：" + definitionDescription;
        }
        description = description + "。意图明确匹配时调用，缺少必填参数先追问，不得重复提交已返回实例的任务。";
        Long templateId = definition.getTemplateId();
        String toolName = "wf_" + templateId;
        JsonObjectSchema.Builder parameters = JsonObjectSchema.builder().additionalProperties(false);
        parameters.addStringProperty("input", "用户原始需求文本");
        if (!definition.isFormBound()) {
            parameters.required("input");
            JsonObjectSchema parameterSchema = parameters.build();
            return ToolSpecification.builder()
                    .name(toolName)
                    .description(description)
                    .parameters(parameterSchema)
                    .build();
        }
        JsonObjectSchema.Builder values = JsonObjectSchema.builder()
                .description("工作流输入表单字段值")
                .additionalProperties(false);
        List<String> requiredFields = new ArrayList<>();
        List<WfAgentToolField> fields = definition.getFields();
        if (fields != null) {
            for (WfAgentToolField field : fields) {
                String code = field.getCode();
                String fieldDescription = field.getDescription();
                List<String> optionValues = field.getOptionValues();
                String fieldType = field.getType();
                if (CollectionUtil.isNotEmpty(optionValues)) {
                    values.addEnumProperty(code, optionValues, fieldDescription);
                } else if ("number".equals(fieldType)) {
                    values.addNumberProperty(code, fieldDescription);
                } else {
                    values.addStringProperty(code, fieldDescription);
                }
                if (field.isRequired()) {
                    requiredFields.add(code);
                }
            }
        }
        values.required(requiredFields);
        JsonObjectSchema valuesSchema = values.build();
        parameters.addProperty("values", valuesSchema);
        parameters.required("values");
        JsonObjectSchema parameterSchema = parameters.build();
        return ToolSpecification.builder()
                .name(toolName)
                .description(description)
                .parameters(parameterSchema)
                .build();
    }

    /**
     * 执行工作流工具调用并返回结构化状态
     * @param definition 工作流工具定义
     * @param request 工具调用请求
     * @param memoryId 会话记忆id
     * @return 执行结果JSON文本
     */
    private String runWorkflow(WfAgentToolDefinition definition, ToolExecutionRequest request, Object memoryId) {
        if (definition == null || request == null) {
            return "工作流调用参数不能为空";
        }
        String argumentText = request.arguments();
        Map<String, Object> arguments = JsonUtil.toMap(argumentText);
        if (arguments == null) {
            return "输入参数格式不正确";
        }
        String input = MapUtil.getStringVal(arguments, "input");
        Map<String, Object> values = JsonUtil.getMap(arguments, "values");
        if (definition.isFormBound() && values == null) {
            return "输入参数values不能为空";
        }
        if (!definition.isFormBound() && StringUtil.isBlank(input)) {
            return "输入参数input不能为空";
        }
        WfAgentRunRequest runRequest = new WfAgentRunRequest();
        Long templateId = definition.getTemplateId();
        runRequest.setTemplateId(templateId);
        runRequest.setInputText(input);
        runRequest.setValues(values);
        Long sourceMessageId = executionRegistry.getSourceMessageId(memoryId);
        runRequest.setTriggerId(sourceMessageId);
        String requestKey = this.buildRequestKey(sourceMessageId, templateId, arguments);
        runRequest.setRequestKey(requestKey);
        List<Long> callChain = WorkflowCallStackHolder.getCallChain();
        runRequest.setCallChain(callChain);
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.WORKFLOW_TOOL);
        try {
            ResultData<WfSyncResult> runResult = wfAgentRunner.runAgent(runRequest);
            if (runResult.getCode() != ResultData.OK) {
                String errorMsg = runResult.getMessage();
                logger.warn("workflow tool execute failed, templateId={}, errMsg={}", templateId, errorMsg);
                return "工作流执行失败: " + errorMsg;
            }
            WfSyncResult syncResult = runResult.getData();
            executionRegistry.record(memoryId, syncResult);
            return this.buildResultText(syncResult);
        } finally {
            ModelUsageSceneHolder.pop();
        }
    }

    /**
     * 构建幂等请求键
     * @param sourceMessageId 来源用户消息id
     * @param templateId 工作流模板id
     * @param arguments 工具参数
     * @return 幂等请求键
     */
    private String buildRequestKey(Long sourceMessageId, Long templateId, Map<String, Object> arguments) {
        if (sourceMessageId == null || templateId == null || arguments == null) {
            return null;
        }
        Map<String, Object> canonical = new TreeMap<>(arguments);
        Map<String, Object> values = JsonUtil.getMap(arguments, "values");
        if (values != null) {
            Map<String, Object> sortedValues = new TreeMap<>(values);
            canonical.put("values", sortedValues);
        }
        String canonicalText = JsonUtil.toString(canonical);
        String digest = EncryptUtil.md5(canonicalText);
        return sourceMessageId + "-" + templateId + "-" + digest;
    }

    /**
     * 构建模型可读取的结构化执行结果
     * @param syncResult 工作流执行结果
     * @return 执行结果JSON文本
     */
    private String buildResultText(WfSyncResult syncResult) {
        if (syncResult == null) {
            return "工作流执行结果为空";
        }
        Map<String, Object> result = new LinkedHashMap<>();
        Long instanceId = syncResult.getInstanceId();
        result.put("instanceId", instanceId);
        String templateName = syncResult.getTemplateName();
        result.put("workflowName", templateName);
        Integer status = syncResult.getStatus();
        result.put("status", status);
        String statusName = syncResult.getStatusName();
        result.put("statusName", statusName);
        String message = this.resolveStatusMessage(syncResult);
        result.put("message", message);
        String errorMsg = syncResult.getErrorMsg();
        result.put("errorMsg", errorMsg);
        if (WorkflowInstanceStatusEnum.SUCCESS.getValue().equals(status)) {
            String output = syncResult.getText();
            boolean truncated = output != null && output.length() > MAX_OUTPUT_TEXT_LENGTH;
            if (truncated) {
                output = output.substring(0, MAX_OUTPUT_TEXT_LENGTH);
            }
            result.put("output", output);
            result.put("outputTruncated", truncated);
        }
        return JsonUtil.toString(result);
    }

    /**
     * 生成工作流执行状态说明
     * @param syncResult 工作流执行结果
     * @return 状态说明
     */
    private String resolveStatusMessage(WfSyncResult syncResult) {
        if (syncResult == null) {
            return "工作流执行结果为空";
        }
        Integer status = syncResult.getStatus();
        if (WorkflowInstanceStatusEnum.SUCCESS.getValue().equals(status)) {
            String text = syncResult.getText();
            if (StringUtil.isBlank(text)) {
                return "工作流执行成功，无输出内容";
            }
            return "工作流执行成功";
        }
        if (WorkflowInstanceStatusEnum.RUNNING.getValue().equals(status)) {
            return "工作流已提交，仍在运行，请勿重复调用";
        }
        if (WorkflowInstanceStatusEnum.PAUSED.getValue().equals(status)) {
            return "工作流已暂停，等待人工审核，请勿重复调用";
        }
        if (WorkflowInstanceStatusEnum.FAILED.getValue().equals(status)) {
            return "工作流执行失败，请根据errorMsg说明原因";
        }
        if (WorkflowInstanceStatusEnum.REJECTED.getValue().equals(status)) {
            return "工作流已驳回";
        }
        return "工作流当前状态为" + syncResult.getStatusName() + "，请勿重复调用";
    }
}
