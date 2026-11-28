package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.form.entity.FormObjValue;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.workflow.dto.WfAgentRunRequest;
import com.lumkon.common.bean.workflow.dto.WfAgentToolDefinition;
import com.lumkon.common.bean.workflow.dto.WfAgentToolField;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.vo.WfRunVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowTriggerTypeEnum;
import com.lumkon.common.workflow.IWfSyncRunner;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.form.service.IFormService;
import com.lumkon.workflow.engine.WfAgentRunner;
import com.lumkon.workflow.service.IWorkflowInstanceService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.stubbing.Answer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 智能体工作流定义装配、结构化运行与有限等待测试
 */
public class WfAgentRunnerTest {
    private static final String FORM_JSON = "{\"formConfig\":{},\"widgetList\":["
            + "{\"type\":\"input\",\"config\":{\"code\":\"question\",\"label\":\"问题\",\"required\":true}},"
            + "{\"type\":\"number\",\"config\":{\"code\":\"amount\",\"label\":\"金额\",\"required\":true}},"
            + "{\"type\":\"select\",\"config\":{\"code\":\"category\",\"label\":\"类别\",\"options\":[{\"label\":\"差旅\",\"value\":\"travel\"}]}},"
            + "{\"type\":\"select-user\",\"config\":{\"code\":\"approver\",\"label\":\"审批人\",\"required\":true}},"
            + "{\"type\":\"upload-attachment\",\"config\":{\"code\":\"attachment\",\"label\":\"附件\"}}]}";
    private static final String BROKEN_FORM_JSON = "{\"formConfig\":{},\"widgetList\":["
            + "{\"type\":\"subTable\",\"config\":{\"code\":\"items\",\"label\":\"子表\"}}]}";
    private WfAgentRunner runner;
    private WfTemplateDao templateDao;
    private IFormService formService;
    private IWorkflowInstanceService instanceService;
    private IWfSyncRunner syncRunner;

