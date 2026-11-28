package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.BaseContext;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.form.entity.FormObjValue;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.form.result.FormResult;
import com.lumkon.common.bean.form.vo.FormObjValueVO;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.query.WfInstanceQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateVersionQuery;
import com.lumkon.common.bean.workflow.result.WfInstanceResult;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.result.WfTemplateVersionResult;
import com.lumkon.common.bean.workflow.vo.WfRunVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowTriggerTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.form.FormObjDao;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.dao.workflow.WfTemplateVersionDao;
import com.lumkon.form.service.IFormObjValueService;
import com.lumkon.form.service.IFormService;
import com.lumkon.workflow.engine.DagExecutor;
import com.lumkon.workflow.service.impl.WorkflowInstanceServiceImpl;
import org.junit.jupiter.api.AfterEach;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
 * 工作流统一运行准备、幂等复用、智能体触发灌入与审核恢复测试
 */
public class WorkflowInstanceServiceImplTest {
    private static final String AGENT_FORM_JSON = "{\"formConfig\":{},\"widgetList\":["
            + "{\"type\":\"input\",\"config\":{\"code\":\"question\",\"label\":\"问题\",\"required\":true}},"
            + "{\"type\":\"number\",\"config\":{\"code\":\"amount\",\"label\":\"金额\",\"required\":true}},"
            + "{\"type\":\"select-user\",\"config\":{\"code\":\"approver\",\"label\":\"审批人\",\"required\":true}}]}";
    private static final String INPUT_CODE_FORM_JSON = "{\"formConfig\":{},\"widgetList\":["
            + "{\"type\":\"textarea\",\"config\":{\"code\":\"input\",\"label\":\"需求\",\"required\":true}}]}";
    private WorkflowInstanceServiceImpl service;
    private WfInstanceDao instanceDao;
    private WfTemplateDao templateDao;
    private WfTemplateVersionDao templateVersionDao;
    private DagExecutor dagExecutor;
    private IFormObjValueService formObjValueService;
    private IFormService formService;
    private FormObjDao formObjDao;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        service = new WorkflowInstanceServiceImpl();
        instanceDao = mock(WfInstanceDao.class);
        templateDao = mock(WfTemplateDao.class);
        templateVersionDao = mock(WfTemplateVersionDao.class);
        dagExecutor = mock(DagExecutor.class);
        formObjValueService = mock(IFormObjValueService.class);
        formService = mock(IFormService.class);
        formObjDao = mock(FormObjDao.class);
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(service, "instanceDao", instanceDao);
        ReflectionTestUtils.setField(service, "templateDao", templateDao);
        ReflectionTestUtils.setField(service, "templateVersionDao", templateVersionDao);
        ReflectionTestUtils.setField(service, "dagExecutor", dagExecutor);
        ReflectionTestUtils.setField(service, "formObjValueService", formObjValueService);
        ReflectionTestUtils.setField(service, "formService", formService);
        ReflectionTestUtils.setField(service, "formObjDao", formObjDao);
        ReflectionTestUtils.setField(service, "redisService", redisService);
        RedisService valueRedisService = doReturn("100").when(redisService);
        String valueKey = anyString();
        valueRedisService.getValue(valueKey);
        RedisService incrementRedisService = doReturn(200L).when(redisService);
        String incrementKey = anyString();
        Long incrementValue = eq(100L);
        incrementRedisService.incr(incrementKey, incrementValue);
        WfInstanceDao stubbedInstanceDao = doReturn(1).when(instanceDao);
        WfInstance newInstance = any(WfInstance.class);
        stubbedInstanceDao.insertDB(newInstance);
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
     * 验证智能体可信触发运行准备后需求文本灌入第一个文本字段并豁免复杂必填，值、显示值、字段类型、全局input、来源和调用链完整进入DAG上下文
     */
    @Test
    void shouldPrepareUnifiedAgentContext() {
        WfTemplateResult template = this.buildTemplate();
        template.setFormId(77L);
        this.stubTemplate(template);
        this.stubFormDetail(88L);
        this.stubAgentSchema(AGENT_FORM_JSON);
        List<String> receivedCodes = new ArrayList<>();
        this.stubSaveRecordsReceived(receivedCodes);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        FormObjValue original = new FormObjValue();
        original.setCode("amount");
        original.setValue("5");
        List<FormObjValue> originalValues = List.of(original);
        runVO.setValues(originalValues);
        runVO.setInputText("原始需求");
        runVO.setTriggerId(789L);
        List<Long> initialCallChain = List.of(1L);
        runVO.setCallChain(initialCallChain);
        Integer agentTriggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        ResultData<WfInstance> result = service.runWorkflow(runVO, agentTriggerType);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        ArgumentCaptor<FormObjValueVO> valueCaptor = ArgumentCaptor.forClass(FormObjValueVO.class);
        ArgumentCaptor<Boolean> skipCaptor = ArgumentCaptor.forClass(Boolean.class);
        IFormObjValueService verifiedValueService = verify(formObjValueService);
        FormObjValueVO capturedVO = valueCaptor.capture();
        Boolean capturedSkip = skipCaptor.capture();
        verifiedValueService.saveFormObjValues(capturedVO, capturedSkip);
        boolean skipValue = skipCaptor.getValue();
        assertTrue(skipValue);
        boolean receivedAmount = receivedCodes.contains("amount");
        boolean receivedQuestion = receivedCodes.contains("question");
        assertTrue(receivedAmount);
        assertTrue(receivedQuestion);
        ArgumentCaptor<BaseContext> contextCaptor = ArgumentCaptor.forClass(BaseContext.class);
        DagExecutor verifiedDagExecutor = verify(dagExecutor);
        BaseContext contextArg = contextCaptor.capture();
        String dagJson = anyString();
        verifiedDagExecutor.executeAsync(contextArg, dagJson);
        BaseContext context = contextCaptor.getValue();
        Map<?, ?> valueMap = (Map<?, ?>) context.get("valueMap");
        Map<?, ?> showValueMap = (Map<?, ?>) context.get("showValueMap");
        Map<?, ?> valueTypeMap = (Map<?, ?>) context.get("valueTypeMap");
        Object amount = valueMap.get("amount");
        assertEquals("5", amount);
        Object input = valueMap.get("input");
        assertEquals("原始需求", input);
        Object showAmount = showValueMap.get("amount");
        assertEquals("5", showAmount);
        Object amountType = valueTypeMap.get("amount");
        assertEquals("number", amountType);
        List<Long> callChain = (List<Long>) context.get("callChain");
        List<Long> expectedCallChain = List.of(1L, 9L);
        assertEquals(expectedCallChain, callChain);
        WfInstance instance = result.getData();
        Integer actualTriggerType = instance.getTriggerType();
        assertEquals(agentTriggerType, actualTriggerType);
        Long triggerId = runVO.getTriggerId();
        assertEquals(789L, triggerId);
        String inputText = instance.getInputText();
        assertEquals("原始需求", inputText);
        String callChainJson = instance.getCallChain();
        List<Long> storedChain = JsonUtil.toList(callChainJson, Long.class);
        assertEquals(expectedCallChain, storedChain);
    }

