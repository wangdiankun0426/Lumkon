package com.lumkon.test.workflow;

import com.lumkon.common.enums.WorkflowTemplateTypeEnum;
import com.lumkon.workflow.engine.executor.EndEventExecutor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 18:00:00
 * 结束节点输出声明解析与未声明透传测试
 */
public class EndEventExecutorTest {

    /**
     * 验证声明输出按变量规则解析并以节点id加键名输出，字面值原样保留
     */
    @Test
    void shouldResolveDeclaredOutputs() {
        EndEventExecutor executor = new EndEventExecutor();
        Map<String, Object> answerDecl = new HashMap<>();
        answerDecl.put("key", "answer");
        answerDecl.put("value", "#{node:n1text}#");
        Map<String, Object> labelDecl = new HashMap<>();
        labelDecl.put("key", "label");
        labelDecl.put("value", "固定文案");
        List<Map<String, Object>> outputs = new ArrayList<>();
        outputs.add(answerDecl);
        outputs.add(labelDecl);
        Map<String, Object> config = new HashMap<>();
        config.put("outputs", outputs);
        Map<String, String> input = new HashMap<>();
        input.put("n1text", "你好");
        Map<String, String> output = executor.execute("end1", config, input, Map.of(), Map.of());
        assertEquals(2, output.size());
        assertEquals("你好", output.get("end1answer"));
        assertEquals("固定文案", output.get("end1label"));
    }

    /**
     * 验证config为null、无outputs键、outputs为空列表三种情况均透传输入副本且不改动原输入
     */
    @Test
    void shouldPassThroughWhenNoDeclaration() {
        EndEventExecutor executor = new EndEventExecutor();
        Map<String, String> input = new HashMap<>();
        input.put("n1text", "透传内容");
        Map<String, String> nullConfigOutput = executor.execute("end1", null, input, Map.of(), Map.of());
        assertEquals(input, nullConfigOutput);
        assertNotSame(input, nullConfigOutput);
        Map<String, Object> emptyConfig = new HashMap<>();
        Map<String, String> emptyConfigOutput = executor.execute("end1", emptyConfig, input, Map.of(), Map.of());
        assertEquals(input, emptyConfigOutput);
        Map<String, Object> emptyOutputsConfig = new HashMap<>();
        emptyOutputsConfig.put("outputs", new ArrayList<>());
        Map<String, String> emptyOutputsOutput = executor.execute("end1", emptyOutputsConfig, input, Map.of(), Map.of());
        assertEquals(input, emptyOutputsOutput);
    }

    /**
     * 验证输入为null且未声明输出时返回空map不抛空指针
     */
    @Test
    void shouldReturnEmptyMapWhenInputNull() {
        EndEventExecutor executor = new EndEventExecutor();
        Map<String, String> output = executor.execute("end1", null, null, Map.of(), Map.of());
        assertTrue(output.isEmpty());
    }

    /**
     * 验证键名为空的声明跳过，变量规则为空的声明解析为null同样跳过不阻断
     */
    @Test
    void shouldSkipBlankKeyAndUnresolvedValue() {
        EndEventExecutor executor = new EndEventExecutor();
        Map<String, Object> blankKeyDecl = new HashMap<>();
        blankKeyDecl.put("key", "");
        blankKeyDecl.put("value", "内容");
        Map<String, Object> nullValueDecl = new HashMap<>();
        nullValueDecl.put("key", "bad");
        List<Map<String, Object>> outputs = new ArrayList<>();
        outputs.add(blankKeyDecl);
        outputs.add(nullValueDecl);
        Map<String, Object> config = new HashMap<>();
        config.put("outputs", outputs);
        Map<String, String> output = executor.execute("end1", config, Map.of(), Map.of(), Map.of());
        assertTrue(output.isEmpty());
    }

    /**
     * 验证节点id为空时快速失败抛出参数异常
     */
    @Test
    void shouldThrowWhenNodeIdBlank() {
        EndEventExecutor executor = new EndEventExecutor();
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> executor.execute("", null, Map.of(), Map.of(), Map.of()));
        assertEquals("结束节点id为空", exception.getMessage());
    }

    /**
     * 验证节点类型注册为结束事件
     */
    @Test
    void shouldRegisterEndEventType() {
        EndEventExecutor executor = new EndEventExecutor();
        String nodeType = executor.getNodeType();
        assertEquals(WorkflowTemplateTypeEnum.END_EVENT.getValue(), nodeType);
    }
}
