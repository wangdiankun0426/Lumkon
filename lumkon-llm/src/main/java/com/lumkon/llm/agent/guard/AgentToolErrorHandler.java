package com.lumkon.llm.agent.guard;

import dev.langchain4j.service.tool.ToolErrorContext;
import dev.langchain4j.service.tool.ToolErrorHandlerResult;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:00:00
 * 工具执行错误处理器，超限异常向外传播中断流，其余异常转文本喂回模型
 */
public class AgentToolErrorHandler implements ToolExecutionErrorHandler {
    private static final Logger logger = LoggerFactory.getLogger(AgentToolErrorHandler.class);

    /**
     * 处理工具执行异常
     * @param throwable 工具异常
     * @param context 工具错误上下文
     * @return 喂回模型的错误文本
     */
    @Override
    public ToolErrorHandlerResult handle(Throwable throwable, ToolErrorContext context) {
        if (throwable instanceof AgentToolLimitException limitException) {
            throw limitException;
        }
        if (throwable == null) {
            return ToolErrorHandlerResult.text("工具执行异常");
        }
        String errorMessage = throwable.getMessage();
        logger.warn("tool execution error handled, errMsg={}", errorMessage);
        return ToolErrorHandlerResult.text("工具执行异常：" + errorMessage);
    }
}