    @BeforeEach
    void setUp() {
        runner = new WfAgentRunner();
        templateDao = mock(WfTemplateDao.class);
        formService = mock(IFormService.class);
        instanceService = mock(IWorkflowInstanceService.class);
        syncRunner = mock(IWfSyncRunner.class);
        ReflectionTestUtils.setField(runner, "templateDao", templateDao);
        ReflectionTestUtils.setField(runner, "formService", formService);
        ReflectionTestUtils.setField(runner, "instanceService", instanceService);
        ReflectionTestUtils.setField(runner, "syncRunner", syncRunner);
        ReflectionTestUtils.setField(runner, "maxWaitMs", 0L);
        SessionHolder.setCurrentUserId(20L);
        SessionHolder.setCurrentTenantId(103L);
        Integer accountType = AccountTypeEnum.COMMON.getValue();
        SessionHolder.setAccountType(accountType);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证绑定表单时工具定义仅保留简单控件且一律选填，必填字段描述保留失败提示，复杂控件不进参数，模板查询限定本租户启用状态
     */
    @Test
    void shouldBuildStructuredToolDefinition() {
        WfTemplateResult template = this.buildTemplate();
        template.setFormId(77L);
        List<WfTemplateResult> templates = List.of(template);
        WfTemplateDao stubbedDao = doReturn(templates).when(templateDao);
        WfTemplateQuery anyTemplateQuery = any(WfTemplateQuery.class);
        stubbedDao.queryTemplateList(anyTemplateQuery);
        this.stubFormJson(77L, FORM_JSON);
        List<Long> templateIds = List.of(9L);
        ResultData<List<WfAgentToolDefinition>> result = runner.queryAgentToolList(templateIds);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        List<WfAgentToolDefinition> definitions = result.getData();
        WfAgentToolDefinition definition = definitions.get(0);
        boolean formBound = definition.isFormBound();
        assertTrue(formBound);
        List<WfAgentToolField> fields = definition.getFields();
        int fieldCount = fields.size();
        assertEquals(3, fieldCount);
        WfAgentToolField amount = fields.get(1);
        String amountType = amount.getType();
        assertEquals("number", amountType);
        boolean amountRequired = amount.isRequired();
        assertFalse(amountRequired);
        String amountDescription = amount.getDescription();
        boolean amountHasHint = amountDescription.contains("必填，未填写将导致工作流执行失败");
        assertTrue(amountHasHint);
        WfAgentToolField category = fields.get(2);
        List<String> expectedOptions = List.of("travel");
        List<String> actualOptions = category.getOptionValues();
        assertEquals(expectedOptions, actualOptions);
        boolean noComplexField = true;
        for (WfAgentToolField field : fields) {
            String fieldCode = field.getCode();
            if ("approver".equals(fieldCode) || "attachment".equals(fieldCode)) {
                noComplexField = false;
            }
        }
        assertTrue(noComplexField);
        ArgumentCaptor<WfTemplateQuery> queryCaptor = ArgumentCaptor.forClass(WfTemplateQuery.class);
        WfTemplateDao verifiedDao = verify(templateDao);
        WfTemplateQuery capturedQuery = queryCaptor.capture();
        verifiedDao.queryTemplateList(capturedQuery);
        WfTemplateQuery query = queryCaptor.getValue();
        Long tenantId = query.getTenantId();
        assertEquals(103L, tenantId);
        Integer expectedStatus = StatusEnum.NORMAL.getValue();
        Integer actualStatus = query.getStatus();
        assertEquals(expectedStatus, actualStatus);
    }

    /**
     * 验证单模板Schema含不受支持控件时仅跳过该模板，其余模板正常装配
     */
    @Test
    void shouldSkipBrokenTemplateAndKeepOthers() {
        WfTemplateResult goodTemplate = this.buildTemplate();
        goodTemplate.setFormId(77L);
        WfTemplateResult brokenTemplate = this.buildTemplate();
        brokenTemplate.setId(10L);
        brokenTemplate.setFormId(88L);
        List<WfTemplateResult> templates = List.of(goodTemplate, brokenTemplate);
        WfTemplateDao stubbedDao = doReturn(templates).when(templateDao);
        WfTemplateQuery anyTemplateQuery = any(WfTemplateQuery.class);
        stubbedDao.queryTemplateList(anyTemplateQuery);
        Answer<ResultData<String>> answer = invocation -> {
            FormQuery formQuery = invocation.getArgument(0);
            Long formId = formQuery.getId();
            ResultData<String> formResult = new ResultData<>();
            if (Long.valueOf(88L).equals(formId)) {
                formResult.setData(BROKEN_FORM_JSON);
                formResult.setCode(ResultData.OK);
                return formResult;
            }
            formResult.setData(FORM_JSON);
            formResult.setCode(ResultData.OK);
            return formResult;
        };
        doAnswer(answer).when(formService).queryFormJson(any(FormQuery.class));
        List<Long> templateIds = List.of(9L, 10L);
        ResultData<List<WfAgentToolDefinition>> result = runner.queryAgentToolList(templateIds);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        List<WfAgentToolDefinition> definitions = result.getData();
        int definitionCount = definitions.size();
        assertEquals(1, definitionCount);
        Long keptTemplateId = definitions.get(0).getTemplateId();
        assertEquals(9L, keptTemplateId);
    }

    /**
     * 验证坏模板与无表单模板混排时无表单模板不受牵连
     */
    @Test
    void shouldKeepUnboundTemplateWhenOtherTemplateBroken() {
        WfTemplateResult textTemplate = this.buildTemplate();
        textTemplate.setId(11L);
        WfTemplateResult brokenTemplate = this.buildTemplate();
        brokenTemplate.setId(10L);
        brokenTemplate.setFormId(88L);
        List<WfTemplateResult> templates = List.of(textTemplate, brokenTemplate);
        WfTemplateDao stubbedDao = doReturn(templates).when(templateDao);
        WfTemplateQuery anyTemplateQuery = any(WfTemplateQuery.class);
        stubbedDao.queryTemplateList(anyTemplateQuery);
        ResultData<String> failResult = new ResultData<>();
        failResult.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
        IFormService stubbedFormService = doReturn(failResult).when(formService);
        FormQuery anyFormQuery = any(FormQuery.class);
        stubbedFormService.queryFormJson(anyFormQuery);
        List<Long> templateIds = List.of(11L, 10L);
        ResultData<List<WfAgentToolDefinition>> result = runner.queryAgentToolList(templateIds);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        List<WfAgentToolDefinition> definitions = result.getData();
        int definitionCount = definitions.size();
        assertEquals(1, definitionCount);
        WfAgentToolDefinition keptDefinition = definitions.get(0);
        boolean unboundKept = keptDefinition.isFormBound();
        assertFalse(unboundKept);
    }

    /**
     * 验证结构化参数转换为表单值并按可信AGENT触发类型异步启动，人工审核暂停作为正常终态立即返回且携带来源与幂等键
     */
    @Test
    void shouldRunAgentAndReturnPaused() {
        this.stubRunStart();
        Integer pausedStatus = WorkflowInstanceStatusEnum.PAUSED.getValue();
        WfSyncResult syncResult = this.buildSyncResult(pausedStatus);
        ResultData<WfSyncResult> queryResult = new ResultData<>();
        queryResult.setData(syncResult);
        queryResult.setCode(ResultData.OK);
        doReturn(queryResult).when(syncRunner).querySyncResult(100L);
        WfAgentRunRequest request = new WfAgentRunRequest();
        request.setTemplateId(9L);
        request.setInputText("报销申请");
        Map<String, Object> requestValues = Map.of("amount", 5, "category", "travel");
        request.setValues(requestValues);
        request.setTriggerId(789L);
        request.setRequestKey("request-1");
        ResultData<WfSyncResult> result = runner.runAgent(request);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        WfSyncResult actualResult = result.getData();
        Integer actualStatus = actualResult.getStatus();
        assertEquals(pausedStatus, actualStatus);
        ArgumentCaptor<WfRunVO> runCaptor = ArgumentCaptor.forClass(WfRunVO.class);
        ArgumentCaptor<Integer> triggerCaptor = ArgumentCaptor.forClass(Integer.class);
        IWorkflowInstanceService verifiedService = verify(instanceService);
        WfRunVO capturedRunVO = runCaptor.capture();
        Integer capturedTriggerType = triggerCaptor.capture();
        verifiedService.runWorkflow(capturedRunVO, capturedTriggerType);
        WfRunVO runVO = runCaptor.getValue();
        String inputText = runVO.getInputText();
        assertEquals("报销申请", inputText);
        Integer expectedTriggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        Integer actualCapturedTrigger = triggerCaptor.getValue();
        assertEquals(expectedTriggerType, actualCapturedTrigger);
        Integer voTriggerType = runVO.getTriggerType();
        assertNull(voTriggerType);
        Long triggerId = runVO.getTriggerId();
        assertEquals(789L, triggerId);
        String requestKey = runVO.getRequestKey();
        assertEquals("request-1", requestKey);
        List<FormObjValue> values = runVO.getValues();
        int valueCount = values.size();
        assertEquals(2, valueCount);
    }

    /**
     * 验证有限等待窗口为0时运行中实例立即返回成功响应，状态仍为运行中且不取消实例
     */
    @Test
    void shouldReturnRunningWhenWaitWindowEnds() {
        this.stubRunStart();
        Integer runningStatus = WorkflowInstanceStatusEnum.RUNNING.getValue();
        WfSyncResult syncResult = this.buildSyncResult(runningStatus);
        ResultData<WfSyncResult> queryResult = new ResultData<>();
        queryResult.setData(syncResult);
        queryResult.setCode(ResultData.OK);
        doReturn(queryResult).when(syncRunner).querySyncResult(100L);
        WfAgentRunRequest request = new WfAgentRunRequest();
        request.setTemplateId(9L);
        request.setInputText("长任务");
        ResultData<WfSyncResult> result = runner.runAgent(request);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        WfSyncResult actualResult = result.getData();
        Long actualInstanceId = actualResult.getInstanceId();
        assertEquals(100L, actualInstanceId);
        Integer actualStatus = actualResult.getStatus();
        assertEquals(runningStatus, actualStatus);
    }

    /**
     * 验证运行入口检测到循环调用时原样返回错误，不再查询实例状态或重复执行
     */
    @Test
    void shouldPropagateCycleRejection() {
        ResultData<WfInstance> runResult = new ResultData<>();
        runResult.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
        runResult.setMessage("检测到工作流循环调用");
        IWorkflowInstanceService stubbedService = doReturn(runResult).when(instanceService);
        WfRunVO anyRunVO = any(WfRunVO.class);
        Integer anyTrigger = any();
        stubbedService.runWorkflow(anyRunVO, anyTrigger);
        WfAgentRunRequest request = new WfAgentRunRequest();
        request.setTemplateId(9L);
        request.setInputText("循环任务");
        List<Long> callChain = List.of(9L);
        request.setCallChain(callChain);
        ResultData<WfSyncResult> result = runner.runAgent(request);
        Integer invalidParamCode = ErrorCodeEnum.INVALID_PARAM.getValue();
        int expectedCode = invalidParamCode.intValue();
        int actualCode = result.getCode();
        assertEquals(expectedCode, actualCode);
        String actualMessage = result.getMessage();
        assertEquals("检测到工作流循环调用", actualMessage);
        verifyNoInteractions(syncRunner);
    }

    /**
     * 打桩异步启动成功并返回固定实例id
     */
    private void stubRunStart() {
        WfInstance instance = new WfInstance();
        instance.setId(100L);
        ResultData<WfInstance> runResult = new ResultData<>();
        runResult.setData(instance);
        runResult.setCode(ResultData.OK);
        IWorkflowInstanceService stubbedService = doReturn(runResult).when(instanceService);
        WfRunVO anyRunVO = any(WfRunVO.class);
        Integer anyTrigger = any();
        stubbedService.runWorkflow(anyRunVO, anyTrigger);
    }

    /**
     * 打桩指定表单的Schema查询结果
     * @param formId 表单id
     * @param formJson 表单Schema
     */
    private void stubFormJson(Long formId, String formJson) {
        ResultData<String> formResult = new ResultData<>();
        formResult.setData(formJson);
        formResult.setCode(ResultData.OK);
        Answer<ResultData<String>> answer = invocation -> {
            FormQuery formQuery = invocation.getArgument(0);
            Long queryFormId = formQuery.getId();
            if (formId.equals(queryFormId)) {
                return formResult;
            }
            ResultData<String> missResult = new ResultData<>();
            missResult.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return missResult;
        };
        doAnswer(answer).when(formService).queryFormJson(any(FormQuery.class));
    }

    /**
     * 构造已发布启用模板
     * @return 模板结果
     */
    private WfTemplateResult buildTemplate() {
        WfTemplateResult template = new WfTemplateResult();
        template.setId(9L);
        template.setName("报销流");
        Integer normalStatus = StatusEnum.NORMAL.getValue();
        template.setStatus(normalStatus);
        template.setRevId(55L);
        return template;
    }

    /**
     * 构造实例执行状态
     * @param status 实例状态
     * @return 执行结果
     */
    private WfSyncResult buildSyncResult(Integer status) {
        WfSyncResult syncResult = new WfSyncResult();
        syncResult.setInstanceId(100L);
        syncResult.setTemplateName("报销流");
        syncResult.setStatus(status);
        WorkflowInstanceStatusEnum statusEnum = WorkflowInstanceStatusEnum.indexOf(status);
        String statusName = statusEnum.getDesc();
        syncResult.setStatusName(statusName);
        return syncResult;
    }
}
