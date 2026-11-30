package com.lumkon.test.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.dto.WfAgentRunRequest;
import com.lumkon.common.bean.workflow.dto.WfAgentToolDefinition;
import com.lumkon.common.bean.workflow.dto.WfAgentToolField;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.llm.runner.IWfAgentRunner;
import com.lumkon.llm.tools.WorkflowExecutionRegistry;
import com.lumkon.llm.tools.WorkflowTool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.service.tool.ToolExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.verification.VerificationMode;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doReturn;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 18:00:00
 * 工作流工具结构化装配、执行状态与幂等参数测试
 */
public class RunWorkflowToolTest {
    private WorkflowTool workflowTool;
    private IWfAgentRunner wfAgentRunner;
    private WorkflowExecutionRegistry executionRegistry;

    @BeforeEach
    void setUp() {
        workflowTool = new WorkflowTool();
        wfAgentRunner = mock(IWfAgentRunner.class);
        executionRegistry = new WorkflowExecutionRegistry();
        executionRegistry.startTurn(1L, 789L);
        ReflectionTestUtils.setField(workflowTool, "wfAgentRunner", wfAgentRunner);
        ReflectionTestUtils.setField(workflowTool, "executionRegistry", executionRegistry);
    }

    /**
     * 验证无表单工作流保留单必填input规格并返回执行输出、实例id和幂等请求键
     */
    @Test
    void shouldAssembleAndExecuteTextWorkflow() {
        WfAgentToolDefinition definition = this.buildTextDefinition();
        this.stubDefinitions(definition);
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolSpecification specification = toolMap.keySet().iterator().next();
        JsonObjectSchema parameters = specification.parameters();
        assertEquals(List.of("input"), parameters.required());
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        Integer successStatus = WorkflowInstanceStatusEnum.SUCCESS.getValue();
        WfSyncResult syncResult = this.buildResult(successStatus);
        syncResult.setText("翻译完成");
        ResultData<WfSyncResult> runResult = new ResultData<>();
        runResult.setData(syncResult);
        runResult.setCode(ResultData.OK);
        IWfAgentRunner stubbedRunner = doReturn(runResult).when(wfAgentRunner);
        WfAgentRunRequest anyRequest = any(WfAgentRunRequest.class);
        stubbedRunner.runAgent(anyRequest);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"任务文本\"}").build();
        ModelUsageSceneEnum originalScene = ModelUsageSceneHolder.current();
        String text = executor.execute(request, 1L);
        Map<String, Object> resultMap = JsonUtil.toMap(text);
        Number instanceId = (Number) resultMap.get("instanceId");
        long actualInstanceId = instanceId.longValue();
        assertEquals(100L, actualInstanceId);
        Object output = resultMap.get("output");
        assertEquals("翻译完成", output);
        Object message = resultMap.get("message");
        assertEquals("工作流执行成功", message);
        ModelUsageSceneEnum currentScene = ModelUsageSceneHolder.current();
        assertEquals(originalScene, currentScene);
        ArgumentCaptor<WfAgentRunRequest> requestCaptor = ArgumentCaptor.forClass(WfAgentRunRequest.class);
        IWfAgentRunner verifiedRunner = verify(wfAgentRunner);
        WfAgentRunRequest capturedRequest = requestCaptor.capture();
        verifiedRunner.runAgent(capturedRequest);
        WfAgentRunRequest agentRequest = requestCaptor.getValue();
        String inputText = agentRequest.getInputText();
        assertEquals("任务文本", inputText);
        Long triggerId = agentRequest.getTriggerId();
        assertEquals(789L, triggerId);
        String requestKey = agentRequest.getRequestKey();
        assertNotNull(requestKey);
        List<WfSyncResult> executions = executionRegistry.getExecutions(1L);
        int executionCount = executions.size();
        assertEquals(1, executionCount);
    }

    /**
     * 验证绑定表单时input恒必填、values整体选填，数值与枚举字段类型来自表单定义
     */
    @Test
    void shouldAssembleStructuredFormSchema() {
        WfAgentToolDefinition definition = this.buildFormDefinition();
        this.stubDefinitions(definition);
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolSpecification specification = toolMap.keySet().iterator().next();
        JsonObjectSchema parameters = specification.parameters();
        List<String> expectedRequiredValues = List.of("input");
        List<String> actualRequiredValues = parameters.required();
        assertEquals(expectedRequiredValues, actualRequiredValues);
        JsonObjectSchema values = (JsonObjectSchema) parameters.properties().get("values");
        boolean containsAmount = values.properties().containsKey("amount");
        assertTrue(containsAmount);
        boolean containsCategory = values.properties().containsKey("category");
        assertTrue(containsCategory);
        List<String> actualRequiredAmount = values.required();
        boolean valuesOptional = actualRequiredAmount == null || actualRequiredAmount.isEmpty();
        assertTrue(valuesOptional);
    }

    /**
     * 验证运行中状态作为正常结果返回并明确禁止重复调用，同时登记实例附件
     */
    @Test
    void shouldReturnRunningStatusWithoutFailure() {
        WfAgentToolDefinition definition = this.buildTextDefinition();
        this.stubDefinitions(definition);
        List<Long> workflowIds = List.of(9L);
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(workflowIds);
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        Integer runningStatus = WorkflowInstanceStatusEnum.RUNNING.getValue();
        WfSyncResult syncResult = this.buildResult(runningStatus);
        ResultData<WfSyncResult> runResult = new ResultData<>();
        runResult.setData(syncResult);
        runResult.setCode(ResultData.OK);
        IWfAgentRunner stubbedRunner = doReturn(runResult).when(wfAgentRunner);
        WfAgentRunRequest anyRequest = any(WfAgentRunRequest.class);
        stubbedRunner.runAgent(anyRequest);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"任务文本\"}").build();
        String text = executor.execute(request, 1L);
        Map<String, Object> resultMap = JsonUtil.toMap(text);
        Object messageValue = resultMap.get("message");
        String message = String.valueOf(messageValue);
        boolean running = message.contains("仍在运行");
        assertTrue(running);
        boolean noDuplicateCall = message.contains("请勿重复调用");
        assertTrue(noDuplicateCall);
        boolean containsOutput = resultMap.containsKey("output");
        assertFalse(containsOutput);
    }

    /**
     * 验证表单工作流把values原样转为运行请求并保留全局input
     */
    @Test
    void shouldPassStructuredValuesToRunner() {
        WfAgentToolDefinition definition = this.buildFormDefinition();
        this.stubDefinitions(definition);
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        Integer pausedStatus = WorkflowInstanceStatusEnum.PAUSED.getValue();
        WfSyncResult syncResult = this.buildResult(pausedStatus);
        ResultData<WfSyncResult> runResult = new ResultData<>();
        runResult.setData(syncResult);
        runResult.setCode(ResultData.OK);
        IWfAgentRunner stubbedRunner = doReturn(runResult).when(wfAgentRunner);
        WfAgentRunRequest anyRequest = any(WfAgentRunRequest.class);
        stubbedRunner.runAgent(anyRequest);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"报销申请\",\"values\":{\"amount\":5,\"category\":\"travel\"}}").build();
        String text = executor.execute(request, 1L);
        Map<String, Object> resultMap = JsonUtil.toMap(text);
        Object messageValue = resultMap.get("message");
        String message = String.valueOf(messageValue);
        boolean waitingForAudit = message.contains("等待人工审核");
        assertTrue(waitingForAudit);
        ArgumentCaptor<WfAgentRunRequest> requestCaptor = ArgumentCaptor.forClass(WfAgentRunRequest.class);
        IWfAgentRunner verifiedRunner = verify(wfAgentRunner);
        WfAgentRunRequest capturedRequest = requestCaptor.capture();
        verifiedRunner.runAgent(capturedRequest);
        WfAgentRunRequest agentRequest = requestCaptor.getValue();
        String inputText = agentRequest.getInputText();
        assertEquals("报销申请", inputText);
        Map<String, Object> values = agentRequest.getValues();
        Object amount = values.get("amount");
        assertEquals(5, amount);
        Object category = values.get("category");
        assertEquals("travel", category);
    }

    /**
     * 验证input为空时表单与无表单工作流均快速失败且不启动工作流
     */
    @Test
    void shouldRejectMissingRequiredArguments() {
        WfAgentToolDefinition formDefinition = this.buildFormDefinition();
        this.stubDefinitions(formDefinition);
        List<Long> formWorkflowIds = List.of(9L);
        Map<ToolSpecification, ToolExecutor> formTools = workflowTool.forAgent(formWorkflowIds);
        ToolExecutor formExecutor = this.findExecutor(formTools, "wf_9");
        ToolExecutionRequest formRequest = ToolExecutionRequest.builder().name("wf_9").arguments("{}").build();
        String formMessage = formExecutor.execute(formRequest, 1L);
        assertEquals("输入参数input不能为空", formMessage);
        WfAgentToolDefinition textDefinition = this.buildTextDefinition();
        this.stubDefinitions(textDefinition);
        List<Long> textWorkflowIds = List.of(9L);
        Map<ToolSpecification, ToolExecutor> textTools = workflowTool.forAgent(textWorkflowIds);
        ToolExecutor textExecutor = this.findExecutor(textTools, "wf_9");
        ToolExecutionRequest textRequest = ToolExecutionRequest.builder().name("wf_9").arguments("{}").build();
        String textMessage = textExecutor.execute(textRequest, 1L);
        assertEquals("输入参数input不能为空", textMessage);
        VerificationMode neverMode = never();
        IWfAgentRunner verifiedRunner = verify(wfAgentRunner, neverMode);
        WfAgentRunRequest anyRequest = any(WfAgentRunRequest.class);
        verifiedRunner.runAgent(anyRequest);
    }

    /**
     * 验证表单工作流仅传input不传values时视为空提交正常启动，灌入与服务端校验兜底
     */
    @Test
    void shouldExecuteFormWorkflowWithoutValues() {
        WfAgentToolDefinition definition = this.buildFormDefinition();
        this.stubDefinitions(definition);
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        Integer successStatus = WorkflowInstanceStatusEnum.SUCCESS.getValue();
        WfSyncResult syncResult = this.buildResult(successStatus);
        syncResult.setText("已处理");
        ResultData<WfSyncResult> runResult = new ResultData<>();
        runResult.setData(syncResult);
        runResult.setCode(ResultData.OK);
        IWfAgentRunner stubbedRunner = doReturn(runResult).when(wfAgentRunner);
        WfAgentRunRequest anyRequest = any(WfAgentRunRequest.class);
        stubbedRunner.runAgent(anyRequest);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"帮我报销\"}").build();
        String text = executor.execute(request, 1L);
        Map<String, Object> resultMap = JsonUtil.toMap(text);
        Object output = resultMap.get("output");
        assertEquals("已处理", output);
        ArgumentCaptor<WfAgentRunRequest> requestCaptor = ArgumentCaptor.forClass(WfAgentRunRequest.class);
        IWfAgentRunner verifiedRunner = verify(wfAgentRunner);
        WfAgentRunRequest capturedRequest = requestCaptor.capture();
        verifiedRunner.runAgent(capturedRequest);
        WfAgentRunRequest agentRequest = requestCaptor.getValue();
        Map<String, Object> values = agentRequest.getValues();
        assertNull(values);
        String requestKey = agentRequest.getRequestKey();
        assertNotNull(requestKey);
    }

    /**
     * 验证id列表为空时直接返回空映射且不查询工作流定义
     */
    @Test
    void shouldReturnEmptyForNoIds() {
        Map<ToolSpecification, ToolExecutor> nullIdsMap = workflowTool.forAgent(null);
        Map<ToolSpecification, ToolExecutor> emptyIdsMap = workflowTool.forAgent(new ArrayList<>());
        boolean nullIdsEmpty = nullIdsMap.isEmpty();
        assertTrue(nullIdsEmpty);
        boolean emptyIdsEmpty = emptyIdsMap.isEmpty();
        assertTrue(emptyIdsEmpty);
        verifyNoInteractions(wfAgentRunner);
    }

    /**
     * 验证工作流启动失败时返回中文错误文案且不登记实例
     */
    @Test
    void shouldReturnErrorTextOnFailure() {
        WfAgentToolDefinition definition = this.buildTextDefinition();
        this.stubDefinitions(definition);
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        ResultData<WfSyncResult> failResult = new ResultData<>();
        failResult.setMessage("子流程失败");
        IWfAgentRunner stubbedRunner = doReturn(failResult).when(wfAgentRunner);
        WfAgentRunRequest anyRequest = any(WfAgentRunRequest.class);
        stubbedRunner.runAgent(anyRequest);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"任务文本\"}").build();
        String text = executor.execute(request, 1L);
        assertEquals("工作流执行失败: 子流程失败", text);
        List<WfSyncResult> executions = executionRegistry.getExecutions(1L);
        boolean executionsEmpty = executions.isEmpty();
        assertTrue(executionsEmpty);
    }

    /**
     * 验证聊天状态解析同时兼容结构化工具结果与直接中文错误文本，非JSON内容原样返回不抛异常
     */
    @Test
    void shouldDescribePlainAndStructuredResults() {
        String plainText = "工作流执行失败: 参数错误";
        String plainMessage = executionRegistry.describeResult(plainText);
        assertEquals(plainText, plainMessage);
        Map<String, String> structuredResult = Map.of("message", "工作流已提交，仍在运行");
        String structuredText = JsonUtil.toString(structuredResult);
        String structuredMessage = executionRegistry.describeResult(structuredText);
        assertEquals("工作流已提交，仍在运行", structuredMessage);
    }

    /**
     * 打桩工作流工具定义查询
     * @param definition 工具定义
     */
    private void stubDefinitions(WfAgentToolDefinition definition) {
        ResultData<List<WfAgentToolDefinition>> result = new ResultData<>();
        List<WfAgentToolDefinition> definitions = List.of(definition);
        result.setData(definitions);
        result.setCode(ResultData.OK);
        IWfAgentRunner stubbedRunner = doReturn(result).when(wfAgentRunner);
        List<Long> anyTemplateIds = anyList();
        stubbedRunner.queryAgentToolList(anyTemplateIds);
    }

    /**
     * 构造无表单工作流定义
     * @return 工作流定义
     */
    private WfAgentToolDefinition buildTextDefinition() {
        WfAgentToolDefinition definition = new WfAgentToolDefinition();
        definition.setTemplateId(9L);
        definition.setName("翻译流");
        definition.setDescription("把文本翻译成英文");
        return definition;
    }

    /**
     * 构造带数值和枚举字段的表单工作流定义
     * @return 工作流定义
     */
    private WfAgentToolDefinition buildFormDefinition() {
        WfAgentToolDefinition definition = this.buildTextDefinition();
        definition.setFormBound(true);
        WfAgentToolField amount = new WfAgentToolField();
        amount.setCode("amount");
        amount.setType("number");
        amount.setRequired(true);
        amount.setDescription("金额");
        WfAgentToolField category = new WfAgentToolField();
        category.setCode("category");
        category.setType("select");
        category.setDescription("类别");
        List<String> optionValues = List.of("travel", "office");
        category.setOptionValues(optionValues);
        List<WfAgentToolField> fields = List.of(amount, category);
        definition.setFields(fields);
        return definition;
    }

    /**
     * 构造工作流执行结果
     * @param status 实例状态
     * @return 执行结果
     */
    private WfSyncResult buildResult(Integer status) {
        WfSyncResult syncResult = new WfSyncResult();
        syncResult.setInstanceId(100L);
        syncResult.setTemplateName("翻译流");
        syncResult.setStatus(status);
        WorkflowInstanceStatusEnum statusEnum = WorkflowInstanceStatusEnum.indexOf(status);
        String statusName = statusEnum.getDesc();
        syncResult.setStatusName(statusName);
        return syncResult;
    }

    /**
     * 按工具名查找执行器
     * @param toolMap 工具映射
     * @param toolName 工具名
     * @return 工具执行器
     */
    private ToolExecutor findExecutor(Map<ToolSpecification, ToolExecutor> toolMap, String toolName) {
        for (Map.Entry<ToolSpecification, ToolExecutor> entry : toolMap.entrySet()) {
            ToolSpecification specification = entry.getKey();
            String specificationName = specification.name();
            if (toolName.equals(specificationName)) {
                return entry.getValue();
            }
        }
        throw new IllegalStateException("工具未装配: " + toolName);
    }
}
