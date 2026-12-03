package com.lumkon.test.chat;

import com.lumkon.chat.service.IChatSpaceService;
import com.lumkon.chat.service.UserChannelRel;
import com.lumkon.chat.service.impl.ChatMsgServiceImpl;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.chat.entity.ChatMsg;
import com.lumkon.common.bean.chat.query.ChatMsgQuery;
import com.lumkon.common.bean.chat.result.ChatMsgResult;
import com.lumkon.common.bean.chat.result.ChatSpaceResult;
import com.lumkon.common.bean.chat.vo.ChatMsgVO;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ModelErrorTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.dao.chat.ChatMsgAttDao;
import com.lumkon.dao.chat.ChatMsgDao;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.llm.agent.IAgent;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.agent.guard.AgentToolLimitException;
import com.lumkon.llm.model.error.ModelInvocationException;
import com.lumkon.llm.model.error.ModelTimeoutException;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.llm.tools.KnowledgeSearchTool;
import com.lumkon.llm.tools.WorkflowExecutionRegistry;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.service.TokenStream;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-17 11:00:00
 * 聊天模型错误提示与链路追踪测试
 */
public class ChatMsgServiceImplTest {
    private static final String DEFAULT_MESSAGE = "抱歉，当前Agent对话异常！";

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证六类已知模型错误即使被外层异常包装也返回各自差异化中文提示
     */
    @Test
    void shouldResolveKnownErrorMessages() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        for (ModelErrorTypeEnum errorType : ModelErrorTypeEnum.values()) {
            if (errorType == ModelErrorTypeEnum.UNKNOWN) {
                continue;
            }
            ModelInvocationException error = new ModelInvocationException(
                    errorType, null, "technical error", null, errorType.getUserMessage());
            RuntimeException nestedError = new RuntimeException(error);
            String message = ReflectionTestUtils.invokeMethod(
                    service, "buildChatErrorMessage", nestedError, DEFAULT_MESSAGE);
            assertEquals(errorType.getUserMessage(), message);
        }
    }

    /**
     * 验证UNKNOWN、普通本地异常和空异常仍保留原Agent默认提示，不误报为供应商错误
     */
    @Test
    void shouldKeepDefaultMessageForUnknownError() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ModelInvocationException unknownError = new ModelInvocationException(ModelErrorTypeEnum.UNKNOWN,
                null, "technical error", null, ModelErrorTypeEnum.UNKNOWN.getUserMessage());
        String unknownMessage = ReflectionTestUtils.invokeMethod(
                service, "buildChatErrorMessage", unknownError, DEFAULT_MESSAGE);
        assertEquals(DEFAULT_MESSAGE, unknownMessage);
        RuntimeException error = new RuntimeException("local error");
        String localMessage = ReflectionTestUtils.invokeMethod(
                service, "buildChatErrorMessage", error, DEFAULT_MESSAGE);
        assertEquals(DEFAULT_MESSAGE, localMessage);
        String nullMessage = ReflectionTestUtils.invokeMethod(
                service, "buildChatErrorMessage", null, DEFAULT_MESSAGE);
        assertEquals(DEFAULT_MESSAGE, nullMessage);
    }

    /**
     * 验证流式空闲超时继续使用带实际秒数的动态提示，不被通用超时文案覆盖
     */
    @Test
    void shouldKeepDynamicTimeoutMessage() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ModelTimeoutException error = new ModelTimeoutException(1L, 60000L);
        String message = ReflectionTestUtils.invokeMethod(
                service, "buildChatErrorMessage", error, DEFAULT_MESSAGE);
        assertTrue(message.contains("60 秒"));
    }

    /**
     * 验证Agent构建阶段发生限流异常时不向WebSocket容器抛出，只落库和推送一次繁忙提示并清理引用
     */
    @Test
    void shouldHandleAgentBuildError() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgVO chatMsgVO = this.createChatMsgVO();
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(30L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ModelInvocationException error = new ModelInvocationException(ModelErrorTypeEnum.RATE_LIMIT,
                429, "limited", null, ModelErrorTypeEnum.RATE_LIMIT.getUserMessage());
        when(agentFactory.buildForRequest(any(), any())).thenThrow(error);
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        assertDoesNotThrow(() -> service.createAgentChatMsg(chatMsgVO, List.of(webSocketSession)));
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        assertEquals(ModelErrorTypeEnum.RATE_LIMIT.getUserMessage(), messageCaptor.getValue().getMessage());
        assertEquals(ModelErrorTypeEnum.RATE_LIMIT.name(), messageCaptor.getValue().getErrorType());
        verify(knowledgeSearchTool).clearReferences(10L);
        verify(basicRemote).sendText(anyString());
    }

    /**
     * 验证普通模型构建阶段发生认证异常时不进入流式调用，只落库和推送一次认证提示且不清理Agent引用
     */
    @Test
    void shouldHandleModelBuildError() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ModelFactory modelFactory = mock(ModelFactory.class);
        ModelDao modelDao = mock(ModelDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ChatMsgVO chatMsgVO = this.createChatMsgVO();
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(30L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(30L);
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        ModelInvocationException error = new ModelInvocationException(ModelErrorTypeEnum.AUTH,
                401, "unauthorized", null, ModelErrorTypeEnum.AUTH.getUserMessage());
        when(modelFactory.getStreamingChatModel(30L)).thenThrow(error);
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        assertDoesNotThrow(() -> service.createModelChatMsg(chatMsgVO, List.of(webSocketSession)));
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        assertEquals(ModelErrorTypeEnum.AUTH.getUserMessage(), messageCaptor.getValue().getMessage());
        assertEquals(ModelErrorTypeEnum.AUTH.name(), messageCaptor.getValue().getErrorType());
        verify(knowledgeSearchTool, never()).clearReferences(any());
        verify(basicRemote).sendText(anyString());
    }

    /**
     * 验证流式对话发起时重置一次轮次计数，完成回调触发后再重置一次并落库完整消息
     */
    @Test
    void shouldResetGuardOnTurnStartAndComplete() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        AgentToolGuard agentToolGuard = mock(AgentToolGuard.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", agentToolGuard);
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgVO chatMsgVO = this.createChatMsgVO();
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(30L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = mock(TokenStream.class);
        when(agent.streamChat(any(), anyString())).thenReturn(tokenStream);
        when(tokenStream.beforeToolExecution(any())).thenReturn(tokenStream);
        when(tokenStream.onToolExecuted(any())).thenReturn(tokenStream);
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onError(any())).thenReturn(tokenStream);
        AtomicReference<Consumer<ChatResponse>> completeRef = new AtomicReference<>();
        when(tokenStream.onCompleteResponse(any())).thenAnswer(invocation -> {
            Consumer<ChatResponse> consumer = invocation.getArgument(0);
            completeRef.set(consumer);
            return tokenStream;
        });
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        service.createAgentChatMsg(chatMsgVO, List.of(webSocketSession));
        verify(agentToolGuard).reset(10L);
        Consumer<ChatResponse> completeConsumer = completeRef.get();
        completeConsumer.accept(null);
        verify(agentToolGuard, times(2)).reset(10L);
        verify(chatMsgDao).insertDB(any(ChatMsg.class));
    }

    /**
     * 验证流式回调收到工具超限异常时落库并推送一次中文超限提示，终态重置轮次计数
     */
    @Test
    void shouldPushChineseMessageAndResetGuardOnLimitError() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        AgentToolGuard agentToolGuard = mock(AgentToolGuard.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", agentToolGuard);
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgVO chatMsgVO = this.createChatMsgVO();
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(30L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = mock(TokenStream.class);
        when(agent.streamChat(any(), anyString())).thenReturn(tokenStream);
        when(tokenStream.beforeToolExecution(any())).thenReturn(tokenStream);
        when(tokenStream.onToolExecuted(any())).thenReturn(tokenStream);
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onCompleteResponse(any())).thenReturn(tokenStream);
        AtomicReference<Consumer<Throwable>> errorRef = new AtomicReference<>();
        when(tokenStream.onError(any())).thenAnswer(invocation -> {
            Consumer<Throwable> consumer = invocation.getArgument(0);
            errorRef.set(consumer);
            return tokenStream;
        });
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        service.createAgentChatMsg(chatMsgVO, List.of(webSocketSession));
        Consumer<Throwable> errorConsumer = errorRef.get();
        AgentToolLimitException limitException = AgentToolLimitException.totalLimit(20);
        errorConsumer.accept(limitException);
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        assertEquals("工具调用已达上限，本次回答已终止", messageCaptor.getValue().getMessage());
        verify(agentToolGuard, times(2)).reset(10L);
        verify(basicRemote).sendText(anyString());
    }

    /**
     * 验证Agent对话回复消息携带链路追踪id且与发起流式调用时的追踪id一致，方法结束后MDC追踪id已清理
     */
    @Test
    void shouldSetTraceIdAndClearMdcForAgentChat() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgVO chatMsgVO = this.createChatMsgVO();
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(30L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = mock(TokenStream.class);
        AtomicReference<String> streamTrackId = new AtomicReference<>();
        when(agent.streamChat(any(), anyString())).thenAnswer(invocation -> {
            streamTrackId.set(TraceLogUtil.getTrackId());
            return tokenStream;
        });
        when(tokenStream.beforeToolExecution(any())).thenReturn(tokenStream);
        when(tokenStream.onToolExecuted(any())).thenReturn(tokenStream);
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onError(any())).thenReturn(tokenStream);
        AtomicReference<Consumer<ChatResponse>> completeRef = new AtomicReference<>();
        when(tokenStream.onCompleteResponse(any())).thenAnswer(invocation -> {
            Consumer<ChatResponse> consumer = invocation.getArgument(0);
            completeRef.set(consumer);
            return tokenStream;
        });
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        service.createAgentChatMsg(chatMsgVO, List.of(webSocketSession));
        assertNull(TraceLogUtil.getTrackId());
        Consumer<ChatResponse> completeConsumer = completeRef.get();
        completeConsumer.accept(null);
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        ChatMsg savedMsg = messageCaptor.getValue();
        assertNotNull(savedMsg.getTraceId());
        assertEquals(streamTrackId.get(), savedMsg.getTraceId());
    }

    /**
     * 验证普通模型对话回复消息携带链路追踪id且与发起流式调用时的追踪id一致，方法结束后MDC追踪id已清理
     */
    @Test
    void shouldSetTraceIdAndClearMdcForModelChat() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ModelFactory modelFactory = mock(ModelFactory.class);
        ModelDao modelDao = mock(ModelDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ChatMsgVO chatMsgVO = this.createChatMsgVO();
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(30L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(30L);
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        StreamingChatModel delegate = mock(StreamingChatModel.class);
        when(modelFactory.getStreamingChatModel(30L)).thenReturn(delegate);
        AtomicReference<String> streamTrackId = new AtomicReference<>();
        doAnswer(invocation -> {
            streamTrackId.set(TraceLogUtil.getTrackId());
            StreamingChatResponseHandler handler = invocation.getArgument(1);
            handler.onCompleteResponse(null);
            return null;
        }).when(delegate).chat(any(ChatRequest.class), any(StreamingChatResponseHandler.class));
        when(chatMsgDao.queryChatMsgList(any())).thenReturn(new ArrayList<>());
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        service.createModelChatMsg(chatMsgVO, List.of(webSocketSession));
        assertNull(TraceLogUtil.getTrackId());
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        ChatMsg savedMsg = messageCaptor.getValue();
        assertNotNull(savedMsg.getTraceId());
        assertEquals(streamTrackId.get(), savedMsg.getTraceId());
    }

    /**
     * 验证未登录、参数缺失、消息不存在或已逻辑删除时重试被拒绝，不触发失败行更新
     */
    @Test
    void shouldRejectRetryWhenMsgInvalid() {
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setId(500L);
        ResultData<Void> notLogin = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.NOT_LOGIN.getValue(), notLogin.getCode());
        SessionHolder.setCurrentUserId(20L);
        ResultData<Void> nullParam = service.retryChatMsg(null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), nullParam.getCode());
        ChatMsgVO emptyVO = new ChatMsgVO();
        ResultData<Void> nullId = service.retryChatMsg(emptyVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), nullId.getCode());
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(null);
        ResultData<Void> notExist = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_EXIST.getValue(), notExist.getCode());
        ChatMsgResult deletedMsg = this.createFailedMsg("SERVER");
        deletedMsg.setDeleteFlag(DeleteFlagEnum.DELETED.getValue());
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(deletedMsg);
        ResultData<Void> deleted = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_EXIST.getValue(), deleted.getCode());
        verify(chatMsgDao, never()).updateRetryResultDB(any(ChatMsg.class));
    }

    /**
     * 验证非消息接收方重试返回无权限，重试自己发送的消息返回不支持重试
     */
    @Test
    void shouldRejectRetryWhenNotReceiverOrOwnMsg() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        ChatMsgResult otherReceiver = this.createFailedMsg("SERVER");
        otherReceiver.setReceiverId(99L);
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(otherReceiver);
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setId(500L);
        ResultData<Void> noPermission = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue(), noPermission.getCode());
        ChatMsgResult ownMsg = this.createFailedMsg("SERVER");
        ownMsg.setSenderId(20L);
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(ownMsg);
        ResultData<Void> ownRetry = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), ownRetry.getCode());
        verify(chatMsgDao, never()).updateRetryResultDB(any(ChatMsg.class));
    }

    /**
     * 验证错误分类为空、AUTH、UNKNOWN或未知分类名时重试均被拒绝，可重试判定只依赖枚举
     */
    @Test
    void shouldRejectRetryWhenErrorNotRetryable() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setId(500L);
        List<String> rejectTypes = new ArrayList<>();
        rejectTypes.add(null);
        rejectTypes.add("AUTH");
        rejectTypes.add("UNKNOWN");
        rejectTypes.add("FOO");
        for (String errorType : rejectTypes) {
            ChatMsgResult failedMsg = this.createFailedMsg(errorType);
            when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
            ResultData<Void> result = service.retryChatMsg(retryVO);
            assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), result.getCode());
        }
        verify(chatMsgDao, never()).updateRetryResultDB(any(ChatMsg.class));
    }

    /**
     * 验证失败行之前找不到本人提问或提问内容为空时重试被拒绝
     */
    @Test
    void shouldRejectRetryWhenQuestionMissing() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        ChatMsgResult failedMsg = this.createFailedMsg("SERVER");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(new ArrayList<>());
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setId(500L);
        ResultData<Void> missing = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), missing.getCode());
        ChatMsgResult blankQuestion = this.createQuestionMsg();
        blankQuestion.setMessage(" ");
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(blankQuestion));
        ResultData<Void> blank = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), blank.getCode());
        verify(chatMsgDao, never()).updateRetryResultDB(any(ChatMsg.class));
    }

    /**
     * 验证回复对象已删除或不是智能体与模型时重试被拒绝
     */
    @Test
    void shouldRejectRetryWhenReceiverObjectInvalid() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        ChatMsgResult failedMsg = this.createFailedMsg("SERVER");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(questionMsg));
        when(agentDao.queryAgent(any())).thenReturn(null);
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setId(500L);
        ResultData<Void> agentDeleted = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), agentDeleted.getCode());
        failedMsg.setSenderId(115L);
        when(modelDao.queryModel(any())).thenReturn(null);
        ResultData<Void> modelDeleted = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), modelDeleted.getCode());
        failedMsg.setSenderId(101L);
        ResultData<Void> userSender = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE.getValue(), userSender.getCode());
        verify(chatMsgDao, never()).updateRetryResultDB(any(ChatMsg.class));
    }

    /**
     * 验证重试发起时用户无在线连接返回重试失败，不清空失败行
     */
    @Test
    void shouldRejectRetryWhenOffline() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        ChatMsgResult failedMsg = this.createFailedMsg("SERVER");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(questionMsg));
        AgentResult agentResult = new AgentResult();
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setId(500L);
        ResultData<Void> result = service.retryChatMsg(retryVO);
        assertEquals(ErrorCodeEnum.CHAT_MSG_RETRY_FAIL.getValue(), result.getCode());
        verify(chatMsgDao, never()).updateRetryResultDB(any(ChatMsg.class));
    }

    /**
     * 验证清空失败行落库失败时返回重试失败，不进入流式重发
     */
    @Test
    void shouldRejectRetryWhenClearFail() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatMsgServiceImpl service = this.createRetryService(chatMsgDao, agentDao, modelDao);
        AgentFactory agentFactory = mock(AgentFactory.class);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ChatMsgResult failedMsg = this.createFailedMsg("SERVER");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(questionMsg));
        AgentResult agentResult = new AgentResult();
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        when(chatMsgDao.updateRetryResultDB(any(ChatMsg.class))).thenReturn(0);
        Session webSocketSession = mock(Session.class);
        UserChannelRel.put(20L, webSocketSession);
        try {
            ChatMsgVO retryVO = new ChatMsgVO();
            retryVO.setId(500L);
            ResultData<Void> result = service.retryChatMsg(retryVO);
            assertEquals(ErrorCodeEnum.CHAT_MSG_RETRY_FAIL.getValue(), result.getCode());
            verify(agentFactory, never()).buildForRequest(any(), any());
        } finally {
            UserChannelRel.removeBySession(webSocketSession);
        }
    }

    /**
     * 验证Agent失败消息重试全链路：发起即清空失败行兼作并发守护，回滚失败轮次记忆，复用原问题流式重发，
     * 流式帧不带消息id保持分片语义，完成终态原地更新失败行且不再新增落库
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldRetryAgentMsgInPlace() throws Exception {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ChatMsgResult failedMsg = this.createFailedMsg("SERVER");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(questionMsg));
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(113L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        when(chatMsgDao.updateRetryResultDB(any(ChatMsg.class))).thenReturn(1);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = mock(TokenStream.class);
        when(agent.streamChat(any(), anyString())).thenReturn(tokenStream);
        when(tokenStream.beforeToolExecution(any())).thenReturn(tokenStream);
        when(tokenStream.onToolExecuted(any())).thenReturn(tokenStream);
        when(tokenStream.onError(any())).thenReturn(tokenStream);
        AtomicReference<Consumer<String>> partialRef = new AtomicReference<>();
        when(tokenStream.onPartialResponse(any())).thenAnswer(invocation -> {
            Consumer<String> consumer = invocation.getArgument(0);
            partialRef.set(consumer);
            return tokenStream;
        });
        AtomicReference<Consumer<ChatResponse>> completeRef = new AtomicReference<>();
        when(tokenStream.onCompleteResponse(any())).thenAnswer(invocation -> {
            Consumer<ChatResponse> consumer = invocation.getArgument(0);
            completeRef.set(consumer);
            return tokenStream;
        });
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        UserChannelRel.put(20L, webSocketSession);
        try {
            ChatMsgVO retryVO = new ChatMsgVO();
            retryVO.setId(500L);
            ResultData<Void> result = service.retryChatMsg(retryVO);
            assertEquals(ResultData.OK, result.getCode());
            ArgumentCaptor<ChatMsg> clearCaptor = ArgumentCaptor.forClass(ChatMsg.class);
            verify(chatMsgDao).updateRetryResultDB(clearCaptor.capture());
            ChatMsg clearMsg = clearCaptor.getValue();
            assertEquals(500L, clearMsg.getId());
            assertEquals("", clearMsg.getMessage());
            assertNull(clearMsg.getErrorType());
            assertNull(clearMsg.getTraceId());
            verify(agentFactory).rollbackFailedTurn(10L, "test question");
            verify(agent).streamChat(10L, "test question");
            Consumer<String> partialConsumer = partialRef.get();
            partialConsumer.accept("retry answer");
            ArgumentCaptor<String> frameCaptor = ArgumentCaptor.forClass(String.class);
            verify(basicRemote).sendText(frameCaptor.capture());
            Map<String, Object> frameMap = JsonUtil.toMap(frameCaptor.getValue());
            Map<String, Object> msgMap = (Map<String, Object>) frameMap.get("chatMsg");
            assertNull(msgMap.get("id"));
            Consumer<ChatResponse> completeConsumer = completeRef.get();
            completeConsumer.accept(null);
            ArgumentCaptor<ChatMsg> savedCaptor = ArgumentCaptor.forClass(ChatMsg.class);
            verify(chatMsgDao, times(2)).updateRetryResultDB(savedCaptor.capture());
            ChatMsg savedMsg = savedCaptor.getAllValues().get(1);
            assertEquals(500L, savedMsg.getId());
            assertEquals("retry answer", savedMsg.getMessage());
            assertNull(savedMsg.getErrorType());
            assertNotNull(savedMsg.getTraceId());
            verify(chatMsgDao, never()).insertDB(any(ChatMsg.class));
        } finally {
            UserChannelRel.removeBySession(webSocketSession);
        }
    }

    /**
     * 验证Agent重试再次失败时终态原地更新失败行并带上新的错误分类，不新增落库
     */
    @Test
    void shouldMarkErrorTypeWhenRetryFailsAgain() throws Exception {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ChatMsgResult failedMsg = this.createFailedMsg("SERVER");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(questionMsg));
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(113L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        when(chatMsgDao.updateRetryResultDB(any(ChatMsg.class))).thenReturn(1);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = mock(TokenStream.class);
        when(agent.streamChat(any(), anyString())).thenReturn(tokenStream);
        when(tokenStream.beforeToolExecution(any())).thenReturn(tokenStream);
        when(tokenStream.onToolExecuted(any())).thenReturn(tokenStream);
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onCompleteResponse(any())).thenReturn(tokenStream);
        AtomicReference<Consumer<Throwable>> errorRef = new AtomicReference<>();
        when(tokenStream.onError(any())).thenAnswer(invocation -> {
            Consumer<Throwable> consumer = invocation.getArgument(0);
            errorRef.set(consumer);
            return tokenStream;
        });
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        UserChannelRel.put(20L, webSocketSession);
        try {
            ChatMsgVO retryVO = new ChatMsgVO();
            retryVO.setId(500L);
            ResultData<Void> result = service.retryChatMsg(retryVO);
            assertEquals(ResultData.OK, result.getCode());
            Consumer<Throwable> errorConsumer = errorRef.get();
            ModelInvocationException error = new ModelInvocationException(ModelErrorTypeEnum.TIMEOUT,
                    null, "timeout", null, ModelErrorTypeEnum.TIMEOUT.getUserMessage());
            errorConsumer.accept(error);
            ArgumentCaptor<ChatMsg> savedCaptor = ArgumentCaptor.forClass(ChatMsg.class);
            verify(chatMsgDao, times(2)).updateRetryResultDB(savedCaptor.capture());
            ChatMsg savedMsg = savedCaptor.getAllValues().get(1);
            assertEquals(500L, savedMsg.getId());
            assertEquals(ModelErrorTypeEnum.TIMEOUT.name(), savedMsg.getErrorType());
            assertEquals(ModelErrorTypeEnum.TIMEOUT.getUserMessage(), savedMsg.getMessage());
            verify(chatMsgDao, never()).insertDB(any(ChatMsg.class));
        } finally {
            UserChannelRel.removeBySession(webSocketSession);
        }
    }

    /**
     * 验证模型失败消息重试时上下文剔除失败回复与原问题行，错误文案不进入上下文且问题仅出现一次，终态原地更新失败行
     */
    @Test
    void shouldExcludeFailedAndQuestionRowsOnModelRetry() throws Exception {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ModelFactory modelFactory = mock(ModelFactory.class);
        ModelDao modelDao = mock(ModelDao.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ChatMsgResult failedMsg = this.createFailedMsg("NETWORK");
        failedMsg.setSenderId(115L);
        failedMsg.setMessage("模型服务连接失败，请检查网络后重试");
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        questionMsg.setReceiverId(115L);
        ChatMsgResult oldQuestion = new ChatMsgResult();
        oldQuestion.setId(497L);
        oldQuestion.setSenderId(20L);
        oldQuestion.setMessage("old question");
        ChatMsgResult oldAnswer = new ChatMsgResult();
        oldAnswer.setId(498L);
        oldAnswer.setSenderId(115L);
        oldAnswer.setMessage("old answer");
        List<ChatMsgResult> historyList = List.of(oldQuestion, oldAnswer, questionMsg, failedMsg);
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenAnswer(invocation -> {
            ChatMsgQuery query = invocation.getArgument(0);
            if (query.getBeforeId() != null) {
                return List.of(questionMsg);
            }
            return historyList;
        });
        ModelResult modelResult = new ModelResult();
        modelResult.setId(115L);
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(115L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        when(chatMsgDao.updateRetryResultDB(any(ChatMsg.class))).thenReturn(1);
        StreamingChatModel delegate = mock(StreamingChatModel.class);
        when(modelFactory.getStreamingChatModel(115L)).thenReturn(delegate);
        AtomicReference<ChatRequest> requestRef = new AtomicReference<>();
        doAnswer(invocation -> {
            ChatRequest chatRequest = invocation.getArgument(0);
            requestRef.set(chatRequest);
            StreamingChatResponseHandler handler = invocation.getArgument(1);
            handler.onCompleteResponse(null);
            return null;
        }).when(delegate).chat(any(ChatRequest.class), any(StreamingChatResponseHandler.class));
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        UserChannelRel.put(20L, webSocketSession);
        try {
            ChatMsgVO retryVO = new ChatMsgVO();
            retryVO.setId(500L);
            ResultData<Void> result = service.retryChatMsg(retryVO);
            assertEquals(ResultData.OK, result.getCode());
            ChatRequest chatRequest = requestRef.get();
            List<ChatMessage> contextMessages = chatRequest.messages();
            assertEquals(3, contextMessages.size());
            assertEquals(UserMessage.from("old question"), contextMessages.get(0));
            assertEquals(AiMessage.from("old answer"), contextMessages.get(1));
            assertEquals(UserMessage.from("test question"), contextMessages.get(2));
            ArgumentCaptor<ChatMsg> savedCaptor = ArgumentCaptor.forClass(ChatMsg.class);
            verify(chatMsgDao, times(2)).updateRetryResultDB(savedCaptor.capture());
            ChatMsg savedMsg = savedCaptor.getAllValues().get(1);
            assertEquals(500L, savedMsg.getId());
            assertNull(savedMsg.getErrorType());
            verify(chatMsgDao, never()).insertDB(any(ChatMsg.class));
        } finally {
            UserChannelRel.removeBySession(webSocketSession);
        }
    }

    /**
     * 构造构建异常测试消息
     * @return 聊天消息参数
     */
    private ChatMsgVO createChatMsgVO() {
        ChatMsgVO chatMsgVO = new ChatMsgVO();
        chatMsgVO.setSpaceId(10L);
        chatMsgVO.setSenderId(20L);
        chatMsgVO.setReceiverId(30L);
        chatMsgVO.setMessage("test question");
        return chatMsgVO;
    }

    /**
     * 构造重试守护测试服务
     * @param chatMsgDao 消息DAO
     * @param agentDao 智能体DAO
     * @param modelDao 模型DAO
     * @return 服务实例
     */
    private ChatMsgServiceImpl createRetryService(ChatMsgDao chatMsgDao, AgentDao agentDao, ModelDao modelDao) {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        return service;
    }

    /**
     * 构造重试测试的失败消息，发送方为智能体
     * @param errorType 错误分类名
     * @return 失败消息
     */
    private ChatMsgResult createFailedMsg(String errorType) {
        ChatMsgResult failedMsg = new ChatMsgResult();
        failedMsg.setId(500L);
        failedMsg.setSpaceId(10L);
        failedMsg.setSenderId(113L);
        failedMsg.setReceiverId(20L);
        failedMsg.setMessage("模型服务暂时异常，请稍后重试");
        failedMsg.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        failedMsg.setErrorType(errorType);
        return failedMsg;
    }

    /**
     * 构造重试测试的原问题消息
     * @return 原问题消息
     */
    private ChatMsgResult createQuestionMsg() {
        ChatMsgResult questionMsg = new ChatMsgResult();
        questionMsg.setId(499L);
        questionMsg.setSpaceId(10L);
        questionMsg.setSenderId(20L);
        questionMsg.setReceiverId(113L);
        questionMsg.setMessage("test question");
        return questionMsg;
    }
}
