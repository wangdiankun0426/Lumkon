package com.lumkon.test.llm;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:30:00
 * 工具防护测试桩，提供带memoryId注入的回显工具与无参工具
 */
public class GuardedToolFixture {
    private int invokeCount;

    /**
     * 回显工具，返回记忆id与入参拼接结果
     * @param memoryId 会话记忆id
     * @param text 入参文本
     * @return 拼接结果
     */
    @Tool(name = "echo_tool", value = "回显入参")
    public String echo(@ToolMemoryId Object memoryId, @P("入参文本") String text) {
        invokeCount++;
        return memoryId + ":" + text;
    }

    /**
     * 无参工具
     * @return 固定文本
     */
    @Tool(name = "ping_tool", value = "连通测试")
    public String ping() {
        invokeCount++;
        return "pong";
    }

    /**
     * 获取累计执行次数
     * @return 执行次数
     */
    public int getInvokeCount() {
        return invokeCount;
    }
}
