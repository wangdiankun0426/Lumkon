package com.lumkon.test.llm;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.dto.ModelInfo;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.common.bean.llm.TraceSpanState;
import com.lumkon.llm.usage.ModelRetryContext;
import com.lumkon.llm.usage.ModelUsageChatListener;
import com.lumkon.llm.usage.ModelUsageRecorder;
import dev.langchain4j.model.chat.listener.ChatModelErrorContext;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiTokenUsage;
import dev.langchain4j.model.output.TokenUsage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 17:00:00
 * 语言模型用量与链路监听器的span快照传递测试
 */
public class ModelUsageChatListenerTest {

    @AfterEach
    void tearDown() {
        ModelRetryContext retryContext = ModelRetryContext.current();
        if (retryContext != null) {
            ModelRetryContext.unbind(retryContext);
        }
        TraceLogUtil.removeTrackId();
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证当前线程有链路追踪id时onRequest将span起始状态存入attributes，会话身份随快照固化
     */
    @Test
    void shouldStoreTraceStateOnRequest() {
        TraceLogUtil.generateTrackId("listenerTrace1");
        SessionHolder.setCurrentTenantId(103L);
        SessionHolder.setCurrentUserId(201L);
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo, traceRecorder);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        TraceSpanState traceState = null;
        for (Object value : attributes.values()) {
            if (value instanceof TraceSpanState) {
                traceState = (TraceSpanState) value;
            }
        }
        assertNotNull(traceState);
        assertEquals("listenerTrace1", traceState.getTraceId());
        assertEquals(103L, traceState.getTenantId());
        assertEquals(201L, traceState.getUserId());
    }

