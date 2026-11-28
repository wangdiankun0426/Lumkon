package com.lumkon.llm.agent.guard;

import com.lumkon.common.enums.ModelErrorTypeEnum;
import com.lumkon.llm.model.error.ModelInvocationException;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:00:00
 * 工具调用超限异常，归类为不可重试的无效请求，携带中文用户提示
 */
public class AgentToolLimitException extends ModelInvocationException {

    public AgentToolLimitException(String message, String userMessage) {
        super(ModelErrorTypeEnum.INVALID, null, message, null, userMessage);
    }

    /**
     * 构造总次数超限异常
     * @param maxToolCalls 总次数上限
     * @return 超限异常
     */
    public static AgentToolLimitException totalLimit(int maxToolCalls) {
        return new AgentToolLimitException(
                "agent tool total limit exceeded, maxToolCalls=" + maxToolCalls,
                "工具调用已达上限，本次回答已终止");
    }

    /**
     * 构造同参连续超限异常
     * @param maxConsecutive 同参连续上限
     * @return 超限异常
     */
    public static AgentToolLimitException consecutiveLimit(int maxConsecutive) {
        return new AgentToolLimitException(
                "agent tool consecutive limit exceeded, maxConsecutive=" + maxConsecutive,
                "检测到重复工具调用，本次回答已终止");
    }
}
