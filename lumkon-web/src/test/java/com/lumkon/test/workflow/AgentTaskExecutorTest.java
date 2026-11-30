package com.lumkon.test.workflow;

import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.llm.agent.IAgent;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.agent.guard.AgentToolLimitException;
import com.lumkon.llm.tools.WorkflowExecutionRegistry;
import com.lumkon.workflow.engine.executor.AgentTaskExecutor;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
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
 * @since 2026-11-19 15:30:00
 * Workflow智能体节点的工具计数轮次重置与超限传播测试
 */
public class AgentTaskExecutorTest {

    /**
     * 验证未配置memoryId时以节点id作为会话标识，chat前后各重置一次计数且场景栈正常恢复
     */
    @Test
    void shouldResetGuardAroundChatWithNodeId() {
        AgentTaskExecutor executor = new AgentTaskExecutor();
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentToolGuard agentToolGuard = mock(AgentToolGuard.class);
        IAgent agent = mock(IAgent.class);
        ReflectionTestUtils.setField(executor, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(executor, "agentToolGuard", agentToolGuard);
        ReflectionTestUtils.setField(executor, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        when(agentFactory.build(1L)).thenReturn(agent);
        when(agent.chat("node1", "执行任务")).thenReturn("done");
        Map<String, Object> config = new HashMap<>();
        config.put("agentId", 1L);
        config.put("task", "执行任务");
        ModelUsageSceneEnum originalScene = ModelUsageSceneHolder.current();
        Map<String, String> output = executor.execute("node1", config, Map.of(), Map.of(), Map.of());
        assertEquals("done", output.get("node1text"));
        verify(agentToolGuard, times(2)).reset("node1");
        assertEquals(originalScene, ModelUsageSceneHolder.current());
    }

    /**
     * 验证配置了memoryId时以解析值作为会话标识，chat前后重置均落在该标识上
     */
    @Test
    void shouldResetGuardWithConfiguredMemoryId() {
        AgentTaskExecutor executor = new AgentTaskExecutor();
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentToolGuard agentToolGuard = mock(AgentToolGuard.class);
        IAgent agent = mock(IAgent.class);
        ReflectionTestUtils.setField(executor, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(executor, "agentToolGuard", agentToolGuard);
        ReflectionTestUtils.setField(executor, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        when(agentFactory.build(1L)).thenReturn(agent);
        when(agent.chat("mem-1", "执行任务")).thenReturn("done");
        Map<String, Object> config = new HashMap<>();
        config.put("agentId", 1L);
        config.put("task", "执行任务");
        config.put("memoryId", "mem-1");
        Map<String, String> output = executor.execute("node1", config, Map.of(), Map.of(), Map.of());
        assertEquals("done", output.get("node1text"));
        verify(agentToolGuard, times(2)).reset("mem-1");
    }

    /**
     * 验证chat抛出工具超限异常时节点以RuntimeException失败且cause链保留超限异常，终态仍重置计数并恢复场景栈
     */
    @Test
    void shouldKeepLimitExceptionCauseAndReset() {
        AgentTaskExecutor executor = new AgentTaskExecutor();
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentToolGuard agentToolGuard = mock(AgentToolGuard.class);
        IAgent agent = mock(IAgent.class);
        ReflectionTestUtils.setField(executor, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(executor, "agentToolGuard", agentToolGuard);
        ReflectionTestUtils.setField(executor, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        when(agentFactory.build(1L)).thenReturn(agent);
        AgentToolLimitException limitException = AgentToolLimitException.totalLimit(20);
        when(agent.chat("node1", "执行任务")).thenThrow(limitException);
        Map<String, Object> config = new HashMap<>();
        config.put("agentId", 1L);
        config.put("task", "执行任务");
        ModelUsageSceneEnum originalScene = ModelUsageSceneHolder.current();
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> executor.execute("node1", config, Map.of(), Map.of(), Map.of()));
        assertInstanceOf(AgentToolLimitException.class, exception.getCause());
        verify(agentToolGuard, times(2)).reset("node1");
        assertEquals(originalScene, ModelUsageSceneHolder.current());
    }
}