    /**
     * 验证当前线程无链路追踪id时不存span状态，后台场景不产生孤儿trace
     */
    @Test
    void shouldNotStoreTraceStateWithoutTrackId() {
        TraceLogUtil.removeTrackId();
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo, traceRecorder);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        boolean hasTraceState = false;
        for (Object value : attributes.values()) {
            if (value instanceof TraceSpanState) {
                hasTraceState = true;
            }
        }
        assertFalse(hasTraceState);
    }

    /**
     * 验证onResponse凭attributes上报成功span，实际目标模型与重试降级计数和token一并携带
     */
    @Test
    void shouldRecordModelSpanOnResponse() {
        TraceLogUtil.generateTrackId("listenerTrace2");
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelInfo actualModelInfo = new ModelInfo(9L, "gpt-backup", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo, traceRecorder);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        ModelRetryContext retryContext = ModelRetryContext.current();
        retryContext.incrementRetryCount();
        retryContext.incrementRetryCount();
        retryContext.selectTarget(actualModelInfo, true);
        ModelRetryContext.unbind(retryContext);
        ChatModelResponseContext responseContext = mock(ChatModelResponseContext.class);
        ChatResponse chatResponse = mock(ChatResponse.class);
        TokenUsage tokenUsage = new TokenUsage(10, 20);
        when(responseContext.attributes()).thenReturn(attributes);
        when(responseContext.chatResponse()).thenReturn(chatResponse);
        when(chatResponse.tokenUsage()).thenReturn(tokenUsage);
        listener.onResponse(responseContext);
        verify(traceRecorder).recordModelSpan(any(TraceSpanState.class), eq(actualModelInfo), anyLong(),
                eq(10), eq(20), eq(2), eq(true), isNull());
        verify(recorder).record(eq(actualModelInfo), any(), eq(10), eq(20), eq(30), isNull(), eq(2), eq(true));
    }

    /**
     * 验证OpenAI协议用量携带缓存命中token时随用量上报，输入输出token口径不变
     */
    @Test
    void shouldExtractCachedTokensFromOpenAiUsage() {
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        ModelRetryContext retryContext = ModelRetryContext.current();
        ModelRetryContext.unbind(retryContext);
        OpenAiTokenUsage.InputTokensDetails inputTokensDetails = OpenAiTokenUsage.InputTokensDetails.builder()
                .cachedTokens(60)
                .build();
        OpenAiTokenUsage tokenUsage = OpenAiTokenUsage.builder()
                .inputTokenCount(100)
                .outputTokenCount(20)
                .totalTokenCount(120)
                .inputTokensDetails(inputTokensDetails)
                .build();
        ChatModelResponseContext responseContext = mock(ChatModelResponseContext.class);
        ChatResponse chatResponse = mock(ChatResponse.class);
        when(responseContext.attributes()).thenReturn(attributes);
        when(responseContext.chatResponse()).thenReturn(chatResponse);
        when(chatResponse.tokenUsage()).thenReturn(tokenUsage);
        listener.onResponse(responseContext);
        verify(recorder).record(eq(modelInfo), any(), eq(100), eq(20), eq(120), eq(60), eq(0), eq(false));
    }

    /**
     * 验证OpenAI协议用量未携带输入明细时缓存token上报为空，不影响其余token采集
     */
    @Test
    void shouldKeepNullCachedTokensWithoutDetails() {
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        ModelRetryContext retryContext = ModelRetryContext.current();
        ModelRetryContext.unbind(retryContext);
        OpenAiTokenUsage tokenUsage = OpenAiTokenUsage.builder()
                .inputTokenCount(10)
                .outputTokenCount(20)
                .totalTokenCount(30)
                .build();
        ChatModelResponseContext responseContext = mock(ChatModelResponseContext.class);
        ChatResponse chatResponse = mock(ChatResponse.class);
        when(responseContext.attributes()).thenReturn(attributes);
        when(responseContext.chatResponse()).thenReturn(chatResponse);
        when(chatResponse.tokenUsage()).thenReturn(tokenUsage);
        listener.onResponse(responseContext);
        verify(recorder).record(eq(modelInfo), any(), eq(10), eq(20), eq(30), isNull(), eq(0), eq(false));
    }

    /**
     * 验证onError凭attributes上报失败span，超时异常归类为TIMEOUT且token为空
     */
    @Test
    void shouldRecordErrorSpanOnError() {
        TraceLogUtil.generateTrackId("listenerTrace3");
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelTraceRecorder traceRecorder = mock(ModelTraceRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo, traceRecorder);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        ModelRetryContext retryContext = ModelRetryContext.current();
        retryContext.incrementRetryCount();
        ModelRetryContext.unbind(retryContext);
        ChatModelErrorContext errorContext = mock(ChatModelErrorContext.class);
        SocketTimeoutException timeoutError = new SocketTimeoutException("read timed out");
        when(errorContext.attributes()).thenReturn(attributes);
        when(errorContext.error()).thenReturn(timeoutError);
        listener.onError(errorContext);
        verify(traceRecorder).recordModelSpan(any(TraceSpanState.class), eq(modelInfo), anyLong(),
                isNull(), isNull(), eq(1), eq(false), eq("TIMEOUT"));
    }

    /**
     * 验证未挂载链路采集器时用量上报不受影响，onError静默跳过不抛异常
     */
    @Test
    void shouldKeepUsageWhenTraceDisabled() {
        TraceLogUtil.generateTrackId("listenerTrace4");
        ModelUsageRecorder recorder = mock(ModelUsageRecorder.class);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        ModelUsageChatListener listener = new ModelUsageChatListener(recorder, modelInfo);
        Map<Object, Object> attributes = new HashMap<>();
        ChatModelRequestContext requestContext = mock(ChatModelRequestContext.class);
        when(requestContext.attributes()).thenReturn(attributes);
        listener.onRequest(requestContext);
        ModelRetryContext retryContext = ModelRetryContext.current();
        ModelRetryContext.unbind(retryContext);
        ChatModelResponseContext responseContext = mock(ChatModelResponseContext.class);
        ChatResponse chatResponse = mock(ChatResponse.class);
        when(responseContext.attributes()).thenReturn(attributes);
        when(responseContext.chatResponse()).thenReturn(chatResponse);
        when(chatResponse.tokenUsage()).thenReturn(null);
        listener.onResponse(responseContext);
        verify(recorder).record(eq(modelInfo), any(), isNull(), isNull(), isNull(), isNull(), eq(0), eq(false));
        ChatModelErrorContext errorContext = mock(ChatModelErrorContext.class);
        when(errorContext.attributes()).thenReturn(attributes);
        assertDoesNotThrow(() -> listener.onError(errorContext));
    }
}