package com.lumkon.test.llm;

import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.memory.RedisChatMemory;
import com.lumkon.llm.memory.TokenBudgetChatMemory;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
    private RedisChatMemory redisChatMemory;

    @BeforeEach
    void setUp() {
        agentFactory = new AgentFactory();
        modelDao = mock(ModelDao.class);
        redisChatMemory = mock(RedisChatMemory.class);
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

    /**
     * 验证失败轮次回滚按问题文本匹配最后一次出现，截断该条用户消息及其后的工具残留与失败回复，更早的同问题轮次保留
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldRollbackFailedTurnFromLastMatchingQuestion() {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(UserMessage.from("q"));
        messages.add(AiMessage.from("a1"));
        messages.add(UserMessage.from("q"));
        messages.add(ToolExecutionResultMessage.from("t1", "searchKnowledge", "tool result"));
        messages.add(AiMessage.from("partial failed answer"));
        when(redisChatMemory.getMessages("m1")).thenReturn(messages);
        agentFactory.rollbackFailedTurn("m1", "q");
        ArgumentCaptor<List<ChatMessage>> retainedCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisChatMemory).updateMessages(eq("m1"), retainedCaptor.capture());
        List<ChatMessage> retained = retainedCaptor.getValue();
        assertEquals(2, retained.size());
        assertEquals(UserMessage.from("q"), retained.get(0));
        assertEquals(AiMessage.from("a1"), retained.get(1));
    }

    /**
     * 验证记忆中找不到匹配问题时不写回，避免误删无关轮次
     */
    @Test
    void shouldNotRollbackWhenQuestionNotMatched() {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(UserMessage.from("other question"));
        messages.add(AiMessage.from("other answer"));
        when(redisChatMemory.getMessages("m1")).thenReturn(messages);
        agentFactory.rollbackFailedTurn("m1", "q");
        verify(redisChatMemory, never()).updateMessages(any(), anyList());
    }

    /**
     * 验证空记忆、空会话id与空问题均直接返回不写回
     */
    @Test
    void shouldNotRollbackWhenMemoryEmptyOrParamBlank() {
        when(redisChatMemory.getMessages("m1")).thenReturn(new ArrayList<>());
        agentFactory.rollbackFailedTurn("m1", "q");
        agentFactory.rollbackFailedTurn(null, "q");
        agentFactory.rollbackFailedTurn("m1", " ");
        verify(redisChatMemory, never()).updateMessages(any(), anyList());
    }
}
