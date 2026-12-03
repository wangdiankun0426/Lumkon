package com.lumkon.test.chat;

import com.lumkon.chat.service.IChatMsgService;
import com.lumkon.chat.service.IChatSpaceService;
import com.lumkon.chat.service.UserChannelRel;
import com.lumkon.chat.service.impl.ChatMsgServiceImpl;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.chat.entity.ChatMsg;
import com.lumkon.common.bean.chat.entity.ChatMsgAtt;
import com.lumkon.common.bean.chat.query.ChatMsgAttQuery;
import com.lumkon.common.bean.chat.query.ChatMsgQuery;
import com.lumkon.common.bean.chat.result.ChatMsgAttResult;
import com.lumkon.common.bean.chat.result.ChatMsgResult;
import com.lumkon.common.bean.chat.result.ChatSpaceResult;
import com.lumkon.common.bean.chat.vo.ChatMsgVO;
import com.lumkon.common.bean.chat.vo.DataContentVO;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ChatMsgAttTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.utils.SpringUtil;
import com.lumkon.dao.chat.ChatMsgAttDao;
import com.lumkon.dao.chat.ChatMsgDao;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.llm.agent.IAgent;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.image.ChatImageLoader;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.llm.tools.KnowledgeSearchTool;
import com.lumkon.llm.tools.WorkflowExecutionRegistry;
import com.lumkon.web.ws.ChatWebSocketEndpoint;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.service.TokenStream;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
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
 * 聊天图片消息落库、视觉守护、多模态上下文与重试回查测试
 */
