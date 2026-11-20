package com.spark.test.llm;

import com.spark.common.bean.llm.query.ModelQuery;
import com.spark.common.bean.llm.result.ModelResult;
import com.spark.dao.llm.ModelDao;
import com.spark.llm.agent.AgentFactory;
import com.spark.llm.memory.RedisChatMemory;
import com.spark.llm.memory.TokenBudgetChatMemory;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 智能体对话记忆按模型上下文窗口选型的测试
 */
public class AgentFactoryChatMemoryTest {
    private AgentFactory agentFactory;
    private ModelDao modelDao;

    @BeforeEach
    void setUp() {
        agentFactory = new AgentFactory();
        modelDao = mock(ModelDao.class);
        RedisChatMemory redisChatMemory = mock(RedisChatMemory.class);
        ReflectionTestUtils.setField(agentFactory, "modelDao", modelDao);
        ReflectionTestUtils.setField(agentFactory, "redisChatMemory", redisChatMemory);
    }

    /**
     * 验证未配置上下文窗口时维持条数窗口记忆
     */
    @Test
    void shouldUseMessageWindowWhenContextLengthNull() {
        Integer contextLength = null;
        ChatMemory memory = ReflectionTestUtils.invokeMethod(agentFactory, "createChatMemory", "m1", contextLength, 10);
        assertInstanceOf(MessageWindowChatMemory.class, memory);
    }

    /**
     * 验证配置有效上下文窗口时启用token预算记忆且预留25%窗口
     */
    @Test
    void shouldUseTokenBudgetWhenContextLengthValid() {
        Integer contextLength = 8192;
        ChatMemory memory = ReflectionTestUtils.invokeMethod(agentFactory, "createChatMemory", "m1", contextLength, 10);
        assertInstanceOf(TokenBudgetChatMemory.class, memory);
        Object maxTokens = ReflectionTestUtils.getField(memory, "maxTokens");
        assertEquals(6144, maxTokens);
        Object maxMessages = ReflectionTestUtils.getField(memory, "maxMessages");
        assertEquals(10, maxMessages);
    }

    /**
     * 验证上下文窗口低于最小启用值时回退条数窗口，避免非正预算
     */
    @Test
    void shouldFallbackWhenContextLengthTooSmall() {
        Integer contextLength = 512;
        ChatMemory memory = ReflectionTestUtils.invokeMethod(agentFactory, "createChatMemory", "m1", contextLength, 10);
        assertInstanceOf(MessageWindowChatMemory.class, memory);
    }

    /**
     * 验证上下文窗口恰为最小启用值时启用token预算记忆
     */
    @Test
    void shouldUseTokenBudgetAtBoundary() {
        Integer contextLength = 1024;
        ChatMemory memory = ReflectionTestUtils.invokeMethod(agentFactory, "createChatMemory", "m1", contextLength, 10);
        assertInstanceOf(TokenBudgetChatMemory.class, memory);
        Object maxTokens = ReflectionTestUtils.getField(memory, "maxTokens");
        assertEquals(768, maxTokens);
    }

    /**
     * 验证按语言模型id查询上下文窗口，模型不存在时返回空值
     */
    @Test
    void shouldQueryContextLengthByModelId() {
        ModelResult modelResult = new ModelResult();
        modelResult.setContextLength(8192);
        when(modelDao.queryModel(any(ModelQuery.class))).thenReturn(modelResult);
        Integer contextLength = ReflectionTestUtils.invokeMethod(agentFactory, "queryContextLength", 1L);
        assertEquals(8192, contextLength);
        when(modelDao.queryModel(any(ModelQuery.class))).thenReturn(null);
        Integer missing = ReflectionTestUtils.invokeMethod(agentFactory, "queryContextLength", 2L);
        assertNull(missing);
    }
}
