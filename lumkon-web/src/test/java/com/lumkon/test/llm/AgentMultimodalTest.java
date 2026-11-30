package com.lumkon.test.llm;

import com.lumkon.llm.agent.IAgent;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 智能体多模态流式接口真实链路测试
 */
public class AgentMultimodalTest {

    /**
     * 验证AiServices真实代理streamChatWithContents接口，文本模板与图片列表合并为单条多模态用户消息送达模型，
     * 确认String加List ImageContent双UserMessage参数签名在LangChain4j当前版本可用
     */
    @Test
    void shouldSendImageContentToModelViaAiServices() throws Exception {
        StreamingChatModel streamingChatModel = mock(StreamingChatModel.class);
        ChatModel chatModel = mock(ChatModel.class);
        AtomicReference<ChatRequest> requestRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        doAnswer(invocation -> {
            ChatRequest chatRequest = invocation.getArgument(0);
            requestRef.set(chatRequest);
            StreamingChatResponseHandler handler = invocation.getArgument(1);
            AiMessage aiMessage = AiMessage.from("ok");
            ChatResponse chatResponse = ChatResponse.builder().aiMessage(aiMessage).build();
            handler.onCompleteResponse(chatResponse);
            latch.countDown();
            return null;
        }).when(streamingChatModel).chat(any(ChatRequest.class), any(StreamingChatResponseHandler.class));
        IAgent agent = AiServices.builder(IAgent.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(10))
                .build();
        ImageContent imageContent = ImageContent.from("aGVsbG8=", "image/png");
        List<ImageContent> images = List.of(imageContent);
        TokenStream tokenStream = agent.streamChatWithContents("space-1", "描述这张图片", images);
        tokenStream.onPartialResponse(partial -> { }).onError(error -> { }).start();
        boolean completed = latch.await(10, TimeUnit.SECONDS);
        assertTrue(completed);
        ChatRequest chatRequest = requestRef.get();
        List<ChatMessage> messages = chatRequest.messages();
        assertEquals(1, messages.size());
        ChatMessage chatMessage = messages.get(0);
        assertInstanceOf(UserMessage.class, chatMessage);
        UserMessage userMessage = (UserMessage) chatMessage;
        List<Content> sentContents = userMessage.contents();
        assertEquals(2, sentContents.size());
        assertInstanceOf(TextContent.class, sentContents.get(0));
        TextContent sentText = (TextContent) sentContents.get(0);
        assertEquals("描述这张图片", sentText.text());
        assertInstanceOf(ImageContent.class, sentContents.get(1));
        ImageContent sentImage = (ImageContent) sentContents.get(1);
        assertEquals("aGVsbG8=", sentImage.image().base64Data());
        assertEquals("image/png", sentImage.image().mimeType());
    }
}
