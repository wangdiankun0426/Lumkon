package com.lumkon.llm.agent.guard;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:00:00
 * 单次提问的工具调用计数状态，由守卫持锁访问
 */
public class AgentToolTurnState {
    private int totalCount;
    private String lastCallKey;
    private int consecutiveCount;

    /**
     * 记录一次工具调用，同工具同参数连续累加，换调用重置连续计数
     * @param callKey 工具名与参数拼接的调用标识
     */
    public synchronized void record(String callKey) {
        totalCount++;
        if (callKey.equals(lastCallKey)) {
            consecutiveCount++;
        } else {
            lastCallKey = callKey;
            consecutiveCount = 1;
        }
    }

    /**
     * 获取本轮累计调用次数
     * @return 累计次数
     */
    public int getTotalCount() {
        return totalCount;
    }

    /**
     * 获取当前同参连续调用次数
     * @return 连续次数
     */
    public int getConsecutiveCount() {
        return consecutiveCount;
    }
}
