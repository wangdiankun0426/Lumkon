package com.lumkon.test.llm;

import com.lumkon.common.enums.ModelErrorTypeEnum;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.agent.guard.AgentToolLimitException;
import com.lumkon.llm.agent.guard.GuardedToolExecutor;
import com.lumkon.llm.trace.ModelTraceRecorder;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.service.tool.ToolExecutor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
 * 带防护工具执行器的委托透传与超限拦截测试
 */
public class GuardedToolExecutorTest {

    /**
     * 验证未超限时请求与memoryId原样透传给委托执行器并返回其结果
     */
    @Test
    void shouldDelegateWithRequestAndMemoryId() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolExecutor delegate = mock(ToolExecutor.class);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("tool").arguments("{}").build();
        when(delegate.execute(request, 1L)).thenReturn("ok");
        GuardedToolExecutor executor = new GuardedToolExecutor(delegate, guard, 20);
        String result = executor.execute(request, 1L);
        assertEquals("ok", result);
        verify(delegate).execute(request, 1L);
    }

    /**
     * 验证总上限为1时第二次调用抛出超限异常且委托执行器不再被调用
     */
    @Test
    void shouldNotDelegateWhenGuardRejects() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolExecutor delegate = mock(ToolExecutor.class);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("tool").arguments("{}").build();
        when(delegate.execute(request, 1L)).thenReturn("ok");
        GuardedToolExecutor executor = new GuardedToolExecutor(delegate, guard, 1);
        String result = executor.execute(request, 1L);
        assertEquals("ok", result);
        assertThrows(AgentToolLimitException.class, () -> executor.execute(request, 1L));
        verify(delegate, times(1)).execute(request, 1L);
    }

    /**
     * 验证@Tool对象转换后规格名与注解一致，两个工具方法全部生成执行器
     */
    @Test
    void shouldBuildSpecsFromToolObject() {
        AgentToolGuard guard = new AgentToolGuard();
        GuardedToolFixture fixture = new GuardedToolFixture();
        Map<ToolSpecification, ToolExecutor> toolMap = GuardedToolExecutor.fromToolObject(fixture, guard, 20);
        assertEquals(2, toolMap.size());
        List<String> names = new ArrayList<>();
        for (ToolSpecification specification : toolMap.keySet()) {
            String name = specification.name();
            names.add(name);
        }
        assertTrue(names.contains("echo_tool"));
        assertTrue(names.contains("ping_tool"));
    }

    /**
     * 验证转换后的执行器注入memoryId生效，且超限拦截时工具方法本体不再执行
     */
    @Test
    void shouldInjectMemoryIdAndEnforceLimit() {
        AgentToolGuard guard = new AgentToolGuard();
        GuardedToolFixture fixture = new GuardedToolFixture();
        Map<ToolSpecification, ToolExecutor> toolMap = GuardedToolExecutor.fromToolObject(fixture, guard, 1);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("echo_tool").arguments("{\"text\":\"hi\"}").build();
        ToolExecutor executor = this.findExecutorByName(toolMap, "echo_tool");
        String result = executor.execute(request, 99L);
        assertEquals("99:hi", result);
        assertEquals(1, fixture.getInvokeCount());
        assertThrows(AgentToolLimitException.class, () -> executor.execute(request, 99L));
        assertEquals(1, fixture.getInvokeCount());
    }

    /**
     * 验证挂载采集器后工具执行成功记录一条成功span，错误分类为空
     */
    @Test
    void shouldRecordSuccessSpan() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolExecutor delegate = mock(ToolExecutor.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("tool").arguments("{}").build();
        when(delegate.execute(request, 1L)).thenReturn("ok");
        GuardedToolExecutor executor = new GuardedToolExecutor(delegate, guard, 20, traceRecorder);
        String result = executor.execute(request, 1L);
        assertEquals("ok", result);
        verify(traceRecorder).recordToolSpan(eq("tool"), anyLong(), isNull());
    }

    /**
     * 验证委托执行器抛出异常时记录失败span并原样向外传播，普通异常归类为UNKNOWN
     */
    @Test
    void shouldRecordErrorSpanOnDelegateFailure() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolExecutor delegate = mock(ToolExecutor.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("tool").arguments("{}").build();
        RuntimeException error = new RuntimeException("boom");
        when(delegate.execute(request, 1L)).thenThrow(error);
        GuardedToolExecutor executor = new GuardedToolExecutor(delegate, guard, 20, traceRecorder);
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> executor.execute(request, 1L));
        assertEquals(error, thrown);
        verify(traceRecorder).recordToolSpan(eq("tool"), anyLong(), eq(ModelErrorTypeEnum.UNKNOWN.name()));
    }

    /**
     * 验证守卫超限拦截也记录一条失败span，超限异常自带INVALID分类，首次成功与第二次超限各记录一次
     */
    @Test
    void shouldRecordErrorSpanOnGuardReject() {
        AgentToolGuard guard = new AgentToolGuard();
        ToolExecutor delegate = mock(ToolExecutor.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .name("tool").arguments("{}").build();
        when(delegate.execute(request, 1L)).thenReturn("ok");
        GuardedToolExecutor executor = new GuardedToolExecutor(delegate, guard, 1, traceRecorder);
        executor.execute(request, 1L);
        assertThrows(AgentToolLimitException.class, () -> executor.execute(request, 1L));
        verify(traceRecorder).recordToolSpan(eq("tool"), anyLong(), isNull());
        verify(traceRecorder).recordToolSpan(eq("tool"), anyLong(), eq(ModelErrorTypeEnum.INVALID.name()));
    }

    /**
     * 按工具名查找执行器
     * @param toolMap 工具映射
     * @param name 工具名
     * @return 执行器
     */
    private ToolExecutor findExecutorByName(Map<ToolSpecification, ToolExecutor> toolMap, String name) {
        for (Map.Entry<ToolSpecification, ToolExecutor> entry : toolMap.entrySet()) {
            ToolSpecification specification = entry.getKey();
            if (name.equals(specification.name())) {
                return entry.getValue();
            }
        }
        throw new IllegalStateException("tool not found, name=" + name);
    }
}
