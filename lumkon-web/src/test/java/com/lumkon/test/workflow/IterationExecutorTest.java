package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.llm.runner.IWfSyncRunner;
import com.lumkon.workflow.engine.executor.IterationExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 18:00:00
 * 迭代节点数组解析逐项执行与聚合输出测试
 */
public class IterationExecutorTest {
    private IterationExecutor executor;
    private IWfSyncRunner wfSyncRunner;

    @BeforeEach
    void setUp() {
        executor = new IterationExecutor();
        wfSyncRunner = mock(IWfSyncRunner.class);
        ReflectionTestUtils.setField(executor, "wfSyncRunner", wfSyncRunner);
    }

    /**
     * 验证JSON数组变量逐项同步执行子工作流，聚合results/count/text/failedCount四键且场景栈恢复
     */
    @Test
    void shouldIterateJsonArrayAndAggregate() {
        Map<String, Object> config = this.buildConfig("#{node:items}#");
        Map<String, String> input = new HashMap<>();
        input.put("items", "[\"甲\",\"乙\"]");
        ResultData<WfSyncResult> firstResult = this.buildSuccessResult("结果甲", null);
        ResultData<WfSyncResult> secondResult = this.buildSuccessResult("结果乙", null);
        when(wfSyncRunner.runSync(9L, "甲")).thenReturn(firstResult);
        when(wfSyncRunner.runSync(9L, "乙")).thenReturn(secondResult);
        ModelUsageSceneEnum originalScene = ModelUsageSceneHolder.current();
        Map<String, String> output = executor.execute("n1", config, input, Map.of(), Map.of());
        List<String> results = JsonUtil.parseList(output.get("n1results"));
        assertEquals(List.of("结果甲", "结果乙"), results);
        assertEquals("2", output.get("n1count"));
        assertEquals("结果甲\n\n结果乙", output.get("n1text"));
        assertEquals("0", output.get("n1failedCount"));
        assertEquals(originalScene, ModelUsageSceneHolder.current());
    }

    /**
     * 验证非JSON数组文本按换行切分并过滤空白行
     */
    @Test
    void shouldSplitItemsByLines() {
        Map<String, Object> config = this.buildConfig("甲\n乙\n\n 丙 ");
        ResultData<WfSyncResult> okResult = this.buildSuccessResult("ok", null);
        when(wfSyncRunner.runSync(eq(9L), anyString())).thenReturn(okResult);
        Map<String, String> output = executor.execute("n1", config, Map.of(), Map.of(), Map.of());
        assertEquals("3", output.get("n1count"));
        verify(wfSyncRunner).runSync(9L, "甲");
        verify(wfSyncRunner).runSync(9L, "乙");
        verify(wfSyncRunner).runSync(9L, "丙");
    }

    /**
     * 验证配置outputKey时优先取子工作流声明输出键值而非汇总文本
     */
    @Test
    void shouldPickConfiguredOutputKey() {
        Map<String, Object> config = this.buildConfig("[\"甲\"]");
        config.put("outputKey", "answer");
        Map<String, String> outputs = new HashMap<>();
        outputs.put("answer", "定制输出");
        ResultData<WfSyncResult> okResult = this.buildSuccessResult("汇总文本", outputs);
        when(wfSyncRunner.runSync(9L, "甲")).thenReturn(okResult);
        Map<String, String> output = executor.execute("n1", config, Map.of(), Map.of(), Map.of());
        assertEquals("定制输出", output.get("n1text"));
    }