    /**
     * 验证模型已显式提交第一个文本字段时不重复灌入，避免同码重复提交
     */
    @Test
    void shouldNotInjectWhenModelProvidedTextField() {
        WfTemplateResult template = this.buildTemplate();
        template.setFormId(77L);
        this.stubTemplate(template);
        this.stubFormDetail(88L);
        this.stubAgentSchema(AGENT_FORM_JSON);
        List<String> receivedCodes = new ArrayList<>();
        this.stubSaveRecordsReceived(receivedCodes);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        FormObjValue questionValue = new FormObjValue();
        questionValue.setCode("question");
        questionValue.setValue("模型已填写的问题");
        FormObjValue amountValue = new FormObjValue();
        amountValue.setCode("amount");
        amountValue.setValue("5");
        List<FormObjValue> originalValues = List.of(questionValue, amountValue);
        runVO.setValues(originalValues);
        runVO.setInputText("原始需求");
        Integer agentTriggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        ResultData<WfInstance> result = service.runWorkflow(runVO, agentTriggerType);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        int questionCount = 0;
        for (String code : receivedCodes) {
            if ("question".equals(code)) {
                questionCount++;
            }
        }
        assertEquals(1, questionCount);
    }

    /**
     * 验证第一个文本字段编码恰为input时仍灌入该字段，运行链不因字段名冲突跳过落库
     */
    @Test
    void shouldInjectFirstTextWhenCodeIsInput() {
        WfTemplateResult template = this.buildTemplate();
        template.setFormId(77L);
        this.stubTemplate(template);
        this.stubFormDetail(88L);
        this.stubAgentSchema(INPUT_CODE_FORM_JSON);
        List<String> receivedCodes = new ArrayList<>();
        this.stubSaveRecordsReceived(receivedCodes);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        runVO.setInputText("原始需求");
        Integer agentTriggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        ResultData<WfInstance> result = service.runWorkflow(runVO, agentTriggerType);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        boolean receivedInput = receivedCodes.contains("input");
        assertTrue(receivedInput);
    }