public class ChatMsgImageTest {

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
        SpringUtil springUtil = new SpringUtil();
        springUtil.setApplicationContext(null);
    }

    /**
     * 验证带图片的消息创建成功后按USER_IMAGE类型批量落附件行，objId与消息id正确关联；
     * 图片校验失败时错误码原样传播且不落消息
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldSaveUserImageAttOnCreate() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ChatImageLoader chatImageLoader = mock(ChatImageLoader.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ReflectionTestUtils.setField(service, "chatImageLoader", chatImageLoader);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ChatMsgVO chatMsgVO = this.createImageVo(113L);
        List<Long> imageIds = List.of(701L, 702L);
        chatMsgVO.setImageIds(imageIds);
        ChatSpaceResult participant = this.createParticipant(113L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        ResultData<Void> validateOk = new ResultData<>();
        validateOk.setCode(ResultData.OK);
        when(chatImageLoader.validateImages(imageIds, 20L)).thenReturn(validateOk);
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenAnswer(invocation -> {
            ChatMsg chatMsg = invocation.getArgument(0);
            chatMsg.setId(499L);
            return 1;
        });
        ResultData<ChatMsg> result = service.createChatMsg(chatMsgVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<List<ChatMsgAtt>> attCaptor = ArgumentCaptor.forClass(List.class);
        verify(chatMsgAttDao).batchInsert(attCaptor.capture());
        List<ChatMsgAtt> attList = attCaptor.getValue();
        assertEquals(2, attList.size());
        ChatMsgAtt first = attList.get(0);
        assertEquals(499L, first.getMsgId());
        assertEquals(ChatMsgAttTypeEnum.USER_IMAGE.getValue(), first.getMsgAttType());
        assertEquals(701L, first.getObjId());
        assertEquals(702L, attList.get(1).getObjId());
        ResultData<Void> validateFail = new ResultData<>();
        validateFail.setErrorCode(ErrorCodeEnum.CHAT_IMAGE_OVER_LIMIT);
        when(chatImageLoader.validateImages(imageIds, 20L)).thenReturn(validateFail);
        ResultData<ChatMsg> rejected = service.createChatMsg(chatMsgVO);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_OVER_LIMIT.getValue(), rejected.getCode());
        verify(chatMsgDao).insertDB(any(ChatMsg.class));
    }

    /**
     * 验证智能体绑定模型不支持图片输入时按INVALID分类落库错误行并推送中文提示，不进入Agent构建与图片加载
     */
    @Test
    void shouldRejectAgentImageWhenVisionUnsupported() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatImageLoader chatImageLoader = mock(ChatImageLoader.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "chatImageLoader", chatImageLoader);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgVO chatMsgVO = this.createImageVo(113L);
        ChatSpaceResult participant = this.createParticipant(113L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ModelResult modelResult = new ModelResult();
        modelResult.setSupportVision(StatusEnum.ABNORMAL.getValue());
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = this.createWsSession();
        service.createAgentChatMsg(chatMsgVO, List.of(webSocketSession));
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        ChatMsg savedMsg = messageCaptor.getValue();
        assertEquals("当前智能体绑定的模型不支持图片输入", savedMsg.getMessage());
        assertEquals("INVALID", savedMsg.getErrorType());
        verify(agentFactory, never()).buildForRequest(any(), any());
        verify(chatImageLoader, never()).loadImageContents(anyList(), any());
    }

    /**
     * 验证智能体模型支持视觉时图片加载成功走多模态流式接口，文本与图片组装为内容列表，不再走纯文本接口
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldStreamContentsWhenAgentVisionSupported() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatImageLoader chatImageLoader = mock(ChatImageLoader.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "chatImageLoader", chatImageLoader);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgVO chatMsgVO = this.createImageVo(113L);
        ChatSpaceResult participant = this.createParticipant(113L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ModelResult modelResult = new ModelResult();
        modelResult.setSupportVision(StatusEnum.NORMAL.getValue());
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        ImageContent imageContent = ImageContent.from("aGVsbG8=", "image/png");
        ResultData<List<ImageContent>> imageData = this.createImageData(imageContent);
        when(chatImageLoader.loadImageContents(List.of(701L), 20L)).thenReturn(imageData);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = this.createTokenStream();
        when(agent.streamChatWithContents(any(), anyString(), anyList())).thenReturn(tokenStream);
        Session webSocketSession = this.createWsSession();
        service.createAgentChatMsg(chatMsgVO, List.of(webSocketSession));
        ArgumentCaptor<List<ImageContent>> imagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(agent).streamChatWithContents(eq(10L), eq("test question"), imagesCaptor.capture());
        List<ImageContent> images = imagesCaptor.getValue();
        assertEquals(1, images.size());
        assertInstanceOf(ImageContent.class, images.get(0));
        verify(agent, never()).streamChat(any(), anyString());
    }

    /**
     * 验证模型直聊未勾选视觉能力时按INVALID分类落库错误行并推送中文提示，不进入流式模型构建
     */
    @Test
    void shouldRejectModelImageWhenVisionUnsupported() throws Exception {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ModelFactory modelFactory = mock(ModelFactory.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatImageLoader chatImageLoader = mock(ChatImageLoader.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "chatImageLoader", chatImageLoader);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ChatMsgVO chatMsgVO = this.createImageVo(115L);
        ChatSpaceResult participant = this.createParticipant(115L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(115L);
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
        Session webSocketSession = this.createWsSession();
        service.createModelChatMsg(chatMsgVO, List.of(webSocketSession));
        ArgumentCaptor<ChatMsg> messageCaptor = ArgumentCaptor.forClass(ChatMsg.class);
        verify(chatMsgDao).insertDB(messageCaptor.capture());
        ChatMsg savedMsg = messageCaptor.getValue();
        assertEquals("当前模型不支持图片输入", savedMsg.getMessage());
        assertEquals("INVALID", savedMsg.getErrorType());
        verify(modelFactory, never()).getStreamingChatModel(any());
    }

    /**
     * 验证模型直聊支持视觉时当前问题组装为文本加图片的多模态用户消息送入模型上下文
     */
    @Test
    void shouldBuildContextWithImageForModelChat() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ModelFactory modelFactory = mock(ModelFactory.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatImageLoader chatImageLoader = mock(ChatImageLoader.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "chatImageLoader", chatImageLoader);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ChatMsgVO chatMsgVO = this.createImageVo(115L);
        ChatSpaceResult participant = this.createParticipant(115L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        ModelResult modelResult = new ModelResult();
        modelResult.setId(115L);
        modelResult.setSupportVision(StatusEnum.NORMAL.getValue());
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        ImageContent imageContent = ImageContent.from("aGVsbG8=", "image/png");
        ResultData<List<ImageContent>> imageData = this.createImageData(imageContent);
        when(chatImageLoader.loadImageContents(List.of(701L), 20L)).thenReturn(imageData);
        when(chatMsgDao.queryChatMsgList(any())).thenReturn(new ArrayList<>());
        when(chatMsgDao.insertDB(any(ChatMsg.class))).thenReturn(1);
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
        Session webSocketSession = this.createWsSession();
        service.createModelChatMsg(chatMsgVO, List.of(webSocketSession));
        ChatRequest chatRequest = requestRef.get();
        List<ChatMessage> messages = chatRequest.messages();
        assertEquals(1, messages.size());
        assertInstanceOf(UserMessage.class, messages.get(0));
        UserMessage userMessage = (UserMessage) messages.get(0);
        List<Content> contents = userMessage.contents();
        assertEquals(2, contents.size());
        assertInstanceOf(TextContent.class, contents.get(0));
        assertInstanceOf(ImageContent.class, contents.get(1));
    }

    /**
     * 验证图片消息重试时服务端从原问题行回查USER_IMAGE附件重建imageIds，走多模态流式重发，前端重试协议零改动
     */
    @Test
    @SuppressWarnings("unchecked")
    void shouldRequeryImageIdsOnRetry() {
        SessionHolder.setCurrentUserId(20L);
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgDao chatMsgDao = mock(ChatMsgDao.class);
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        AgentFactory agentFactory = mock(AgentFactory.class);
        AgentDao agentDao = mock(AgentDao.class);
        ModelDao modelDao = mock(ModelDao.class);
        ChatImageLoader chatImageLoader = mock(ChatImageLoader.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        IChatSpaceService chatSpaceService = mock(IChatSpaceService.class);
        ReflectionTestUtils.setField(service, "chatMsgDao", chatMsgDao);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ReflectionTestUtils.setField(service, "agentFactory", agentFactory);
        ReflectionTestUtils.setField(service, "agentDao", agentDao);
        ReflectionTestUtils.setField(service, "modelDao", modelDao);
        ReflectionTestUtils.setField(service, "chatImageLoader", chatImageLoader);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "chatSpaceService", chatSpaceService);
        ReflectionTestUtils.setField(service, "agentToolGuard", new AgentToolGuard());
        ReflectionTestUtils.setField(service, "workflowExecutionRegistry", new WorkflowExecutionRegistry());
        ChatMsgResult failedMsg = this.createFailedMsg();
        when(chatMsgDao.queryChatMsg(any(ChatMsgQuery.class))).thenReturn(failedMsg);
        ChatMsgResult questionMsg = this.createQuestionMsg();
        when(chatMsgDao.queryChatMsgList(any(ChatMsgQuery.class))).thenReturn(List.of(questionMsg));
        ChatMsgAttResult imageAtt = new ChatMsgAttResult();
        imageAtt.setMsgId(499L);
        imageAtt.setObjId(701L);
        when(chatMsgAttDao.queryChatMsgAttList(any(ChatMsgAttQuery.class))).thenReturn(List.of(imageAtt));
        AgentResult agentResult = new AgentResult();
        agentResult.setChatModelId(40L);
        when(agentDao.queryAgent(any())).thenReturn(agentResult);
        ModelResult modelResult = new ModelResult();
        modelResult.setSupportVision(StatusEnum.NORMAL.getValue());
        when(modelDao.queryModel(any())).thenReturn(modelResult);
        ImageContent imageContent = ImageContent.from("aGVsbG8=", "image/png");
        ResultData<List<ImageContent>> imageData = this.createImageData(imageContent);
        when(chatImageLoader.loadImageContents(List.of(701L), 20L)).thenReturn(imageData);
        ChatSpaceResult participant = this.createParticipant(113L);
        when(chatSpaceService.queryParticipantSpace(10L, 20L)).thenReturn(participant);
        when(chatMsgDao.updateRetryResultDB(any(ChatMsg.class))).thenReturn(1);
        IAgent agent = mock(IAgent.class);
        when(agentFactory.buildForRequest(any(), any())).thenReturn(agent);
        TokenStream tokenStream = this.createTokenStream();
        when(agent.streamChatWithContents(any(), anyString(), anyList())).thenReturn(tokenStream);
        Session webSocketSession = this.createWsSession();
        UserChannelRel.put(20L, webSocketSession);
        try {
            ChatMsgVO retryVO = new ChatMsgVO();
            retryVO.setId(500L);
            ResultData<Void> result = service.retryChatMsg(retryVO);
            assertEquals(ResultData.OK, result.getCode());
            ArgumentCaptor<ChatMsgAttQuery> imageQueryCaptor = ArgumentCaptor.forClass(ChatMsgAttQuery.class);
            verify(chatMsgAttDao).queryChatMsgAttList(imageQueryCaptor.capture());
            ChatMsgAttQuery imageQuery = imageQueryCaptor.getValue();
            assertEquals(499L, imageQuery.getMsgId());
            assertEquals(ChatMsgAttTypeEnum.USER_IMAGE.getValue(), imageQuery.getMsgAttType());
            verify(agentFactory).rollbackFailedTurn(10L, "test question");
            ArgumentCaptor<List<ImageContent>> imagesCaptor = ArgumentCaptor.forClass(List.class);
            verify(agent).streamChatWithContents(eq(10L), eq("test question"), imagesCaptor.capture());
            assertEquals(1, imagesCaptor.getValue().size());
            verify(agent, never()).streamChat(any(), anyString());
        } finally {
            UserChannelRel.removeBySession(webSocketSession);
        }
    }

    /**
     * 验证历史列表补充时按USER_IMAGE类型批量回查附件并挂到对应消息的images字段，RAG参考不受影响
     */
    @Test
    void shouldSupplyImagesInList() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ChatMsgResult item = new ChatMsgResult();
        item.setId(499L);
        item.setSenderId(20L);
        item.setReceiverId(20L);
        List<ChatMsgResult> list = new ArrayList<>();
        list.add(item);
        ChatMsgAttResult imageAtt = new ChatMsgAttResult();
        imageAtt.setMsgId(499L);
        imageAtt.setObjId(701L);
        when(chatMsgAttDao.queryChatMsgAttList(any(ChatMsgAttQuery.class))).thenAnswer(invocation -> {
            ChatMsgAttQuery query = invocation.getArgument(0);
            if (ChatMsgAttTypeEnum.USER_IMAGE.getValue().equals(query.getMsgAttType())) {
                return List.of(imageAtt);
            }
            return new ArrayList<>();
        });
        ReflectionTestUtils.invokeMethod(service, "supplyList", list);
        List<ChatMsgAttResult> images = item.getImages();
        assertEquals(1, images.size());
        assertEquals(701L, images.get(0).getObjId());
        assertNull(item.getReferences());
    }

    /**
     * 验证WS人人聊天帧携带的图片id被忽略，不透传到消息创建参数
     */
    @Test
    void shouldIgnoreImagesForUserReceiver() {
        ApplicationContext applicationContext = mock(ApplicationContext.class);
        SpringUtil springUtil = new SpringUtil();
        springUtil.setApplicationContext(applicationContext);
        IChatMsgService chatMsgService = mock(IChatMsgService.class);
        when(applicationContext.getBean(IChatMsgService.class)).thenReturn(chatMsgService);
        ChatMsg createdMsg = new ChatMsg();
        createdMsg.setId(499L);
        ResultData<ChatMsg> createOk = new ResultData<>();
        createOk.setData(createdMsg);
        createOk.setCode(ResultData.OK);
        when(chatMsgService.createChatMsg(any(ChatMsgVO.class))).thenReturn(createOk);
        ChatWebSocketEndpoint endpoint = new ChatWebSocketEndpoint();
        DataContentVO dataContent = this.createWsDataContent(101L);
        Session session = mock(Session.class);
        ReflectionTestUtils.invokeMethod(endpoint, "handleChatMsg", dataContent, session, 20L);
        ArgumentCaptor<ChatMsgVO> voCaptor = ArgumentCaptor.forClass(ChatMsgVO.class);
        verify(chatMsgService).createChatMsg(voCaptor.capture());
        assertNull(voCaptor.getValue().getImageIds());
    }

    /**
     * 验证WS智能体对话帧携带的图片id透传到消息创建参数并进入Agent回复链路
     */
    @Test
    void shouldPassImagesForAgentReceiver() {
        ApplicationContext applicationContext = mock(ApplicationContext.class);
        SpringUtil springUtil = new SpringUtil();
        springUtil.setApplicationContext(applicationContext);
        IChatMsgService chatMsgService = mock(IChatMsgService.class);
        when(applicationContext.getBean(IChatMsgService.class)).thenReturn(chatMsgService);
        ChatMsg createdMsg = new ChatMsg();
        createdMsg.setId(499L);
        ResultData<ChatMsg> createOk = new ResultData<>();
        createOk.setData(createdMsg);
        createOk.setCode(ResultData.OK);
        when(chatMsgService.createChatMsg(any(ChatMsgVO.class))).thenReturn(createOk);
        ChatWebSocketEndpoint endpoint = new ChatWebSocketEndpoint();
        DataContentVO dataContent = this.createWsDataContent(113L);
        Session session = mock(Session.class);
        Session onlineSession = this.createWsSession();
        UserChannelRel.put(20L, onlineSession);
        try {
            ReflectionTestUtils.invokeMethod(endpoint, "handleChatMsg", dataContent, session, 20L);
            ArgumentCaptor<ChatMsgVO> voCaptor = ArgumentCaptor.forClass(ChatMsgVO.class);
            verify(chatMsgService).createChatMsg(voCaptor.capture());
            assertEquals(List.of(701L), voCaptor.getValue().getImageIds());
            verify(chatMsgService).createAgentChatMsg(any(ChatMsgVO.class), anyList());
        } finally {
            UserChannelRel.removeBySession(onlineSession);
        }
    }

    /**
     * 构造带单张图片的提问参数
     * @param receiverId 接收方id
     * @return 提问参数
     */
    private ChatMsgVO createImageVo(Long receiverId) {
        ChatMsgVO chatMsgVO = new ChatMsgVO();
        chatMsgVO.setSpaceId(10L);
        chatMsgVO.setSenderId(20L);
        chatMsgVO.setReceiverId(receiverId);
        chatMsgVO.setMessage("test question");
        chatMsgVO.setImageIds(List.of(701L));
        return chatMsgVO;
    }

    /**
     * 构造会话参与方
     * @param receiverId 参与方接收id
     * @return 参与方数据
     */
    private ChatSpaceResult createParticipant(Long receiverId) {
        ChatSpaceResult participant = new ChatSpaceResult();
        participant.setReceiverId(receiverId);
        return participant;
    }

    /**
     * 构造图片加载成功结果
     * @param imageContent 图片内容
     * @return 加载结果
     */
    private ResultData<List<ImageContent>> createImageData(ImageContent imageContent) {
        ResultData<List<ImageContent>> imageData = new ResultData<>();
        List<ImageContent> contents = new ArrayList<>();
        contents.add(imageContent);
        imageData.setData(contents);
        imageData.setCode(ResultData.OK);
        return imageData;
    }

    /**
     * 构造全回调返回自身的流式令牌 mock
     * @return 令牌流
     */
    private TokenStream createTokenStream() {
        TokenStream tokenStream = mock(TokenStream.class);
        when(tokenStream.beforeToolExecution(any())).thenReturn(tokenStream);
        when(tokenStream.onToolExecuted(any())).thenReturn(tokenStream);
        when(tokenStream.onPartialResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onCompleteResponse(any())).thenReturn(tokenStream);
        when(tokenStream.onError(any())).thenReturn(tokenStream);
        return tokenStream;
    }

    /**
     * 构造可推送的在线连接 mock
     * @return 连接
     */
    private Session createWsSession() {
        Session webSocketSession = mock(Session.class);
        RemoteEndpoint.Basic basicRemote = mock(RemoteEndpoint.Basic.class);
        when(webSocketSession.isOpen()).thenReturn(true);
        when(webSocketSession.getBasicRemote()).thenReturn(basicRemote);
        return webSocketSession;
    }

    /**
     * 构造重试测试的失败消息，发送方为智能体
     * @return 失败消息
     */
    private ChatMsgResult createFailedMsg() {
        ChatMsgResult failedMsg = new ChatMsgResult();
        failedMsg.setId(500L);
        failedMsg.setSpaceId(10L);
        failedMsg.setSenderId(113L);
        failedMsg.setReceiverId(20L);
        failedMsg.setMessage("模型服务暂时异常，请稍后重试");
        failedMsg.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        failedMsg.setErrorType("SERVER");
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

    /**
     * 构造携带图片id的WS聊天帧
     * @param receiverId 接收方id
     * @return 聊天帧
     */
    private DataContentVO createWsDataContent(Long receiverId) {
        ChatMsg chatMsg = new ChatMsg();
        chatMsg.setSpaceId(10L);
        chatMsg.setReceiverId(receiverId);
        chatMsg.setMessage("test question");
        DataContentVO dataContent = new DataContentVO();
        dataContent.setChatMsg(chatMsg);
        dataContent.setImageIds(List.of(701L));
        return dataContent;
    }
}
