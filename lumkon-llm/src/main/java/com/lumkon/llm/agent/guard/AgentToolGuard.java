package com.lumkon.llm.agent.guard;

import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:00:00
 * Agent工具循环守卫，按memoryId隔离单次提问计数，超限抛出中断异常
 */
@Component
public class AgentToolGuard {
    private static final Logger logger = LoggerFactory.getLogger(AgentToolGuard.class);
    public static final int DEFAULT_MAX_TOOL_CALLS = 20;
    public static final int MAX_CONSECUTIVE_SAME_CALLS = 5;
    private final Map<Object, AgentToolTurnState> turnStateMap = new ConcurrentHashMap<>();

    /**
     * 重置指定会话的本轮计数，轮首与终态各调用一次
     * @param memoryId 会话记忆id
     */
    public void reset(Object memoryId) {
        if (memoryId == null) {
            return;
        }
        turnStateMap.remove(memoryId);
    }

    /**
     * 校验一次工具调用是否放行，允许N次、第N+1次拒绝
     * @param memoryId 会话记忆id
     * @param toolName 工具名
     * @param arguments 工具参数JSON串
     * @param maxToolCalls 单次提问总次数上限
     */
    public void check(Object memoryId, String toolName, String arguments, int maxToolCalls) {
        if (memoryId == null || StringUtil.isBlank(toolName)) {
            return;
        }
        if (maxToolCalls < 1) {
            throw new IllegalArgumentException("maxToolCalls must be positive");
        }
        AgentToolTurnState state = turnStateMap.computeIfAbsent(memoryId, key -> new AgentToolTurnState());
        String callKey = toolName + ":" + arguments;
        synchronized (state) {
            state.record(callKey);
            int totalCount = state.getTotalCount();
            if (totalCount > maxToolCalls) {
                logger.warn("agent tool total limit exceeded, memoryId={}, toolName={}, totalCount={}, maxToolCalls={}",
                        memoryId, toolName, totalCount, maxToolCalls);
                throw AgentToolLimitException.totalLimit(maxToolCalls);
            }
            int consecutiveCount = state.getConsecutiveCount();
            if (consecutiveCount > MAX_CONSECUTIVE_SAME_CALLS) {
                logger.warn("agent tool consecutive limit exceeded, memoryId={}, toolName={}, consecutiveCount={}",
                        memoryId, toolName, consecutiveCount);
                throw AgentToolLimitException.consecutiveLimit(MAX_CONSECUTIVE_SAME_CALLS);
            }
        }
    }
}
