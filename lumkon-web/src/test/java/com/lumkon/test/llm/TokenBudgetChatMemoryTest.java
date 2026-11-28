package com.lumkon.test.llm;

import com.lumkon.llm.memory.TokenBudgetChatMemory;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.TokenCountEstimator;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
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
 * token预算对话记忆窗口的淘汰与保留语义测试
 */
public class TokenBudgetChatMemoryTest {
    private ChatMemoryStore store;
    private TokenCountEstimator estimator;
    private List<ChatMessage> stored;

    @BeforeEach
    void setUp() {
        stored = new ArrayList<>();
        store = mock(ChatMemoryStore.class);
        when(store.getMessages(any())).thenAnswer(invocation -> new ArrayList<>(stored));
        doAnswer(invocation -> {
            List<ChatMessage> messages = invocation.getArgument(1);
            stored = new ArrayList<>(messages);
            return null;
        }).when(store).updateMessages(any(), any());
        doAnswer(invocation -> {
            stored = new ArrayList<>();
            return null;
        }).when(store).deleteMessages(any());
        estimator = mock(TokenCountEstimator.class);
        when(estimator.estimateTokenCountInMessages(any())).thenAnswer(invocation -> {
            Iterable<ChatMessage> messages = invocation.getArgument(0);
            return this.estimateByLength(messages);
        });
    }

    /**
     * 验证超出token预算时从最旧消息淘汰且保持剩余消息顺序
     */
    @Test
    void shouldEvictOldestWhenOverTokenBudget() {
        TokenBudgetChatMemory memory = this.createMemory(10, 100);
        memory.add(new UserMessage("aaaa"));
        memory.add(new UserMessage("bbbb"));
        memory.add(new UserMessage("cccc"));
        List<ChatMessage> messages = memory.messages();
        List<String> texts = this.extractTexts(messages);
        List<String> expected = List.of("bbbb", "cccc");
        assertEquals(expected, texts);
    }

    /**
     * 验证token未超预算但超出条数上限时仍按条数淘汰最旧消息
     */
    @Test
    void shouldEvictByMessageCount() {
        TokenBudgetChatMemory memory = this.createMemory(1000, 2);
        memory.add(new UserMessage("a"));
        memory.add(new UserMessage("b"));
        memory.add(new UserMessage("c"));
        List<ChatMessage> messages = memory.messages();
        List<String> texts = this.extractTexts(messages);
        List<String> expected = List.of("b", "c");
        assertEquals(expected, texts);
    }

    /**
     * 验证系统消息置顶保留，重复系统消息替换旧值，淘汰时不丢系统消息
     */
    @Test
    void shouldKeepAndReplaceSystemMessage() {
        TokenBudgetChatMemory memory = this.createMemory(1000, 2);
        memory.add(new SystemMessage("sys1"));
        memory.add(new UserMessage("u1"));
        memory.add(new SystemMessage("sys2"));
        List<ChatMessage> afterReplace = memory.messages();
        assertInstanceOf(SystemMessage.class, afterReplace.get(0));
        SystemMessage systemMessage = (SystemMessage) afterReplace.get(0);
        assertEquals("sys2", systemMessage.text());
        assertEquals(2, afterReplace.size());
        memory.add(new UserMessage("u2"));
        List<ChatMessage> afterEvict = memory.messages();
        List<String> texts = this.extractTexts(afterEvict);
        List<String> expected = List.of("sys2", "u2");
        assertEquals(expected, texts);
    }

    /**
     * 验证淘汰带工具调用请求的回复时连带清除对应孤儿工具结果消息
     */
    @Test
    void shouldRemoveOrphanToolResults() {
        TokenBudgetChatMemory memory = this.createMemory(1000, 2);
        ToolExecutionRequest request = ToolExecutionRequest.builder().id("t1").name("search").arguments("{}").build();
        AiMessage aiMessage = AiMessage.from(request);
        ToolExecutionResultMessage resultMessage = ToolExecutionResultMessage.from(request, "r1");
        memory.add(aiMessage);
        memory.add(resultMessage);
        memory.add(new UserMessage("next"));
        List<ChatMessage> messages = memory.messages();
        List<String> texts = this.extractTexts(messages);
        List<String> expected = List.of("next");
        assertEquals(expected, texts);
    }

