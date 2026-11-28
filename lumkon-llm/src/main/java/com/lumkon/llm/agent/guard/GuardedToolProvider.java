package com.lumkon.llm.agent.guard;

import com.lumkon.llm.trace.ModelTraceRecorder;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.service.tool.ToolExecutor;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;

import java.util.HashMap;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:00:00
 * 带循环防护的工具供应器，包装MCP等动态工具来源的全部执行器
 */
public class GuardedToolProvider implements ToolProvider {
    private final ToolProvider delegate;
    private final AgentToolGuard guard;
    private final int maxToolCalls;
    private final ModelTraceRecorder traceRecorder;

    public GuardedToolProvider(ToolProvider delegate, AgentToolGuard guard, int maxToolCalls) {
        this(delegate, guard, maxToolCalls, null);
    }

    public GuardedToolProvider(ToolProvider delegate, AgentToolGuard guard, int maxToolCalls, ModelTraceRecorder traceRecorder) {
        if (delegate == null || guard == null || maxToolCalls < 1) {
            throw new IllegalArgumentException("guarded tool provider params are invalid");
        }
        this.delegate = delegate;
        this.guard = guard;
        this.maxToolCalls = maxToolCalls;
        this.traceRecorder = traceRecorder;
    }

    /**
     * 提供工具并逐项包装执行器，工具规格保持委托结果不变
     * @param request 工具供应请求
     * @return 带防护的工具供应结果
     */
    @Override
    public ToolProviderResult provideTools(ToolProviderRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("tool provider request must not be null");
        }
        ToolProviderResult delegateResult = delegate.provideTools(request);
        Map<ToolSpecification, ToolExecutor> delegateTools = delegateResult.tools();
        Map<ToolSpecification, ToolExecutor> guardedTools = new HashMap<>();
        for (Map.Entry<ToolSpecification, ToolExecutor> entry : delegateTools.entrySet()) {
            ToolSpecification specification = entry.getKey();
            ToolExecutor executor = entry.getValue();
            GuardedToolExecutor guardedExecutor = new GuardedToolExecutor(executor, guard, maxToolCalls, traceRecorder);
            guardedTools.put(specification, guardedExecutor);
        }
        return new ToolProviderResult(guardedTools);
    }
}
