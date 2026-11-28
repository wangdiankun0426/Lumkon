package com.lumkon.test.llm;

import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.memory.RedisChatMemory;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * @since 2026-11-21 14:00:00
 * 多模态轮次记忆回滚匹配测试
 */
public class AgentRollbackMultimodalTest {
    private AgentFactory agentFactory;
    private RedisChatMemory redisChatMemory;

    @BeforeEach
    void setUp() {
        agentFactory = new AgentFactory();
        redisChatMemory = mock(RedisChatMemory.class);
        ReflectionTestUtils.setField(agentFactory, "redisChatMemory", redisChatMemory);
    }

    /**
     * 验证含图片的多模态用户消息按文本内容匹配回滚，截断该轮及其后的失败回复，更早轮次保留
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldRollbackMultimodalTurnByText() {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(UserMessage.from("earlier question"));
        messages.add(AiMessage.from("earlier answer"));
        messages.add(this.createMultimodalMessage("看图回答"));
        messages.add(AiMessage.from("partial failed answer"));
        when(redisChatMemory.getMessages("m1")).thenReturn(messages);
        agentFactory.rollbackFailedTurn("m1", "看图回答");
        ArgumentCaptor<List<ChatMessage>> retainedCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisChatMemory).updateMessages(eq("m1"), retainedCaptor.capture());
        List<ChatMessage> retained = retainedCaptor.getValue();
        assertEquals(2, retained.size());
        assertEquals(UserMessage.from("earlier question"), retained.get(0));
        assertEquals(AiMessage.from("earlier answer"), retained.get(1));
    }

    /**
     * 验证多段文本内容按换行拼接后参与匹配，与发起侧文本加图片的组装顺序一致
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldMatchJoinedTextSegments() {
        List<Content> contents = new ArrayList<>();
        TextContent first = TextContent.from("第一段");
        TextContent second = TextContent.from("第二段");
        contents.add(first);
        contents.add(second);
        ImageContent imageContent = ImageContent.from("aGVsbG8=", "image/png");
        contents.add(imageContent);
        UserMessage userMessage = UserMessage.from(contents);
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(userMessage);
        messages.add(AiMessage.from("failed answer"));
        when(redisChatMemory.getMessages("m1")).thenReturn(messages);
        agentFactory.rollbackFailedTurn("m1", "第一段\n第二段");
        ArgumentCaptor<List<ChatMessage>> retainedCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisChatMemory).updateMessages(eq("m1"), retainedCaptor.capture());
        List<ChatMessage> retained = retainedCaptor.getValue();
        assertEquals(0, retained.size());
    }

    /**
     * 验证纯文本轮次匹配行为不受多模态扩展影响，文本不一致的多模态轮次不被误删
     */
    @Test
    void shouldNotRollbackWhenMultimodalTextMismatch() {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(this.createMultimodalMessage("别的问题"));
        messages.add(AiMessage.from("answer"));
        when(redisChatMemory.getMessages("m1")).thenReturn(messages);
        agentFactory.rollbackFailedTurn("m1", "看图回答");
        verify(redisChatMemory, never()).updateMessages(any(), anyList());
    }

    /**
     * 构造文本加图片的多模态用户消息
     * @param text 文本内容
     * @return 多模态用户消息
     */
    private UserMessage createMultimodalMessage(String text) {
        TextContent textContent = TextContent.from(text);
        ImageContent imageContent = ImageContent.from("aGVsbG8=", "image/png");
        List<Content> contents = new ArrayList<>();
        contents.add(textContent);
        contents.add(imageContent);
        return UserMessage.from(contents);
    }
}
