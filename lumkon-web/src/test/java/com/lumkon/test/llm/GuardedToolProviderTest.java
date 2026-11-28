package com.lumkon.test.llm;

import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.agent.guard.AgentToolLimitException;
import com.lumkon.llm.agent.guard.GuardedToolExecutor;
import com.lumkon.llm.agent.guard.GuardedToolProvider;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;
import org.junit.jupiter.api.Test;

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
 * 带防护工具供应器的MCP工具包装测试
 */
public class GuardedToolProviderTest {

    /**
     * 验证委托供应结果的全部执行器被防护包装且工具规格保持不变
     */
    @Test
    void shouldWrapAllExecutorsKeepSpecs() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolProvider delegate = mock(ToolProvider.class);
        ToolSpecification specification = ToolSpecification.builder().name("mcp_tool").build();
        ToolExecutor executor = mock(ToolExecutor.class);
        ToolProviderResult delegateResult = new ToolProviderResult(Map.of(specification, executor));
        ToolProviderRequest request = new ToolProviderRequest(1L, UserMessage.from("hi"));
        when(delegate.provideTools(request)).thenReturn(delegateResult);
        GuardedToolProvider provider = new GuardedToolProvider(delegate, guard, 20);
        ToolProviderResult result = provider.provideTools(request);
        Map<ToolSpecification, ToolExecutor> tools = result.tools();
        assertEquals(1, tools.size());
        ToolExecutor wrappedExecutor = tools.get(specification);
        assertInstanceOf(GuardedToolExecutor.class, wrappedExecutor);
    }

    /**
     * 验证包装后的MCP执行器同样受总上限约束，超限时抛异常且委托执行器不再被调用
     */
    @Test
    void shouldEnforceLimitOnWrappedExecutor() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolProvider delegate = mock(ToolProvider.class);
        ToolSpecification specification = ToolSpecification.builder().name("mcp_tool").build();
        ToolExecutor executor = mock(ToolExecutor.class);
        ToolProviderResult delegateResult = new ToolProviderResult(Map.of(specification, executor));
        ToolProviderRequest request = new ToolProviderRequest(1L, UserMessage.from("hi"));
        when(delegate.provideTools(request)).thenReturn(delegateResult);
        ToolExecutionRequest executionRequest = ToolExecutionRequest.builder()
                .name("mcp_tool").arguments("{}").build();
        when(executor.execute(executionRequest, 1L)).thenReturn("ok");
        GuardedToolProvider provider = new GuardedToolProvider(delegate, guard, 1);
        ToolProviderResult result = provider.provideTools(request);
        ToolExecutor wrappedExecutor = result.tools().get(specification);
        String firstResult = wrappedExecutor.execute(executionRequest, 1L);
        assertEquals("ok", firstResult);
        assertThrows(AgentToolLimitException.class, () -> wrappedExecutor.execute(executionRequest, 1L));
        verify(executor, times(1)).execute(executionRequest, 1L);
    }
}
