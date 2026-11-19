package com.spark.llm.agent.guard;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.service.tool.DefaultToolExecutor;
import dev.langchain4j.service.tool.ToolExecutor;

import java.lang.reflect.Method;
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
 * 带循环防护的工具执行器，先经守卫校验再委托真实执行
 */
public class GuardedToolExecutor implements ToolExecutor {
    private final ToolExecutor delegate;
    private final AgentToolGuard guard;
    private final int maxToolCalls;

    public GuardedToolExecutor(ToolExecutor delegate, AgentToolGuard guard, int maxToolCalls) {
        if (delegate == null || guard == null || maxToolCalls < 1) {
            throw new IllegalArgumentException("guarded tool executor params are invalid");
        }
        this.delegate = delegate;
        this.guard = guard;
        this.maxToolCalls = maxToolCalls;
    }

    /**
     * 执行工具调用，超限异常直接向外传播中断本轮回答
     * @param request 工具调用请求
     * @param memoryId 会话记忆id
     * @return 工具执行结果
     */
    @Override
    public String execute(ToolExecutionRequest request, Object memoryId) {
        if (request == null) {
            throw new IllegalArgumentException("tool request must not be null");
        }
        guard.check(memoryId, request.name(), request.arguments(), maxToolCalls);
        return delegate.execute(request, memoryId);
    }

    /**
     * 将@Tool注解对象转换为带防护的工具映射，异常开关与SDK内部装配一致
     * @param toolObject 工具对象
     * @param guard 循环守卫
     * @param maxToolCalls 单次提问总次数上限
     * @return 工具规格与执行器映射
     */
    public static Map<ToolSpecification, ToolExecutor> fromToolObject(Object toolObject, AgentToolGuard guard, int maxToolCalls) {
        if (toolObject == null || guard == null || maxToolCalls < 1) {
            throw new IllegalArgumentException("tool object params are invalid");
        }
        Map<ToolSpecification, ToolExecutor> toolMap = new HashMap<>();
        Method[] methods = toolObject.getClass().getMethods();
        for (Method method : methods) {
            if (method.getAnnotation(Tool.class) == null) {
                continue;
            }
            ToolSpecification specification = ToolSpecifications.toolSpecificationFrom(method);
            DefaultToolExecutor executor = DefaultToolExecutor.builder()
                    .object(toolObject)
                    .originalMethod(method)
                    .methodToInvoke(method)
                    .wrapToolArgumentsExceptions(true)
                    .propagateToolExecutionExceptions(true)
                    .build();
            GuardedToolExecutor guardedExecutor = new GuardedToolExecutor(executor, guard, maxToolCalls);
            toolMap.put(specification, guardedExecutor);
        }
        return toolMap;
    }
}