    /**
     * 验证淘汰一组工具消息时不影响其余仍配对的工具调用与结果
     */
    @Test
    void shouldKeepPairedToolMessages() {
        TokenBudgetChatMemory memory = this.createMemory(1000, 4);
        ToolExecutionRequest firstRequest = ToolExecutionRequest.builder().id("t1").name("search").arguments("{}").build();
        ToolExecutionRequest secondRequest = ToolExecutionRequest.builder().id("t2").name("search").arguments("{}").build();
        AiMessage firstAi = AiMessage.from(firstRequest);
        ToolExecutionResultMessage firstResult = ToolExecutionResultMessage.from(firstRequest, "r1");
        AiMessage secondAi = AiMessage.from(secondRequest);
        ToolExecutionResultMessage secondResult = ToolExecutionResultMessage.from(secondRequest, "r2");
        memory.add(firstAi);
        memory.add(firstResult);
        memory.add(secondAi);
        memory.add(secondResult);
        memory.add(new UserMessage("next"));
        List<ChatMessage> messages = memory.messages();
        assertEquals(3, messages.size());
        assertInstanceOf(AiMessage.class, messages.get(0));
        assertInstanceOf(ToolExecutionResultMessage.class, messages.get(1));
        ToolExecutionResultMessage keptResult = (ToolExecutionResultMessage) messages.get(1);
        assertEquals("t2", keptResult.id());
    }

    /**
     * 验证单条消息即超预算时仍保留最新一条，不产生空记忆
     */
    @Test
    void shouldKeepLatestWhenSingleMessageExceedsBudget() {
        TokenBudgetChatMemory memory = this.createMemory(5, 100);
        memory.add(new UserMessage("aaaaaaaaaa"));
        List<ChatMessage> messages = memory.messages();
        assertEquals(1, messages.size());
    }

    /**
     * 验证清空记忆委托存储删除
     */
    @Test
    void shouldClearStore() {
        TokenBudgetChatMemory memory = this.createMemory(1000, 10);
        memory.add(new UserMessage("a"));
        memory.clear();
        List<ChatMessage> messages = memory.messages();
        assertEquals(0, messages.size());
    }

    /**
     * 构造记忆窗口
     * @param maxTokens token预算
     * @param maxMessages 条数上限
     * @return 记忆窗口
     */
    private TokenBudgetChatMemory createMemory(int maxTokens, int maxMessages) {
        return new TokenBudgetChatMemory("m1", maxTokens, maxMessages, estimator, store);
    }

    /**
     * 按文本长度确定性估算token
     * @param messages 消息集合
     * @return token数
     */
    private int estimateByLength(Iterable<ChatMessage> messages) {
        int total = 0;
        for (ChatMessage message : messages) {
            String text = this.extractText(message);
            if (text != null) {
                total += text.length();
            }
        }
        return total;
    }

    /**
     * 提取消息文本
     * @param message 消息
     * @return 文本，无文本返回null
     */
    private String extractText(ChatMessage message) {
        if (message instanceof UserMessage userMessage) {
            return userMessage.singleText();
        }
        if (message instanceof AiMessage aiMessage) {
            return aiMessage.text();
        }
        if (message instanceof SystemMessage systemMessage) {
            return systemMessage.text();
        }
        if (message instanceof ToolExecutionResultMessage resultMessage) {
            return resultMessage.text();
        }
        return null;
    }

    /**
     * 提取消息文本列表
     * @param messages 消息列表
     * @return 文本列表
     */
    private List<String> extractTexts(List<ChatMessage> messages) {
        List<String> texts = new ArrayList<>();
        for (ChatMessage message : messages) {
            String text = this.extractText(message);
            texts.add(text);
        }
        return texts;
    }
}