    /**
     * 验证一参入口即使VO携带AGENT触发类型也按表单触发，不查询Schema、保存时不豁免必填
     */
    @Test
    void shouldTreatRestTriggerTypeAsForm() {
        WfTemplateResult template = this.buildTemplate();
        template.setFormId(77L);
        this.stubTemplate(template);
        this.stubFormDetail(88L);
        List<String> receivedCodes = new ArrayList<>();
        this.stubSaveRecordsReceived(receivedCodes);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        runVO.setInputText("表单触发文本");
        Integer forgedTriggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        runVO.setTriggerType(forgedTriggerType);
        ResultData<WfInstance> result = service.runWorkflow(runVO);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        ArgumentCaptor<FormObjValueVO> valueCaptor = ArgumentCaptor.forClass(FormObjValueVO.class);
        ArgumentCaptor<Boolean> skipCaptor = ArgumentCaptor.forClass(Boolean.class);
        IFormObjValueService verifiedValueService = verify(formObjValueService);
        FormObjValueVO capturedVO = valueCaptor.capture();
        Boolean capturedSkip = skipCaptor.capture();
        verifiedValueService.saveFormObjValues(capturedVO, capturedSkip);
        boolean skipValue = skipCaptor.getValue();
        assertFalse(skipValue);
        IFormService verifiedFormService = verify(formService, never());
        FormQuery anyFormQuery = any(FormQuery.class);
        verifiedFormService.queryFormJson(anyFormQuery);
    }

    /**
     * 验证智能体触发无表单模板时不查询Schema不保存表单值，仅注入全局input键
     */
    @Test
    void shouldSkipInjectionWhenFormIdNullForAgent() {
        WfTemplateResult template = this.buildTemplate();
        this.stubTemplate(template);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        runVO.setInputText("无表单需求");
        Integer agentTriggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        ResultData<WfInstance> result = service.runWorkflow(runVO, agentTriggerType);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        verifyNoInteractions(formObjValueService);
        ArgumentCaptor<BaseContext> contextCaptor = ArgumentCaptor.forClass(BaseContext.class);
        DagExecutor verifiedDagExecutor = verify(dagExecutor);
        BaseContext contextArg = contextCaptor.capture();
        String dagJson = anyString();
        verifiedDagExecutor.executeAsync(contextArg, dagJson);
        BaseContext context = contextCaptor.getValue();
        Map<?, ?> valueMap = (Map<?, ?>) context.get("valueMap");
        Object input = valueMap.get("input");
        assertEquals("无表单需求", input);
    }

    /**
     * 验证相同模板和幂等请求键直接复用原实例，不重复查询模板、保存表单或提交DAG
     */
    @Test
    void shouldReuseInstanceByRequestKey() {
        WfInstanceResult existing = new WfInstanceResult();
        existing.setId(100L);
        existing.setTemplateId(9L);
        Integer successStatus = WorkflowInstanceStatusEnum.SUCCESS.getValue();
        existing.setStatus(successStatus);
        WfInstanceDao stubbedInstanceDao = doReturn(existing).when(instanceDao);
        WfInstanceQuery instanceQuery = any(WfInstanceQuery.class);
        stubbedInstanceDao.queryInstance(instanceQuery);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        runVO.setInputText("重复请求");
        runVO.setRequestKey("request-1");
        ResultData<WfInstance> result = service.runWorkflow(runVO);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        WfInstance reusedInstance = result.getData();
        Long instanceId = reusedInstance.getId();
        assertEquals(100L, instanceId);
        verifyNoInteractions(templateDao);
        verifyNoInteractions(dagExecutor);
        VerificationMode neverMode = never();
        WfInstanceDao neverInstanceDao = verify(instanceDao, neverMode);
        WfInstance newInstance = any(WfInstance.class);
        neverInstanceDao.insertDB(newInstance);
    }

    /**
     * 验证调用链已经包含目标模板时按循环调用拒绝，不创建实例也不触达表单服务
     */
    @Test
    void shouldRejectRecursiveRun() {
        WfTemplateResult template = this.buildTemplate();
        this.stubTemplate(template);
        WfRunVO runVO = new WfRunVO();
        runVO.setTemplateId(9L);
        runVO.setInputText("循环调用");
        List<Long> callChain = List.of(1L, 9L);
        runVO.setCallChain(callChain);
        ResultData<WfInstance> result = service.runWorkflow(runVO);
        Integer invalidParamCode = ErrorCodeEnum.INVALID_PARAM.getValue();
        int expectedCode = invalidParamCode.intValue();
        int actualCode = result.getCode();
        assertEquals(expectedCode, actualCode);
        String message = result.getMessage();
        assertEquals("检测到工作流循环调用", message);
        VerificationMode neverMode = never();
        WfInstanceDao neverInstanceDao = verify(instanceDao, neverMode);
        WfInstance newInstance = any(WfInstance.class);
        neverInstanceDao.insertDB(newInstance);
        verifyNoInteractions(formObjValueService);
    }

