package com.lumkon.chat.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.base.SessionSnapshot;
import com.lumkon.common.bean.chat.entity.ChatMsg;
import com.lumkon.common.bean.chat.entity.ChatMsgAtt;
import com.lumkon.common.bean.chat.query.ChatMsgAttQuery;
import com.lumkon.common.bean.chat.query.ChatMsgQuery;
import com.lumkon.common.bean.chat.query.ChatSpaceQuery;
import com.lumkon.common.bean.chat.result.ChatMsgAttResult;
import com.lumkon.common.bean.chat.result.ChatMsgResult;
import com.lumkon.common.bean.chat.result.ChatSpaceResult;
import com.lumkon.common.bean.chat.vo.ChatMsgVO;
import com.lumkon.common.bean.chat.vo.DataContentVO;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.bean.llm.query.AgentQuery;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.enums.*;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.llm.agent.IAgent;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.tools.KnowledgeSearchTool;
import com.lumkon.llm.tools.WorkflowExecutionRegistry;
import com.lumkon.dao.chat.ChatMsgAttDao;
import com.lumkon.dao.chat.ChatMsgDao;
import com.lumkon.dao.chat.ChatSpaceDao;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.llm.image.ChatImageLoader;
import com.lumkon.llm.model.streaming.ContextStreamingChatModel;
import com.lumkon.llm.model.error.ModelErrorClassifier;
import com.lumkon.llm.model.error.ModelInvocationException;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.manage.BaseService;
import com.lumkon.chat.service.IChatMsgService;
import com.lumkon.chat.service.IChatSpaceService;
import com.lumkon.chat.service.UserChannelRel;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.SessionContextUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.service.TokenStream;
import jakarta.websocket.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.toList;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/14 21:58
 */
@Service
public class ChatMsgServiceImpl extends BaseService<ChatMsgQuery, ChatMsgResult> implements IChatMsgService {
    private final static Logger logger = LoggerFactory.getLogger(ChatMsgServiceImpl.class);
    private final static int MODEL_HISTORY_WINDOW = 20;
    @Autowired
    private ChatSpaceDao chatSpaceDao;
    @Autowired
    private ChatMsgDao chatMsgDao;
    @Autowired
    private AgentFactory agentFactory;
    @Autowired
    private AgentDao agentDao;
    @Autowired
    private ModelFactory modelFactory;
    @Autowired
    private ModelDao modelDao;
    @Autowired
    private KnowledgeSearchTool knowledgeSearchTool;
    @Autowired
    private ChatMsgAttDao chatMsgAttDao;
    @Autowired
    private IChatSpaceService chatSpaceService;
    @Autowired
    private AgentToolGuard agentToolGuard;
    @Autowired
    private ChatImageLoader chatImageLoader;
    @Autowired
    private WorkflowExecutionRegistry workflowExecutionRegistry;

