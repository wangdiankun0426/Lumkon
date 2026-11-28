package com.lumkon.test.llm;

import com.lumkon.llm.agent.guard.AgentToolErrorHandler;
import com.lumkon.llm.agent.guard.AgentToolLimitException;
import dev.langchain4j.service.tool.ToolErrorHandlerResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:30:00
 * 工具执行错误处理器的中断与喂回分支测试
 */
public class AgentToolErrorHandlerTest {

    /**
     * 验证超限异常原样向外抛出中断本轮回答，不被转为文本喂回模型
     */
    @Test
    void shouldRethrowLimitException() {
        AgentToolErrorHandler handler = new AgentToolErrorHandler();
        AgentToolLimitException limitException = AgentToolLimitException.totalLimit(20);
        AgentToolLimitException thrown = assertThrows(AgentToolLimitException.class,
                () -> handler.handle(limitException, null));
        assertSame(limitException, thrown);
    }

    /**
     * 验证普通工具异常转为携带原始消息的中文错误文本喂回模型
     */
    @Test
    void shouldReturnErrorTextForGenericException() {
        AgentToolErrorHandler handler = new AgentToolErrorHandler();
        RuntimeException error = new RuntimeException("boom");
        ToolErrorHandlerResult result = handler.handle(error, null);
        String text = result.text();
        assertTrue(text.contains("工具执行异常"));
        assertTrue(text.contains("boom"));
    }

    /**
     * 验证异常为空时返回通用错误文本不抛空指针
     */
    @Test
    void shouldReturnGenericTextForNull() {
        AgentToolErrorHandler handler = new AgentToolErrorHandler();
        ToolErrorHandlerResult result = handler.handle(null, null);
        assertEquals("工具执行异常", result.text());
    }
}