    /**
     * 验证无表单工作流审核恢复时从实例快照还原input和调用链，不查询不存在的表单对象值
     */
    @Test
    void shouldResumeTextOnlyWorkflow() {
        WfTemplateResult template = this.buildTemplate();
        WfTemplateDao stubbedTemplateDao = doReturn(template).when(templateDao);
        WfTemplateQuery templateQuery = any(WfTemplateQuery.class);
        stubbedTemplateDao.queryTemplate(templateQuery);
        WfTemplateVersionResult version = new WfTemplateVersionResult();
        version.setDagJson("{\"nodes\":[]}");
        WfTemplateVersionDao stubbedVersionDao = doReturn(version).when(templateVersionDao);
        WfTemplateVersionQuery versionQuery = any(WfTemplateVersionQuery.class);
        stubbedVersionDao.queryVersion(versionQuery);
        WfInstanceResult instance = new WfInstanceResult();
        instance.setId(100L);
        instance.setTemplateId(9L);
        instance.setRevId(55L);
        instance.setInputText("待审核输入");
        instance.setCallChain("[1,9]");
        ResultData<BaseContext> result = ReflectionTestUtils.invokeMethod(service, "prepareResumeDag", instance);
        assertNotNull(result);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        BaseContext context = result.getData();
        Map<?, ?> valueMap = (Map<?, ?>) context.get("valueMap");
        Object input = valueMap.get("input");
        assertEquals("待审核输入", input);
        Object callChain = context.get("callChain");
        List<Long> expectedCallChain = List.of(1L, 9L);
        assertEquals(expectedCallChain, callChain);
        verifyNoInteractions(formObjValueService);
    }

    /**
     * 打桩表单详情返回固定表单版本
     * @param formRevId 表单版本id
     */
    private void stubFormDetail(Long formRevId) {
        FormResult formResult = new FormResult();
        formResult.setRevId(formRevId);
        ResultData<FormResult> formDetail = new ResultData<>();
        formDetail.setData(formResult);
        formDetail.setCode(ResultData.OK);
        IFormService stubbedFormService = doReturn(formDetail).when(formService);
        FormQuery formQuery = any(FormQuery.class);
        stubbedFormService.queryFormDetail(formQuery);
    }

    /**
     * 打桩智能体灌入解析的表单Schema
     * @param formJson 表单Schema
     */
    private void stubAgentSchema(String formJson) {
        ResultData<String> schemaResult = new ResultData<>();
        schemaResult.setData(formJson);
        schemaResult.setCode(ResultData.OK);
        IFormService stubbedFormService = doReturn(schemaResult).when(formService);
        FormQuery schemaQuery = any(FormQuery.class);
        stubbedFormService.queryFormJson(schemaQuery);
    }

    /**
     * 打桩表单值保存，记录送存字段编码后回写规范化结果
     * @param receivedCodes 送存字段编码收集容器
     */
    private void stubSaveRecordsReceived(List<String> receivedCodes) {
        doAnswer(invocation -> {
            FormObjValueVO valueVO = invocation.getArgument(0);
            List<FormObjValue> received = valueVO.getValues();
            if (received != null) {
                for (FormObjValue value : received) {
                    receivedCodes.add(value.getCode());
                }
            }
            FormObjValue normalized = new FormObjValue();
            normalized.setCode("amount");
            normalized.setValue("5");
            normalized.setShowValue("5");
            normalized.setType("number");
            List<FormObjValue> normalizedValues = List.of(normalized);
            valueVO.setValues(normalizedValues);
            ResultData<Void> saveResult = new ResultData<>();
            saveResult.setCode(ResultData.OK);
            return saveResult;
        }).when(formObjValueService).saveFormObjValues(any(FormObjValueVO.class), anyBoolean());
    }

    /**
     * 构造已发布启用模板
     * @return 模板结果
     */
    private WfTemplateResult buildTemplate() {
        WfTemplateResult template = new WfTemplateResult();
        template.setId(9L);
        template.setName("测试工作流");
        Integer normalStatus = StatusEnum.NORMAL.getValue();
        template.setStatus(normalStatus);
        template.setRevId(55L);
        template.setRevNum("v1");
        return template;
    }

    /**
     * 打桩模板与已发布版本
     * @param template 模板结果
     */
    private void stubTemplate(WfTemplateResult template) {
        WfTemplateDao stubbedTemplateDao = doReturn(template).when(templateDao);
        WfTemplateQuery templateQuery = any(WfTemplateQuery.class);
        stubbedTemplateDao.queryTemplate(templateQuery);
        WfTemplateVersionResult version = new WfTemplateVersionResult();
        version.setDagJson("{\"nodes\":[]}");
        WfTemplateVersionDao stubbedVersionDao = doReturn(version).when(templateVersionDao);
        WfTemplateVersionQuery versionQuery = any(WfTemplateVersionQuery.class);
        stubbedVersionDao.queryVersion(versionQuery);
    }
}