    /**
     * 验证默认abort策略下第二项失败抛出带序号的异常且场景栈仍恢复
     */
    @Test
    void shouldAbortOnItemFailure() {
        Map<String, Object> config = this.buildConfig("[\"甲\",\"乙\"]");
        ResultData<WfSyncResult> okResult = this.buildSuccessResult("结果甲", null);
        ResultData<WfSyncResult> failResult = this.buildFailResult("子流程失败");
        when(wfSyncRunner.runSync(9L, "甲")).thenReturn(okResult);
        when(wfSyncRunner.runSync(9L, "乙")).thenReturn(failResult);
        ModelUsageSceneEnum originalScene = ModelUsageSceneHolder.current();
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> executor.execute("n1", config, Map.of(), Map.of(), Map.of()));
        assertEquals("迭代第2项执行失败: 子流程失败", exception.getMessage());
        assertEquals(originalScene, ModelUsageSceneHolder.current());
    }

    /**
     * 验证skip策略下失败项记空串并累计failedCount不中断后续项
     */
    @Test
    void shouldSkipFailedItemAndContinue() {
        Map<String, Object> config = this.buildConfig("[\"甲\",\"乙\",\"丙\"]");
        config.put("failStrategy", "skip");
        ResultData<WfSyncResult> okResult = this.buildSuccessResult("ok", null);
        ResultData<WfSyncResult> failResult = this.buildFailResult("子流程失败");
        when(wfSyncRunner.runSync(9L, "甲")).thenReturn(okResult);
        when(wfSyncRunner.runSync(9L, "乙")).thenReturn(failResult);
        when(wfSyncRunner.runSync(9L, "丙")).thenReturn(okResult);
        Map<String, String> output = executor.execute("n1", config, Map.of(), Map.of(), Map.of());
        List<String> results = JsonUtil.parseList(output.get("n1results"));
        assertEquals(List.of("ok", "", "ok"), results);
        assertEquals("3", output.get("n1count"));
        assertEquals("1", output.get("n1failedCount"));
    }

    /**
     * 验证未配置maxIterations时按默认上限10截断超出条目
     */
    @Test
    void shouldTruncateByDefaultMaxIterations() {
        StringBuilder itemsText = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            itemsText.append("项").append(i).append("\n");
        }
        Map<String, Object> config = this.buildConfig(itemsText.toString());
        ResultData<WfSyncResult> okResult = this.buildSuccessResult("ok", null);
        when(wfSyncRunner.runSync(eq(9L), anyString())).thenReturn(okResult);
        Map<String, String> output = executor.execute("n1", config, Map.of(), Map.of(), Map.of());
        assertEquals("10", output.get("n1count"));
        verify(wfSyncRunner, times(10)).runSync(eq(9L), anyString());
    }

    /**
     * 验证配置上限超过天花板100时按100封顶截断
     */
    @Test
    void shouldCapMaxIterationsAtHundred() {
        StringBuilder itemsText = new StringBuilder();
        for (int i = 0; i < 101; i++) {
            itemsText.append("项").append(i).append("\n");
        }
        Map<String, Object> config = this.buildConfig(itemsText.toString());
        config.put("maxIterations", 500);
        ResultData<WfSyncResult> okResult = this.buildSuccessResult("ok", null);
        when(wfSyncRunner.runSync(eq(9L), anyString())).thenReturn(okResult);
        Map<String, String> output = executor.execute("n1", config, Map.of(), Map.of(), Map.of());
        assertEquals("100", output.get("n1count"));
        verify(wfSyncRunner, times(100)).runSync(eq(9L), anyString());
    }

    /**
     * 验证数组变量为空时输出空结果且不调用子工作流
     */
    @Test
    void shouldReturnEmptyWhenItemsBlank() {
        Map<String, Object> config = this.buildConfig("");
        Map<String, String> output = executor.execute("n1", config, Map.of(), Map.of(), Map.of());
        assertEquals("0", output.get("n1count"));
        assertEquals("[]", output.get("n1results"));
        assertEquals("", output.get("n1text"));
        verify(wfSyncRunner, never()).runSync(eq(9L), anyString());
    }

    /**
     * 验证config为null或未配置templateId时快速失败抛出参数异常
     */
    @Test
    void shouldThrowWhenConfigInvalid() {
        IllegalArgumentException nullConfigException = assertThrows(IllegalArgumentException.class,
                () -> executor.execute("n1", null, Map.of(), Map.of(), Map.of()));
        assertEquals("迭代节点未配置", nullConfigException.getMessage());
        Map<String, Object> noTemplateConfig = new HashMap<>();
        noTemplateConfig.put("itemsVar", "[\"甲\"]");
        IllegalArgumentException noTemplateException = assertThrows(IllegalArgumentException.class,
                () -> executor.execute("n1", noTemplateConfig, Map.of(), Map.of(), Map.of()));
        assertEquals("迭代节点未配置子工作流", noTemplateException.getMessage());
        assertTrue(noTemplateException.getMessage().contains("子工作流"));
    }

    /**
     * 构造迭代节点基础配置
     * @param itemsVar 数组变量规则
     * @return 节点配置
     */
    private Map<String, Object> buildConfig(String itemsVar) {
        Map<String, Object> config = new HashMap<>();
        config.put("templateId", 9L);
        config.put("itemsVar", itemsVar);
        return config;
    }

    /**
     * 构造成功的子工作流执行结果
     * @param text 输出文本
     * @param outputs 声明输出键值
     * @return 执行结果
     */
    private ResultData<WfSyncResult> buildSuccessResult(String text, Map<String, String> outputs) {
        WfSyncResult syncResult = new WfSyncResult();
        syncResult.setText(text);
        syncResult.setOutputs(outputs);
        ResultData<WfSyncResult> result = new ResultData<>();
        result.setData(syncResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 构造失败的子工作流执行结果
     * @param errorMsg 失败原因
     * @return 执行结果
     */
    private ResultData<WfSyncResult> buildFailResult(String errorMsg) {
        ResultData<WfSyncResult> result = new ResultData<>();
        result.setMessage(errorMsg);
        return result;
    }
}
