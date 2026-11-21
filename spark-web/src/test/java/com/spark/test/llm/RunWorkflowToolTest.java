package com.spark.test.llm;

import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.workflow.dto.WfSyncResult;
import com.spark.common.bean.workflow.query.WfTemplateQuery;
import com.spark.common.bean.workflow.result.WfTemplateResult;
import com.spark.common.enums.ModelUsageSceneEnum;
import com.spark.common.enums.StatusEnum;
import com.spark.common.llm.ModelUsageSceneHolder;
import com.spark.common.workflow.IWfSyncRunner;
import com.spark.dao.workflow.WfTemplateDao;
import com.spark.llm.tools.WorkflowTool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.service.tool.ToolExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
 * 工作流工具装配规格与同步执行文案测试
 */
public class RunWorkflowToolTest {
    private WorkflowTool workflowTool;
    private WfTemplateDao wfTemplateDao;
    private IWfSyncRunner wfSyncRunner;

    @BeforeEach
    void setUp() {
        workflowTool = new WorkflowTool();
        wfTemplateDao = mock(WfTemplateDao.class);
        wfSyncRunner = mock(IWfSyncRunner.class);
        ReflectionTestUtils.setField(workflowTool, "wfTemplateDao", wfTemplateDao);
        ReflectionTestUtils.setField(workflowTool, "wfSyncRunner", wfSyncRunner);
    }

    /**
     * 验证已发布开启模板装配为wf_前缀工具，描述拼接模板说明，参数为单必填input，查询限定开启状态不分页
     */
    @Test
    void shouldAssembleSpecForPublishedTemplate() {
        WfTemplateResult template = this.buildTemplate();
        when(wfTemplateDao.queryTemplateList(any(WfTemplateQuery.class))).thenReturn(List.of(template));
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        assertEquals(1, toolMap.size());
        ToolSpecification specification = toolMap.keySet().iterator().next();
        assertEquals("wf_9", specification.name());
        assertEquals("翻译流：把文本翻译成英文。传入input参数作为任务文本，返回工作流执行结果。", specification.description());
        JsonObjectSchema parameters = specification.parameters();
        assertTrue(parameters.properties().containsKey("input"));
        assertEquals(List.of("input"), parameters.required());
        ArgumentCaptor<WfTemplateQuery> queryCaptor = ArgumentCaptor.forClass(WfTemplateQuery.class);
        verify(wfTemplateDao).queryTemplateList(queryCaptor.capture());
        WfTemplateQuery actualQuery = queryCaptor.getValue();
        assertEquals(List.of(9L), actualQuery.getIds());
        assertEquals(StatusEnum.NORMAL.getValue(), actualQuery.getStatus());
        assertEquals(false, actualQuery.isPage());
    }

    /**
     * 验证未发布模板不装配工具
     */
    @Test
    void shouldSkipUnpublishedTemplate() {
        WfTemplateResult template = this.buildTemplate();
        template.setRevId(null);
        when(wfTemplateDao.queryTemplateList(any(WfTemplateQuery.class))).thenReturn(List.of(template));
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        assertTrue(toolMap.isEmpty());
    }

    /**
     * 验证id列表为空时直接返回空映射不查库
     */
    @Test
    void shouldReturnEmptyForNoIds() {
        Map<ToolSpecification, ToolExecutor> nullIdsMap = workflowTool.forAgent(null);
        assertTrue(nullIdsMap.isEmpty());
        Map<ToolSpecification, ToolExecutor> emptyIdsMap = workflowTool.forAgent(new ArrayList<>());
        assertTrue(emptyIdsMap.isEmpty());
        verifyNoInteractions(wfTemplateDao);
    }

    /**
     * 验证工具执行成功返回子工作流输出文本且场景栈恢复
     */
    @Test
    void shouldExecuteAndReturnText() {
        WfTemplateResult template = this.buildTemplate();
        when(wfTemplateDao.queryTemplateList(any(WfTemplateQuery.class))).thenReturn(List.of(template));
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        WfSyncResult syncResult = new WfSyncResult();
        syncResult.setText("翻译完成");
        ResultData<WfSyncResult> runResult = new ResultData<>();
        runResult.setData(syncResult);
        runResult.setCode(ResultData.OK);
        when(wfSyncRunner.runSync(9L, "任务文本")).thenReturn(runResult);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"任务文本\"}").build();
        ModelUsageSceneEnum originalScene = ModelUsageSceneHolder.current();
        String text = executor.execute(request, 1L);
        assertEquals("翻译完成", text);
        verify(wfSyncRunner).runSync(9L, "任务文本");
        assertEquals(originalScene, ModelUsageSceneHolder.current());
    }

    /**
     * 验证子工作流执行失败时返回中文错误文案交由模型决策
     */
    @Test
    void shouldReturnErrorTextOnFailure() {
        WfTemplateResult template = this.buildTemplate();
        when(wfTemplateDao.queryTemplateList(any(WfTemplateQuery.class))).thenReturn(List.of(template));
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        ResultData<WfSyncResult> failResult = new ResultData<>();
        failResult.setMessage("子流程失败");
        when(wfSyncRunner.runSync(9L, "任务文本")).thenReturn(failResult);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"任务文本\"}").build();
        String text = executor.execute(request, 1L);
        assertEquals("工作流执行失败: 子流程失败", text);
    }

    /**
     * 验证input参数为空时直接返回提示文案不调用子工作流
     */
    @Test
    void shouldRejectBlankInput() {
        WfTemplateResult template = this.buildTemplate();
        when(wfTemplateDao.queryTemplateList(any(WfTemplateQuery.class))).thenReturn(List.of(template));
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{}").build();
        String text = executor.execute(request, 1L);
        assertEquals("输入参数input不能为空", text);
        verifyNoInteractions(wfSyncRunner);
    }

    /**
     * 验证执行成功但无输出内容时返回占位文案
     */
    @Test
    void shouldReturnPlaceholderWhenNoOutput() {
        WfTemplateResult template = this.buildTemplate();
        when(wfTemplateDao.queryTemplateList(any(WfTemplateQuery.class))).thenReturn(List.of(template));
        Map<ToolSpecification, ToolExecutor> toolMap = workflowTool.forAgent(List.of(9L));
        ToolExecutor executor = this.findExecutor(toolMap, "wf_9");
        ResultData<WfSyncResult> runResult = new ResultData<>();
        runResult.setCode(ResultData.OK);
        when(wfSyncRunner.runSync(9L, "任务文本")).thenReturn(runResult);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("wf_9").arguments("{\"input\":\"任务文本\"}").build();
        String text = executor.execute(request, 1L);
        assertEquals("工作流执行成功，无输出内容", text);
    }

    /**
     * 构造已发布开启状态的工作流模板
     * @return 模板结果
     */
    private WfTemplateResult buildTemplate() {
        WfTemplateResult template = new WfTemplateResult();
        template.setId(9L);
        template.setName("翻译流");
        template.setDescription("把文本翻译成英文");
        template.setStatus(StatusEnum.NORMAL.getValue());
        template.setRevId(55L);
        return template;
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
            if (toolName.equals(specification.name())) {
                return entry.getValue();
            }
        }
        throw new IllegalStateException("工具未装配: " + toolName);
    }
}
