package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.BaseContext;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.form.query.FormFieldQuery;
import com.lumkon.common.bean.form.result.FormFieldResult;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.query.WfInstanceNodeQuery;
import com.lumkon.common.bean.workflow.query.WfInstanceQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateVersionQuery;
import com.lumkon.common.bean.workflow.result.WfInstanceNodeResult;
import com.lumkon.common.bean.workflow.result.WfInstanceResult;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.result.WfTemplateVersionResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.FormFieldTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowNodeStatusEnum;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.common.bean.workflow.holder.WorkflowCallStackHolder;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.workflow.WfInstanceNodeDao;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.dao.workflow.WfTemplateVersionDao;
import com.lumkon.form.service.IFormFieldService;
import com.lumkon.workflow.engine.DagExecutor;
import com.lumkon.workflow.engine.WfSyncRunner;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 18:00:00
 * 工作流同步执行器的输出收集守护校验与链路恢复测试
 */
public class WfSyncRunnerTest {
    private static final String DAG_JSON = "{\"nodes\":[{\"id\":\"end1\",\"type\":\"endEvent\"}],\"edges\":[]}";
    private WfSyncRunner runner;
    private WfTemplateDao templateDao;
    private WfTemplateVersionDao templateVersionDao;
    private WfInstanceDao instanceDao;
    private WfInstanceNodeDao instanceNodeDao;
    private DagExecutor dagExecutor;
    private IFormFieldService formFieldService;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        runner = new WfSyncRunner();
        templateDao = mock(WfTemplateDao.class);
        templateVersionDao = mock(WfTemplateVersionDao.class);
        instanceDao = mock(WfInstanceDao.class);
        instanceNodeDao = mock(WfInstanceNodeDao.class);
        dagExecutor = mock(DagExecutor.class);
        formFieldService = mock(IFormFieldService.class);
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(runner, "templateDao", templateDao);
        ReflectionTestUtils.setField(runner, "templateVersionDao", templateVersionDao);
        ReflectionTestUtils.setField(runner, "instanceDao", instanceDao);
        ReflectionTestUtils.setField(runner, "instanceNodeDao", instanceNodeDao);
        ReflectionTestUtils.setField(runner, "dagExecutor", dagExecutor);
        ReflectionTestUtils.setField(runner, "formFieldService", formFieldService);
        ReflectionTestUtils.setField(runner, "redisService", redisService);
        when(redisService.getValue(anyString())).thenReturn("100");
        when(redisService.incr(anyString(), eq(100L))).thenReturn(200L);
        when(instanceDao.insertDB(any(WfInstance.class))).thenReturn(1);
        SessionHolder.setCurrentUserId(20L);
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.setCurrentTenantId(103L);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
        TraceLogUtil.removeTrackId();
        WorkflowCallStackHolder.clear();
    }

    /**
     * 验证成功执行后收集结束节点声明输出并剥掉节点id前缀，多键无文本类键时按键值行拼接，模板查询按本租户收口
     */
    @Test
    void shouldCollectDeclaredOutputsAndStripPrefix() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.SUCCESS.getValue(), null);
        WfInstanceNodeResult endNode = this.buildEndNode("end1", "{\"end1answer\":\"你好\",\"end1score\":\"5\"}");
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(List.of(endNode));
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ResultData.OK, result.getCode());
        WfSyncResult syncResult = result.getData();
        Map<String, String> outputs = syncResult.getOutputs();
        assertEquals(2, outputs.size());
        assertEquals("你好", outputs.get("answer"));
        assertEquals("5", outputs.get("score"));
        assertEquals("answer: 你好\nscore: 5", syncResult.getText());
        ArgumentCaptor<WfTemplateQuery> queryCaptor = ArgumentCaptor.forClass(WfTemplateQuery.class);
        verify(templateDao).queryTemplate(queryCaptor.capture());
        assertEquals(103L, queryCaptor.getValue().getTenantId());
    }

    /**
     * 验证透传回退场景提取text/result/content结尾键值按键名排序拼接为输出文本
     */
    @Test
    void shouldExtractTextKeysOnPassThrough() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.SUCCESS.getValue(), null);
        WfInstanceNodeResult endNode = this.buildEndNode("n1", "{\"n1text\":\"甲\",\"n1result\":\"乙\",\"n1other\":\"丙\"}");
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(List.of(endNode));
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ResultData.OK, result.getCode());
        WfSyncResult syncResult = result.getData();
        assertEquals("乙\n\n甲", syncResult.getText());
        assertEquals("丙", syncResult.getOutputs().get("other"));
    }

    /**
     * 验证单输出时直接取键值作为输出文本
     */
    @Test
    void shouldReturnSingleOutputValue() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.SUCCESS.getValue(), null);
        WfInstanceNodeResult endNode = this.buildEndNode("end1", "{\"end1text\":\"唯一输出\"}");
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(List.of(endNode));
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("唯一输出", result.getData().getText());
    }

    /**
     * 验证DAG含人工审核节点时拒绝同步调用且不建实例
     */
    @Test
    void shouldRejectHumanReviewWorkflow() {
        String humanReviewDag = "{\"nodes\":[{\"id\":\"hr1\",\"type\":\"humanReview\"}],\"edges\":[]}";
        this.stubTemplate(this.buildTemplate(), humanReviewDag);
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED.getValue().intValue(), result.getCode());
        assertTrue(result.getMessage().contains("人工审核"));
        verify(instanceDao, never()).insertDB(any(WfInstance.class));
    }

    /**
     * 验证迭代调用链已经包含目标模板时拒绝递归执行且不创建子实例
     */
    @Test
    void shouldRejectRecursiveSyncRun() {
        WfTemplateResult template = this.buildTemplate();
        this.stubTemplate(template, DAG_JSON);
        List<Long> callChain = List.of(1L, 9L);
        WorkflowCallStackHolder.setCallChain(callChain);
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        Integer nodeExecFailedCode = ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED.getValue();
        int expectedCode = nodeExecFailedCode.intValue();
        int actualCode = result.getCode();
        assertEquals(expectedCode, actualCode);
        String message = result.getMessage();
        assertEquals("检测到工作流循环调用", message);
        VerificationMode neverMode = never();
        WfInstanceDao neverInstanceDao = verify(instanceDao, neverMode);
        WfInstance newInstance = any(WfInstance.class);
        neverInstanceDao.insertDB(newInstance);
    }

    /**
     * 验证未发布模板拒绝执行且不查版本
     */
    @Test
    void shouldRejectUnpublishedTemplate() {
        WfTemplateResult template = this.buildTemplate();
        template.setRevId(null);
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(template);
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ErrorCodeEnum.WORKFLOW_NO_PUBLISHED_VERSION.getValue().intValue(), result.getCode());
        verifyNoInteractions(templateVersionDao);
    }

    /**
     * 验证停用模板拒绝执行
     */
    @Test
    void shouldRejectDisabledTemplate() {
        WfTemplateResult template = this.buildTemplate();
        template.setStatus(StatusEnum.ABNORMAL.getValue());
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(template);
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ErrorCodeEnum.WORKFLOW_NOT_FOUND.getValue().intValue(), result.getCode());
        assertEquals("工作流已停用", result.getMessage());
    }

    /**
     * 验证实例终态失败时携带实例错误信息返回且不收集输出
     */
    @Test
    void shouldFailWhenInstanceNotSuccess() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.FAILED.getValue(), "节点出错");
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED.getValue().intValue(), result.getCode());
        assertEquals("节点出错", result.getMessage());
        assertEquals(WorkflowInstanceStatusEnum.FAILED.getValue(), result.getData().getStatus());
        verifyNoInteractions(instanceNodeDao);
    }

    /**
     * 验证DAG执行抛异常时实例标记失败并返回执行失败错误
     */
    @Test
    void shouldMarkFailedOnExecuteException() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        RuntimeException executeError = new RuntimeException("boom");
        doThrow(executeError).when(dagExecutor).execute(any(BaseContext.class), anyString());
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED.getValue().intValue(), result.getCode());
        ArgumentCaptor<WfInstance> instanceCaptor = ArgumentCaptor.forClass(WfInstance.class);
        verify(instanceDao).updateDBById(instanceCaptor.capture());
        WfInstance failedInstance = instanceCaptor.getValue();
        assertEquals(WorkflowInstanceStatusEnum.FAILED.getValue(), failedInstance.getStatus());
        assertEquals("工作流同步执行失败", failedInstance.getErrorMsg());
    }

    /**
     * 验证子执行重置链路id后恢复父链路，避免工具与迭代调用断链
     */
    @Test
    void shouldRestoreParentTrackId() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.SUCCESS.getValue(), null);
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(new ArrayList<>());
        TraceLogUtil.generateTrackId("parentTrace");
        doAnswer(invocation -> {
            TraceLogUtil.generateTrackId("childTrace");
            return null;
        }).when(dagExecutor).execute(any(BaseContext.class), anyString());
        ResultData<WfSyncResult> result = runner.runSync(9L, "任务文本");
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("parentTrace", TraceLogUtil.getTrackId());
    }

    /**
     * 验证无父链路时子执行结束后清空链路id不残留
     */
    @Test
    void shouldClearTrackIdWhenNoParent() {
        this.stubTemplate(this.buildTemplate(), DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.SUCCESS.getValue(), null);
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(new ArrayList<>());
        TraceLogUtil.removeTrackId();
        doAnswer(invocation -> {
            TraceLogUtil.generateTrackId("childTrace");
            return null;
        }).when(dagExecutor).execute(any(BaseContext.class), anyString());
        runner.runSync(9L, "任务文本");
        assertNull(TraceLogUtil.getTrackId());
    }

    /**
     * 验证绑定表单时输入文本同时映射全局input键与第一个文本类字段code，非文本字段不映射
     */
    @Test
    void shouldMapFirstTextFieldOfBoundForm() {
        WfTemplateResult template = this.buildTemplate();
        template.setFormId(77L);
        this.stubTemplate(template, DAG_JSON);
        this.stubInstanceStatus(WorkflowInstanceStatusEnum.SUCCESS.getValue(), null);
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(new ArrayList<>());
        FormFieldResult selectField = new FormFieldResult();
        selectField.setCode("category");
        selectField.setType("select");
        FormFieldResult inputField = new FormFieldResult();
        inputField.setCode("question");
        inputField.setType(FormFieldTypeEnum.INPUT.getValue());
        ResultData<List<FormFieldResult>> fieldResult = new ResultData<>();
        fieldResult.setData(List.of(selectField, inputField));
        fieldResult.setCode(ResultData.OK);
        when(formFieldService.queryFormFieldList(any(FormFieldQuery.class))).thenReturn(fieldResult);
        runner.runSync(9L, "任务文本");
        ArgumentCaptor<BaseContext> contextCaptor = ArgumentCaptor.forClass(BaseContext.class);
        verify(dagExecutor).execute(contextCaptor.capture(), anyString());
        BaseContext context = contextCaptor.getValue();
        Object rawValueMap = context.get("valueMap");
        Map<?, ?> valueMap = (Map<?, ?>) rawValueMap;
        assertEquals("任务文本", valueMap.get("input"));
        assertEquals("任务文本", valueMap.get("question"));
        assertFalse(valueMap.containsKey("category"));
    }

    /**
     * 验证templateId为空或输入文本为空时快速失败且不触达模板查询
     */
    @Test
    void shouldRejectInvalidParams() {
        ResultData<WfSyncResult> nullIdResult = runner.runSync(null, "任务文本");
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), nullIdResult.getCode());
        ResultData<WfSyncResult> blankInputResult = runner.runSync(9L, " ");
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), blankInputResult.getCode());
        verifyNoInteractions(templateDao);
    }

    /**
     * 构造已发布开启状态的工作流模板
     * @return 模板结果
     */
    private WfTemplateResult buildTemplate() {
        WfTemplateResult template = new WfTemplateResult();
        template.setId(9L);
        template.setName("子工作流");
        template.setStatus(StatusEnum.NORMAL.getValue());
        template.setRevId(55L);
        template.setRevNum("v1");
        return template;
    }

    /**
     * 打桩模板与版本查询
     * @param template 模板结果
     * @param dagJson DAG定义
     */
    private void stubTemplate(WfTemplateResult template, String dagJson) {
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(template);
        WfTemplateVersionResult versionResult = new WfTemplateVersionResult();
        versionResult.setId(55L);
        versionResult.setDagJson(dagJson);
        when(templateVersionDao.queryVersion(any(WfTemplateVersionQuery.class))).thenReturn(versionResult);
    }

    /**
     * 打桩实例终态查询
     * @param status 实例状态
     * @param errorMsg 错误信息
     */
    private void stubInstanceStatus(Integer status, String errorMsg) {
        WfInstanceResult instanceResult = new WfInstanceResult();
        instanceResult.setStatus(status);
        instanceResult.setErrorMsg(errorMsg);
        when(instanceDao.queryInstance(any(WfInstanceQuery.class))).thenReturn(instanceResult);
    }

    /**
     * 构造成功的结束节点行
     * @param nodeId 节点id
     * @param outputJson 输出JSON
     * @return 节点行
     */
    private WfInstanceNodeResult buildEndNode(String nodeId, String outputJson) {
        WfInstanceNodeResult row = new WfInstanceNodeResult();
        row.setNodeId(nodeId);
        row.setStatus(WorkflowNodeStatusEnum.SUCCESS.getValue());
        row.setOutputJson(outputJson);
        return row;
    }
}