    /**
     * 创建聊天消息
     * @param chatMsgVO 聊天消息
     * @return 创建结果
     */
    @Override
    public ResultData<ChatMsg> createChatMsg(ChatMsgVO chatMsgVO) {
        ResultData<ChatMsg> result = new ResultData<>();
        if (chatMsgVO == null || chatMsgVO.getSpaceId() == null || chatMsgVO.getSenderId() == null
                || chatMsgVO.getReceiverId() == null || StringUtil.isBlank(chatMsgVO.getMessage())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!this.checkSpaceParticipant(chatMsgVO)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (CollectionUtil.isNotEmpty(chatMsgVO.getImageIds())) {
            ResultData<Void> imageCheck = chatImageLoader.validateImages(chatMsgVO.getImageIds(), chatMsgVO.getSenderId());
            if (imageCheck.getCode() != ResultData.OK) {
                result.setCode(imageCheck.getCode());
                result.setMessage(imageCheck.getMessage());
                return result;
            }
        }
        ChatMsg chatMsg = new ChatMsg();
        chatMsg.setSpaceId(chatMsgVO.getSpaceId());
        chatMsg.setSenderId(chatMsgVO.getSenderId());
        chatMsg.setReceiverId(chatMsgVO.getReceiverId());
        chatMsg.setMessage(chatMsgVO.getMessage());
        chatMsg.setCreatedBy(chatMsgVO.getSenderId());
        chatMsg.setUpdatedBy(chatMsgVO.getSenderId());
        ObjectTypeEnum objEnum = super.getObjEnum(chatMsgVO.getReceiverId());
        if (chatMsgVO.getSenderId().equals(chatMsgVO.getReceiverId()) || ObjectTypeEnum.AGENT.equals(objEnum)) {
            // 自己给自己发或发给智能体，无需签收与已读
            chatMsg.setSignStatus(ChatMsgStatusEnum.OK.getValue());
            chatMsg.setReadStatus(ChatMsgStatusEnum.OK.getValue());
        } else {
            chatMsg.setSignStatus(ChatMsgStatusEnum.NO.getValue());
            chatMsg.setReadStatus(ChatMsgStatusEnum.NO.getValue());
        }
        int count = chatMsgDao.insertDB(chatMsg);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        this.saveUserImageAttList(chatMsg.getId(), chatMsgVO.getImageIds(), chatMsgVO.getSenderId());
        result.setData(chatMsg);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 创建agent消息
     * 通过TokenStream实现流式对话，支持thinking/工具调用/结果/回答的分阶段推送
     * @param chatMsgVO 聊天消息
     * @param sessions 提问账号的全部在线连接，流式回复广播到所有连接
     */
    @Override
    public void createAgentChatMsg(ChatMsgVO chatMsgVO, List<Session> sessions) {
        if (chatMsgVO == null || chatMsgVO.getSpaceId() == null || chatMsgVO.getSenderId() == null
                || chatMsgVO.getReceiverId() == null || StringUtil.isBlank(chatMsgVO.getMessage())) {
            logger.error("chatHandler create fail, params incomplete");
            return;
        }
        if (!this.checkSpaceParticipant(chatMsgVO)) {
            logger.warn("agent chat no permission, spaceId={}, userId={}", chatMsgVO.getSpaceId(), chatMsgVO.getSenderId());
            return;
        }
        AgentQuery agentQuery = new AgentQuery();
        agentQuery.setId(chatMsgVO.getReceiverId());
        AgentResult agentResult = agentDao.queryAgent(agentQuery);
        if (agentResult == null) {
            logger.error("chatHandler create fail, agentResult not exist");
            return;
        }
        Long retryMsgId = chatMsgVO.getRetryMsgId();
        // 每轮提问生成一个链路追踪id，随会话快照传播到流式回调与工具执行线程
        String traceId = TraceLogUtil.generateTrackId(null);
        try {
            ChatMsg chatMsg = new ChatMsg();
            chatMsg.setSpaceId(chatMsgVO.getSpaceId());
            chatMsg.setSenderId(chatMsgVO.getReceiverId());
            chatMsg.setReceiverId(chatMsgVO.getSenderId());
            chatMsg.setModelId(agentResult.getChatModelId());
            chatMsg.setTraceId(traceId);
            chatMsg.setSignStatus(ChatMsgStatusEnum.OK.getValue());
            chatMsg.setReadStatus(ChatMsgStatusEnum.OK.getValue());
            chatMsg.setCreatedBy(chatMsgVO.getReceiverId());
            chatMsg.setUpdatedBy(chatMsgVO.getReceiverId());
            chatMsg.setCreatedDt(new Timestamp(System.currentTimeMillis()));
            chatMsg.setUpdatedDt(new Timestamp(System.currentTimeMillis()));
            StringBuilder fullAnswer = new StringBuilder();
            AtomicBoolean terminated = new AtomicBoolean(false);
            List<ImageContent> imageContents = null;
            if (CollectionUtil.isNotEmpty(chatMsgVO.getImageIds())) {
                boolean visionSupported = this.isVisionSupported(agentResult.getChatModelId());
                if (!visionSupported) {
                    ModelInvocationException exception = new ModelInvocationException(ModelErrorTypeEnum.INVALID, null,
                            "agent model vision unsupported", null, "当前智能体绑定的模型不支持图片输入");
                    this.handleAgentChatError(exception, chatMsg, sessions, terminated, retryMsgId);
                    return;
                }
                ResultData<List<ImageContent>> imageData = chatImageLoader.loadImageContents(chatMsgVO.getImageIds(), chatMsgVO.getSenderId());
                if (imageData.getCode() != ResultData.OK) {
                    ModelInvocationException exception = new ModelInvocationException(ModelErrorTypeEnum.INVALID, null,
                            "chat image load fail", null, imageData.getMessage());
                    this.handleAgentChatError(exception, chatMsg, sessions, terminated, retryMsgId);
                    return;
                }
                imageContents = imageData.getData();
            }
            SessionSnapshot snapshot = SessionContextUtil.capture(ModelUsageSceneEnum.AGENT_CHAT);
            IAgent agent;
            try {
                agent = agentFactory.buildForRequest(chatMsgVO.getReceiverId(), snapshot);
            } catch (RuntimeException e) {
                this.handleAgentChatError(e, chatMsg, sessions, terminated, retryMsgId);
                return;
            }
            String question = chatMsgVO.getMessage();
            chatSpaceService.fillTitleIfBlank(chatMsgVO.getSpaceId(), question, chatMsgVO.getSenderId());
            // 第一轮onRequest在当前WS线程同步触发，场景须在此入栈；回调线程的第二轮与工具调用由快照承载
            ModelUsageSceneHolder.push(ModelUsageSceneEnum.AGENT_CHAT);
            agentToolGuard.reset(chatMsgVO.getSpaceId());
            Long spaceId = chatMsgVO.getSpaceId();
            Long sourceMessageId = chatMsgVO.getId();
            workflowExecutionRegistry.startTurn(spaceId, sourceMessageId);
            if (retryMsgId != null) {
                // 重试先回滚失败轮次记忆，避免问题与工具残留重复进入上下文
                agentFactory.rollbackFailedTurn(chatMsgVO.getSpaceId(), question);
            }
            TokenStream tokenStream;
            if (imageContents != null) {
                tokenStream = agent.streamChatWithContents(chatMsgVO.getSpaceId(), question, imageContents);
            } else {
                tokenStream = agent.streamChat(chatMsgVO.getSpaceId(), question);
            }
            try {
                tokenStream
                    .beforeToolExecution(beforeTool -> {
                        if (terminated.get()) {
                            return;
                        }
                        // 工具调用前：通知前端正在调用哪个工具
                        String toolName = beforeTool.request().name();
                        String response = "正在调用 " + AgentToolEnum.descOf(toolName) + " 工具...\n";
                        chatMsg.setMessage(response);
                        DataContentVO dataContent = new DataContentVO();
                        dataContent.setAction(MsgActionEnum.THINKING.getValue());
                        dataContent.setChatMsg(chatMsg);
                        UserChannelRel.sendMessage(sessions, dataContent, null);
                    })
                    .onToolExecuted(toolExecution -> {
                        if (terminated.get()) {
                            return;
                        }
                        // 工具调用完成：通知前端工具返回结果
                        String toolName = toolExecution.request().name();
                        String toolResult = toolExecution.result();
                        String briefResult = (toolResult != null && toolResult.length() > 200) ? toolResult.substring(0, 200) + "..." : toolResult;
                        String response = "工具 " + AgentToolEnum.descOf(toolName) + " 返回结果：" + briefResult+"\n";
                        if (toolName != null && toolName.startsWith("wf_")) {
                            String workflowResult = workflowExecutionRegistry.describeResult(toolResult);
                            response = workflowResult + "\n";
                        }
                        chatMsg.setMessage(response);
                        DataContentVO dataContent = new DataContentVO();
                        dataContent.setAction(MsgActionEnum.THINKING.getValue());
                        dataContent.setChatMsg(chatMsg);
                        UserChannelRel.sendMessage(sessions, dataContent, null);
                    })
                    .onPartialResponse(response -> {
                        if (terminated.get()) {
                            return;
                        }
                        // 响应中 - 逐块发送并累积
                        fullAnswer.append(response);
                        chatMsg.setMessage(response);
                        DataContentVO dataContent = new DataContentVO();
                        dataContent.setChatMsg(chatMsg);
                        UserChannelRel.sendMessage(sessions, dataContent, null);
                    })
                    .onCompleteResponse(completeResponse -> {
                        if (!terminated.compareAndSet(false, true)) {
                            return;
                        }
                        agentToolGuard.reset(chatMsgVO.getSpaceId());
                        // 响应完成 - 保存完整消息到数据库
                        String answer = fullAnswer.toString();
                        chatMsg.setMessage(answer);
                        int count = this.saveReplyMsg(chatMsg, retryMsgId);
                        if (count > 0) {
                            // 保存RAG参考文档
                            List<ChatMsgAttResult> attList = knowledgeSearchTool.getReferences(chatMsgVO.getSpaceId());
                            if (CollectionUtil.isNotEmpty(attList)) {
                                this.saveChatMsgAttList(chatMsg.getId(), attList, chatMsgVO.getSenderId());
                            }
                            Long memoryId = chatMsgVO.getSpaceId();
                            Long msgId = chatMsg.getId();
                            List<WfSyncResult> workflowExecutions = workflowExecutionRegistry.getExecutions(memoryId);
                            List<ChatMsgAttResult> workflowInstances = this.saveWorkflowInstanceAttList(msgId, workflowExecutions);
                            chatMsg.setMessage(answer);
                            DataContentVO dataContent = new DataContentVO();
                            dataContent.setChatMsg(chatMsg);
                            if (CollectionUtil.isNotEmpty(attList)) {
                                dataContent.setReferences(attList);
                            }
                            if (CollectionUtil.isNotEmpty(workflowInstances)) {
                                dataContent.setWorkflowInstances(workflowInstances);
                            }
                            UserChannelRel.sendMessage(sessions, dataContent, null);
                        }
                        Long clearMemoryId = chatMsgVO.getSpaceId();
                        workflowExecutionRegistry.clearTurn(clearMemoryId);
                        knowledgeSearchTool.clearReferences(chatMsgVO.getSpaceId());
                        logger.info("llm chat completed, spaceId={}", chatMsgVO.getSpaceId());
                    })
                    .onError(throwable -> this.handleAgentChatError(throwable, chatMsg, sessions, terminated, retryMsgId))
                    .start();
            } finally {
                ModelUsageSceneHolder.pop();
            }
        } finally {
            TraceLogUtil.removeTrackId();
        }
    }

    /**
     * 创建model消息
     * @param chatMsgVO 聊天消息
     * @param sessions 提问账号的全部在线连接，流式回复广播到所有连接
     */
    @Override
    public void createModelChatMsg(ChatMsgVO chatMsgVO, List<Session> sessions) {
        if (chatMsgVO == null || chatMsgVO.getSpaceId() == null || chatMsgVO.getSenderId() == null
                || chatMsgVO.getReceiverId() == null || StringUtil.isBlank(chatMsgVO.getMessage())) {
            logger.error("chatHandler create fail, params incomplete");
            return;
        }
        if (!this.checkSpaceParticipant(chatMsgVO)) {
            logger.warn("model chat no permission, spaceId={}, userId={}", chatMsgVO.getSpaceId(), chatMsgVO.getSenderId());
            return;
        }
        ModelQuery modelQuery = new ModelQuery();
        modelQuery.setId(chatMsgVO.getReceiverId());
        ModelResult modelResult = modelDao.queryModel(modelQuery);
        if (modelResult == null) {
            logger.error("chatHandler create fail, modelResult not exist");
            return;
        }
        Long retryMsgId = chatMsgVO.getRetryMsgId();
        // 每轮提问生成一个链路追踪id，随会话快照传播到流式回调线程
        String traceId = TraceLogUtil.generateTrackId(null);
        try {
            ChatMsg chatMsg = new ChatMsg();
            chatMsg.setSpaceId(chatMsgVO.getSpaceId());
            chatMsg.setSenderId(chatMsgVO.getReceiverId());
            chatMsg.setReceiverId(chatMsgVO.getSenderId());
            chatMsg.setTraceId(traceId);
            chatMsg.setSignStatus(ChatMsgStatusEnum.OK.getValue());
            chatMsg.setReadStatus(ChatMsgStatusEnum.OK.getValue());
            chatMsg.setCreatedBy(chatMsgVO.getReceiverId());
            chatMsg.setUpdatedBy(chatMsgVO.getReceiverId());

            String question = chatMsgVO.getMessage();
            chatSpaceService.fillTitleIfBlank(chatMsgVO.getSpaceId(), question, chatMsgVO.getSenderId());
            StringBuilder fullAnswer = new StringBuilder();
            AtomicBoolean terminated = new AtomicBoolean(false);
            List<ImageContent> imageContents = null;
            if (CollectionUtil.isNotEmpty(chatMsgVO.getImageIds())) {
                if (!StatusEnum.NORMAL.getValue().equals(modelResult.getSupportVision())) {
                    ModelInvocationException exception = new ModelInvocationException(ModelErrorTypeEnum.INVALID, null,
                            "model vision unsupported", null, "当前模型不支持图片输入");
                    this.handleChatError(exception, "抱歉，当前模型对话异常！", chatMsg, sessions, terminated, retryMsgId);
                    return;
                }
                ResultData<List<ImageContent>> imageData = chatImageLoader.loadImageContents(chatMsgVO.getImageIds(), chatMsgVO.getSenderId());
                if (imageData.getCode() != ResultData.OK) {
                    ModelInvocationException exception = new ModelInvocationException(ModelErrorTypeEnum.INVALID, null,
                            "chat image load fail", null, imageData.getMessage());
                    this.handleChatError(exception, "抱歉，当前模型对话异常！", chatMsg, sessions, terminated, retryMsgId);
                    return;
                }
                imageContents = imageData.getData();
            }
            // 会话快照随流式回调传播，禁止在此链路添加publishOn/subscribeOn，否则回调线程丢失登录身份
            SessionSnapshot snapshot = SessionContextUtil.capture(ModelUsageSceneEnum.CHAT);
            StreamingChatModel streamingChatModel;
            try {
                StreamingChatModel delegate = modelFactory.getStreamingChatModel(modelResult.getId());
                streamingChatModel = new ContextStreamingChatModel(delegate, snapshot);
            } catch (RuntimeException e) {
                this.handleChatError(e, "抱歉，当前模型对话异常！", chatMsg, sessions, terminated, retryMsgId);
                return;
            }
            List<ChatMessage> messages = this.buildModelContextMessages(chatMsgVO, imageContents);
            Flux.<String> create(sink -> {
                // subscribe在当前WS线程同步执行，第一轮onRequest在此触发，场景须就地入栈并在发起后出栈
                ModelUsageSceneHolder.push(ModelUsageSceneEnum.CHAT);
                try {
                    streamingChatModel.chat(messages, new StreamingChatResponseHandler() {
                        @Override
                        public void onPartialResponse(String partialResponse) {
                            sink.next(partialResponse);
                        }
                        @Override
                        public void onCompleteResponse(ChatResponse completeResponse) {
                            sink.complete();
                        }
                        @Override
                        public void onError(Throwable error) {
                            sink.error(error);
                        }
                    });
                } catch (Exception e) {
                    sink.error(e);
                } finally {
                    ModelUsageSceneHolder.pop();
                }
            }).doOnNext(response -> {
                if (terminated.get()) {
                    return;
                }
                // 响应中 - 逐块发送并累积
                fullAnswer.append(response);
                chatMsg.setMessage(response);
                DataContentVO dataContent = new DataContentVO();
                dataContent.setChatMsg(chatMsg);
                UserChannelRel.sendMessage(sessions, dataContent, null);
            }).doOnComplete(() -> {
                if (!terminated.compareAndSet(false, true)) {
                    return;
                }
                // 响应完成 - 保存完整消息到数据库
                String answer = fullAnswer.toString();
                chatMsg.setMessage(answer);
                int count = this.saveReplyMsg(chatMsg, retryMsgId);
                if (count > 0) {
                    // 发送完成标记
                    chatMsg.setMessage(answer);
                    DataContentVO dataContent = new DataContentVO();
                    dataContent.setChatMsg(chatMsg);
                    UserChannelRel.sendMessage(sessions, dataContent, null);
                }
                logger.info("model chat completed, spaceId={}", chatMsgVO.getSpaceId());
            }).doOnError(throwable -> this.handleChatError(
                    throwable, "抱歉，当前模型对话异常！", chatMsg, sessions, terminated, retryMsgId)).subscribe();
        } finally {
            TraceLogUtil.removeTrackId();
        }
    }

    /**
     * 重试失败消息，复用原问题重发并原地更新失败行
     * @param chatMsgVO 聊天消息，id为失败消息id
     * @return 结果
     */
    @Override
    public ResultData<Void> retryChatMsg(ChatMsgVO chatMsgVO) {
        ResultData<Void> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        if (chatMsgVO == null || chatMsgVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        ChatMsgQuery existQuery = new ChatMsgQuery();
        existQuery.setId(chatMsgVO.getId());
        ChatMsgResult failedMsg = chatMsgDao.queryChatMsg(existQuery);
        if (failedMsg == null) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_EXIST);
            return result;
        }
        Integer deleteFlag = failedMsg.getDeleteFlag();
        Integer normalFlag = DeleteFlagEnum.NORMAL.getValue();
        if (!normalFlag.equals(deleteFlag)) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_EXIST);
            return result;
        }
        if (!userId.equals(failedMsg.getReceiverId())) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (userId.equals(failedMsg.getSenderId())) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
            return result;
        }
        ModelErrorTypeEnum errorType = ModelErrorTypeEnum.indexOf(failedMsg.getErrorType());
        if (errorType == null || !errorType.isRetryable()) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
            return result;
        }
        ChatMsgQuery questionQuery = new ChatMsgQuery();
        questionQuery.setSpaceId(failedMsg.getSpaceId());
        questionQuery.setSenderId(userId);
        questionQuery.setBeforeId(failedMsg.getId());
        questionQuery.setPageSize(1);
        List<ChatMsgResult> questionList = chatMsgDao.queryChatMsgList(questionQuery);
        if (CollectionUtil.isEmpty(questionList)) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
            return result;
        }
        ChatMsgResult questionMsg = questionList.get(0);
        if (StringUtil.isBlank(questionMsg.getMessage())) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
            return result;
        }
        ObjectTypeEnum objEnum = super.getObjEnum(failedMsg.getSenderId());
        if (ObjectTypeEnum.AGENT.equals(objEnum)) {
            AgentQuery agentQuery = new AgentQuery();
            agentQuery.setId(failedMsg.getSenderId());
            AgentResult agentResult = agentDao.queryAgent(agentQuery);
            if (agentResult == null) {
                result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
                return result;
            }
        } else if (ObjectTypeEnum.MODEL.equals(objEnum)) {
            ModelQuery modelQuery = new ModelQuery();
            modelQuery.setId(failedMsg.getSenderId());
            ModelResult modelResult = modelDao.queryModel(modelQuery);
            if (modelResult == null) {
                result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
                return result;
            }
        } else {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_NOT_RETRYABLE);
            return result;
        }
        List<Session> sessions = UserChannelRel.get(userId);
        if (CollectionUtil.isEmpty(sessions)) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_RETRY_FAIL);
            return result;
        }
        // 发起即清空错误标记，兼作并发重试守护
        ChatMsg clearMsg = new ChatMsg();
        clearMsg.setId(failedMsg.getId());
        clearMsg.setMessage("");
        int clearCount = chatMsgDao.updateRetryResultDB(clearMsg);
        if (clearCount < 1) {
            result.setErrorCode(ErrorCodeEnum.CHAT_MSG_RETRY_FAIL);
            return result;
        }
        ChatMsgVO retryVO = new ChatMsgVO();
        retryVO.setSpaceId(failedMsg.getSpaceId());
        retryVO.setSenderId(userId);
        retryVO.setReceiverId(failedMsg.getSenderId());
        retryVO.setMessage(questionMsg.getMessage());
        retryVO.setId(questionMsg.getId());
        retryVO.setRetryMsgId(failedMsg.getId());
        ChatMsgAttQuery imageQuery = new ChatMsgAttQuery();
        imageQuery.setMsgId(questionMsg.getId());
        imageQuery.setMsgAttType(ChatMsgAttTypeEnum.USER_IMAGE.getValue());
        List<ChatMsgAttResult> imageAttList = chatMsgAttDao.queryChatMsgAttList(imageQuery);
        if (CollectionUtil.isNotEmpty(imageAttList)) {
            List<Long> imageIds = imageAttList.stream().map(ChatMsgAttResult::getObjId).toList();
            retryVO.setImageIds(imageIds);
        }
        if (ObjectTypeEnum.AGENT.equals(objEnum)) {
            this.createAgentChatMsg(retryVO, sessions);
        } else {
            this.createModelChatMsg(retryVO, sessions);
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 签收聊天消息
     * @param chatMsgVO 聊天消息
     * @return 结果
     */
    @LogPrint
    @Override
    public ResultData<Void> signChatMsg(ChatMsgVO chatMsgVO) {
        ResultData<Void> result = new ResultData<>();
        if (chatMsgVO == null || chatMsgVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!this.checkMsgReceiver(chatMsgVO)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        ChatMsg chatMsg = new ChatMsg();
        chatMsg.setId(chatMsgVO.getId());
        chatMsg.setSignStatus(ChatMsgStatusEnum.OK.getValue());
        int count = chatMsgDao.updateDBById(chatMsg);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 阅读聊天消息
     * @param chatMsgVO 聊天消息
     * @return 结果
     */
    @LogPrint
    @Override
    public ResultData<Void> readChatMsg(ChatMsgVO chatMsgVO) {
        ResultData<Void> result = new ResultData<>();
        if (chatMsgVO == null || chatMsgVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!this.checkMsgReceiver(chatMsgVO)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        ChatMsg chatMsg = new ChatMsg();
        chatMsg.setId(chatMsgVO.getId());
        chatMsg.setReadStatus(ChatMsgStatusEnum.OK.getValue());
        int count = chatMsgDao.updateDBById(chatMsg);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询未读消息列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    public ResultData<List<ChatMsgResult>> queryNoReadChatMsgList(ChatMsgQuery query) {
        ResultData<List<ChatMsgResult>> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        if (query == null || query.getSpaceId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        query.setReceiverId(userId);
        query.setReadStatus(ChatMsgStatusEnum.NO.getValue());
        query.setPage(false);
        List<ChatMsgResult> chatMsgList = chatMsgDao.queryChatMsgList(query);
        if (CollectionUtil.isNotEmpty(chatMsgList)) {
            List<Long> ids = chatMsgList.stream().map(ChatMsgResult::getId).toList();
            ChatMsg chatMsg = new ChatMsg();
            chatMsg.setReadStatus(ChatMsgStatusEnum.OK.getValue());
            for (Long id : ids) {
                chatMsg.setId(id);
                chatMsgDao.updateDBById(chatMsg);
            }
        }
        this.supplyList(chatMsgList);
        result.setData(chatMsgList);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询列表
     * @param query 查询参数
     * @return 结果
     */
    @Override
    public ResultData<PageResult<ChatMsgResult>> pageChatMsgList(ChatMsgQuery query) {
        ResultData<PageResult<ChatMsgResult>> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        if (query == null || query.getSpaceId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        ChatSpaceQuery chatSpaceQuery = new ChatSpaceQuery();
        chatSpaceQuery.setSpaceId(query.getSpaceId());
        ChatSpaceResult chatSpaceResult = chatSpaceDao.queryChatSpace(chatSpaceQuery);
        if (chatSpaceResult == null) {
            result.setErrorCode(ErrorCodeEnum.CHAT_SPACE_NOT_EXIST);
            return result;
        }
        Long receiverId = chatSpaceResult.getReceiverId();
        Long senderId = chatSpaceResult.getSenderId();
        if (!receiverId.equals(userId) && !senderId.equals(userId)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        PageResult<ChatMsgResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 构造模型对话的多轮上下文消息，历史仅文本，图片只进当前问题
     * @param chatMsgVO 聊天消息
     * @param imageContents 当前问题图片内容，无图片为null
     * @return 上下文消息列表
     */
    private List<ChatMessage> buildModelContextMessages(ChatMsgVO chatMsgVO, List<ImageContent> imageContents) {
        List<ChatMessage> messages = new ArrayList<>();
        ChatMsgQuery historyQuery = new ChatMsgQuery();
        historyQuery.setSpaceId(chatMsgVO.getSpaceId());
        historyQuery.setPage(false);
        List<ChatMsgResult> historyList = chatMsgDao.queryChatMsgList(historyQuery);
        List<ChatMsgResult> validList = this.excludeCurrentQuestion(historyList, chatMsgVO);
        Long retryMsgId = chatMsgVO.getRetryMsgId();
        if (retryMsgId != null) {
            // 重试剔除失败回复与原问题行，避免错误文案入上下文与问题重复
            Long questionMsgId = chatMsgVO.getId();
            validList.removeIf(item -> retryMsgId.equals(item.getId())
                    || (questionMsgId != null && questionMsgId.equals(item.getId())));
        }
        int fromIndex = Math.max(0, validList.size() - MODEL_HISTORY_WINDOW);
        List<ChatMsgResult> windowList = validList.subList(fromIndex, validList.size());
        for (ChatMsgResult item : windowList) {
            if (StringUtil.isBlank(item.getMessage())) {
                continue;
            }
            boolean isUserMsg = chatMsgVO.getSenderId().equals(item.getSenderId());
            if (isUserMsg) {
                messages.add(UserMessage.from(item.getMessage()));
            } else {
                messages.add(AiMessage.from(item.getMessage()));
            }
        }
        // 历史只提供上下文，本次提问必须作为最后一条消息，新会话首轮也不为空
        if (CollectionUtil.isNotEmpty(imageContents)) {
            List<Content> contents = new ArrayList<>();
            TextContent textContent = TextContent.from(chatMsgVO.getMessage());
            contents.add(textContent);
            contents.addAll(imageContents);
            messages.add(UserMessage.from(contents));
        } else {
            messages.add(UserMessage.from(chatMsgVO.getMessage()));
        }
        return messages;
    }

    /**
     * 剔除本次提问，提问在调用本方法前已落库并位于历史末尾
     * @param historyList 历史消息
     * @param chatMsgVO 聊天消息
     * @return 剔除后的历史消息
     */
    private List<ChatMsgResult> excludeCurrentQuestion(List<ChatMsgResult> historyList, ChatMsgVO chatMsgVO) {
        List<ChatMsgResult> result = new ArrayList<>();
        if (CollectionUtil.isEmpty(historyList)) {
            return result;
        }
        result.addAll(historyList);
        ChatMsgResult lastMsg = result.get(result.size() - 1);
        if (chatMsgVO.getId() != null && chatMsgVO.getId().equals(lastMsg.getId())) {
            result.remove(result.size() - 1);
            return result;
        }
        boolean sameSender = chatMsgVO.getSenderId().equals(lastMsg.getSenderId());
        boolean sameMessage = chatMsgVO.getMessage().equals(lastMsg.getMessage());
        if (sameSender && sameMessage) {
            result.remove(result.size() - 1);
        }
        return result;
    }

    /**
     * 保存聊天消息附件
     * @param msgId 聊天消息id
     * @param refs 参考文档列表
     * @param userId 发送人id
     */
    private void saveChatMsgAttList(Long msgId, List<ChatMsgAttResult> refs, Long userId) {
        if (msgId == null || CollectionUtil.isEmpty(refs)) {
            return;
        }
        try {
            List<ChatMsgAtt> list = this.dedupByObjId(refs).stream().map(ref -> {
                ChatMsgAtt att = new ChatMsgAtt();
                att.setMsgId(msgId);
                att.setMsgAttType(ChatMsgAttTypeEnum.RAG_REFERENCE.getValue());
                att.setObjId(ref.getObjId());
                att.setObjName(ref.getObjName());
                att.setCreatedBy(userId);
                att.setUpdatedBy(userId);
                return att;
            }).collect(toList());
            chatMsgAttDao.batchInsert(list);
        } catch (Exception e) {
            logger.error("saveChatMsgAttList error, msgId={}", msgId, e);
        }
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<ChatMsgResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        List<Long> msgIds = list.stream().map(ChatMsgResult::getId).toList();
        ChatMsgAttQuery attQuery = new ChatMsgAttQuery();
        attQuery.setMsgIds(msgIds);
        attQuery.setMsgAttType(ChatMsgAttTypeEnum.RAG_REFERENCE.getValue());
        List<ChatMsgAttResult> attList = chatMsgAttDao.queryChatMsgAttList(attQuery);
        Map<Long, List<ChatMsgAttResult>> attMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(attList)) {
            attMap = attList.stream()
                    .collect(Collectors.groupingBy(ChatMsgAttResult::getMsgId))
                    .entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> this.dedupByObjId(e.getValue())));
        }
        Map<Long, List<ChatMsgAttResult>> finalAttMap = attMap;
        ChatMsgAttQuery imageQuery = new ChatMsgAttQuery();
        imageQuery.setMsgIds(msgIds);
        imageQuery.setMsgAttType(ChatMsgAttTypeEnum.USER_IMAGE.getValue());
        List<ChatMsgAttResult> imageList = chatMsgAttDao.queryChatMsgAttList(imageQuery);
        Map<Long, List<ChatMsgAttResult>> imageMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(imageList)) {
            imageMap = imageList.stream().collect(Collectors.groupingBy(ChatMsgAttResult::getMsgId));
        }
        Map<Long, List<ChatMsgAttResult>> finalImageMap = imageMap;
        ChatMsgAttQuery workflowQuery = new ChatMsgAttQuery();
        workflowQuery.setMsgIds(msgIds);
        Integer workflowAttType = ChatMsgAttTypeEnum.WORKFLOW_INSTANCE.getValue();
        workflowQuery.setMsgAttType(workflowAttType);
        List<ChatMsgAttResult> workflowList = chatMsgAttDao.queryChatMsgAttList(workflowQuery);
        Map<Long, List<ChatMsgAttResult>> workflowMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(workflowList)) {
            for (ChatMsgAttResult workflow : workflowList) {
                Long msgId = workflow.getMsgId();
                List<ChatMsgAttResult> msgWorkflowList = workflowMap.get(msgId);
                if (msgWorkflowList == null) {
                    msgWorkflowList = new ArrayList<>();
                    workflowMap.put(msgId, msgWorkflowList);
                }
                msgWorkflowList.add(workflow);
            }
            for (Map.Entry<Long, List<ChatMsgAttResult>> entry : workflowMap.entrySet()) {
                List<ChatMsgAttResult> msgWorkflowList = entry.getValue();
                List<ChatMsgAttResult> dedupList = this.dedupByObjId(msgWorkflowList);
                entry.setValue(dedupList);
            }
        }
        Map<Long, List<ChatMsgAttResult>> finalWorkflowMap = workflowMap;
        list.forEach(item -> {
            Long senderId = item.getSenderId();
            item.setSenderName(super.getObjName(senderId));
            Long receiverId = item.getReceiverId();
            item.setReceiverName(super.getObjName(receiverId));
            Integer signStatus = item.getSignStatus();
            if (ChatMsgStatusEnum.NO.getValue().equals(signStatus)) {
                item.setSignStatusName("未签收");
            } else {
                item.setSignStatusName("已签收");
            }
            Integer readStatus = item.getReadStatus();
            if (ChatMsgStatusEnum.NO.getValue().equals(readStatus)) {
                item.setReadStatusName("未读");
            } else {
                item.setReadStatusName("已读");
            }
            item.setReferences(finalAttMap.get(item.getId()));
            item.setImages(finalImageMap.get(item.getId()));
            Long msgId = item.getId();
            List<ChatMsgAttResult> workflowInstances = finalWorkflowMap.get(msgId);
            item.setWorkflowInstances(workflowInstances);
        });
    }

    /**
     * 根据objId去重参考文件列表
     * @param list 参考文件列表
     * @return 去重后的列表
     */
    private List<ChatMsgAttResult> dedupByObjId(List<ChatMsgAttResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return list;
        }
        Set<Long> seen = new HashSet<>();
        List<ChatMsgAttResult> result = new ArrayList<>();
        for (ChatMsgAttResult item : list) {
            Long objId = item.getObjId();
            if (objId == null || seen.add(objId)) {
                result.add(item);
            }
        }
        return result;
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return  数量
     */
    @Override
    protected int queryCount(ChatMsgQuery query) {
        return chatMsgDao.queryChatMsgCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<ChatMsgResult> queryList(ChatMsgQuery query) {
        return chatMsgDao.queryChatMsgList(query);
    }

    /**
     * 保存工作流实例附件并返回实时消息数据
     * @param msgId 聊天消息id
     * @param executions 工作流执行结果
     * @return 工作流实例附件列表
     */
    private List<ChatMsgAttResult> saveWorkflowInstanceAttList(Long msgId, List<WfSyncResult> executions) {
        List<ChatMsgAttResult> results = new ArrayList<>();
        if (msgId == null || CollectionUtil.isEmpty(executions)) {
            return results;
        }
        Set<Long> instanceIds = new HashSet<>();
        try {
            for (WfSyncResult execution : executions) {
                Long instanceId = execution.getInstanceId();
                if (instanceId == null || !instanceIds.add(instanceId)) {
                    continue;
                }
                ChatMsgAtt att = new ChatMsgAtt();
                att.setMsgId(msgId);
                Integer msgAttType = ChatMsgAttTypeEnum.WORKFLOW_INSTANCE.getValue();
                att.setMsgAttType(msgAttType);
                att.setObjId(instanceId);
                String templateName = execution.getTemplateName();
                att.setObjName(templateName);
                chatMsgAttDao.insertDB(att);
                ChatMsgAttResult attResult = new ChatMsgAttResult();
                Long attId = att.getId();
                attResult.setId(attId);
                attResult.setMsgId(msgId);
                attResult.setMsgAttType(msgAttType);
                attResult.setObjId(instanceId);
                attResult.setObjName(templateName);
                results.add(attResult);
            }
        } catch (RuntimeException e) {
            logger.error("saveWorkflowInstanceAttList error, msgId={}", msgId, e);
        }
        return results;
    }

    /**
     * 校验发送方是会话参与人且接收方与会话对方一致
     * @param chatMsgVO 消息参数
     * @return 校验通过返回true
     */
    private boolean checkSpaceParticipant(ChatMsgVO chatMsgVO) {
        if (chatMsgVO.getSenderId().equals(chatMsgVO.getReceiverId())) {
            return true;
        }
        ChatSpaceResult participantSpace = chatSpaceService.queryParticipantSpace(chatMsgVO.getSpaceId(), chatMsgVO.getSenderId());
        return participantSpace != null && chatMsgVO.getReceiverId().equals(participantSpace.getReceiverId());
    }

    /**
     * 校验操作者是消息接收方
     * @param chatMsgVO 消息参数，receiverId为当前操作者
     * @return 校验通过返回true
     */
    private boolean checkMsgReceiver(ChatMsgVO chatMsgVO) {
        if (chatMsgVO.getReceiverId() == null) {
            return false;
        }
        ChatMsgQuery existQuery = new ChatMsgQuery();
        existQuery.setId(chatMsgVO.getId());
        ChatMsgResult existMsg = chatMsgDao.queryChatMsg(existQuery);
        return existMsg != null && chatMsgVO.getReceiverId().equals(existMsg.getReceiverId());
    }

    /**
     * 处理Agent对话错误终态
     * @param throwable 异常
     * @param chatMsg 聊天消息
     * @param sessions 在线连接
     * @param terminated 终态标记
     * @param retryMsgId 重试复用的失败消息id
     */
    private void handleAgentChatError(Throwable throwable, ChatMsg chatMsg,
                                      List<Session> sessions, AtomicBoolean terminated, Long retryMsgId) {
        boolean handled = this.handleChatError(throwable, "抱歉，当前Agent对话异常！", chatMsg, sessions, terminated, retryMsgId);
        if (handled) {
            agentToolGuard.reset(chatMsg.getSpaceId());
            Long spaceId = chatMsg.getSpaceId();
            workflowExecutionRegistry.clearTurn(spaceId);
            knowledgeSearchTool.clearReferences(chatMsg.getSpaceId());
        }
    }

    /**
     * 处理对话错误终态
     * @param throwable 异常
     * @param defaultMessage 默认提示
     * @param chatMsg 聊天消息
     * @param sessions 在线连接
     * @param terminated 终态标记
     * @param retryMsgId 重试复用的失败消息id
     * @return 是否完成本次错误处理
     */
    private boolean handleChatError(Throwable throwable, String defaultMessage, ChatMsg chatMsg,
                                    List<Session> sessions, AtomicBoolean terminated, Long retryMsgId) {
        if (!terminated.compareAndSet(false, true)) {
            return false;
        }
        String answer = this.buildChatErrorMessage(throwable, defaultMessage);
        chatMsg.setMessage(answer);
        ModelErrorTypeEnum errorType = ModelErrorClassifier.classify(throwable);
        String errorTypeName = errorType.name();
        chatMsg.setErrorType(errorTypeName);
        int count = this.saveReplyMsg(chatMsg, retryMsgId);
        if (count > 0) {
            DataContentVO dataContent = new DataContentVO();
            dataContent.setChatMsg(chatMsg);
            UserChannelRel.sendMessage(sessions, dataContent, null);
        }
        logger.error("llm chat error", throwable);
        return true;
    }

    /**
     * 保存回复终态，重试时复用失败消息行原地更新
     * @param chatMsg 聊天消息
     * @param retryMsgId 重试复用的失败消息id
     * @return 保存条数
     */
    private int saveReplyMsg(ChatMsg chatMsg, Long retryMsgId) {
        if (retryMsgId == null) {
            int count = chatMsgDao.insertDB(chatMsg);
            return count;
        }
        chatMsg.setId(retryMsgId);
        int count = chatMsgDao.updateRetryResultDB(chatMsg);
        return count;
    }

    /**
     * 构造聊天异常提示
     * @param throwable 异常
     * @param defaultMessage 默认提示
     * @return 用户提示
     */
    private String buildChatErrorMessage(Throwable throwable, String defaultMessage) {
        ModelInvocationException exception = ModelErrorClassifier.wrap(throwable);
        return ModelErrorClassifier.resolveUserMessage(exception, defaultMessage);
    }

    /**
     * 保存用户图片附件
     * @param msgId 聊天消息id
     * @param imageIds 图片附件id列表
     * @param userId 发送人id
     */
    private void saveUserImageAttList(Long msgId, List<Long> imageIds, Long userId) {
        if (msgId == null || CollectionUtil.isEmpty(imageIds)) {
            return;
        }
        try {
            List<ChatMsgAtt> list = new ArrayList<>();
            for (Long imageId : imageIds) {
                ChatMsgAtt att = new ChatMsgAtt();
                att.setMsgId(msgId);
                att.setMsgAttType(ChatMsgAttTypeEnum.USER_IMAGE.getValue());
                att.setObjId(imageId);
                att.setCreatedBy(userId);
                att.setUpdatedBy(userId);
                list.add(att);
            }
            chatMsgAttDao.batchInsert(list);
        } catch (Exception e) {
            logger.error("saveUserImageAttList error, msgId={}", msgId, e);
        }
    }

    /**
     * 判断模型是否支持图片输入
     * @param modelId 模型id
     * @return 支持返回true
     */
    private boolean isVisionSupported(Long modelId) {
        if (modelId == null) {
            return false;
        }
        ModelQuery modelQuery = new ModelQuery();
        modelQuery.setId(modelId);
        ModelResult modelResult = modelDao.queryModel(modelQuery);
        return modelResult != null && StatusEnum.NORMAL.getValue().equals(modelResult.getSupportVision());
    }
}
