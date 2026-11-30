package com.lumkon.llm.usage;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.dto.ModelInfo;
import com.lumkon.common.bean.llm.dto.UsageSnapshot;
import com.lumkon.common.enums.ModelErrorTypeEnum;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.llm.model.error.ModelErrorClassifier;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.common.bean.llm.TraceSpanState;
import dev.langchain4j.model.chat.listener.ChatModelErrorContext;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.openai.OpenAiTokenUsage;
import dev.langchain4j.model.output.TokenUsage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/10/27 10:00:00
 * 语言模型用量与链路监听器
 * 随模型实例创建；onRequest在业务线程快照会话与场景，onResponse在回调线程凭attributes上报
 */
public class ModelUsageChatListener implements ChatModelListener {

    private final static Logger logger = LoggerFactory.getLogger(ModelUsageChatListener.class);

    /**
     * attributes中会话快照的key，流式回调线程已拿不到ThreadLocal
     */
    private static final Object SNAPSHOT_KEY = new Object();

    /**
     * attributes中逻辑调用重试上下文的key
     */
    private static final Object RETRY_CONTEXT_KEY = new Object();

    /**
     * attributes中链路span起始状态的key
     */
    private static final Object TRACE_STATE_KEY = new Object();

    private final ModelUsageRecorder recorder;
    private final ModelInfo modelInfo;
    private final ModelTraceRecorder traceRecorder;

    public ModelUsageChatListener(ModelUsageRecorder recorder, ModelInfo modelInfo) {
        this(recorder, modelInfo, null);
    }

    public ModelUsageChatListener(ModelUsageRecorder recorder, ModelInfo modelInfo, ModelTraceRecorder traceRecorder) {
        this.recorder = recorder;
        this.modelInfo = modelInfo;
        this.traceRecorder = traceRecorder;
    }

    @Override
    public void onRequest(ChatModelRequestContext context) {
        try {
            Long tenantId = SessionHolder.getCurrentTenantId();
            Long userId = SessionHolder.getCurrentUserId();
            Long deptId = SessionHolder.getCurrentDeptId();
            String scene = ModelUsageSceneHolder.current().getValue();
            UsageSnapshot snapshot = new UsageSnapshot(tenantId, userId, deptId, scene);
            context.attributes().put(SNAPSHOT_KEY, snapshot);
            ModelRetryContext retryContext = new ModelRetryContext();
            context.attributes().put(RETRY_CONTEXT_KEY, retryContext);
            ModelRetryContext.bind(retryContext);
            if (traceRecorder != null) {
                String traceId = TraceLogUtil.getTrackId();
                if (StringUtil.isNotBlank(traceId)) {
                    String spanId = UUID.randomUUID().toString().replaceAll("-", "");
                    long startMillis = System.currentTimeMillis();
                    TraceSpanState traceState = new TraceSpanState(traceId, spanId, startMillis, tenantId, userId, deptId, scene);
                    context.attributes().put(TRACE_STATE_KEY, traceState);
                }
            }
        } catch (Exception e) {
            logger.warn("model usage onRequest error, modelId={}", modelInfo.getModelId(), e);
        }
    }

    @Override
    public void onResponse(ChatModelResponseContext context) {
        try {
            UsageSnapshot snapshot = this.resolveSnapshot(context.attributes().get(SNAPSHOT_KEY));
            TokenUsage tokenUsage = context.chatResponse().tokenUsage();
            Integer inputTokens = tokenUsage == null ? null : tokenUsage.inputTokenCount();
            Integer outputTokens = tokenUsage == null ? null : tokenUsage.outputTokenCount();
            Integer totalTokens = tokenUsage == null ? null : tokenUsage.totalTokenCount();
            Integer cachedTokens = this.resolveCachedTokens(tokenUsage);
            ModelRetryContext retryContext = this.resolveRetryContext(context.attributes().get(RETRY_CONTEXT_KEY));
            ModelInfo actualModelInfo = retryContext.getActualModelInfo();
            ModelInfo usageModelInfo = actualModelInfo == null ? modelInfo : actualModelInfo;
            int retryCount = retryContext.getRetryCount();
            boolean fallbackFlag = retryContext.isFallback();
            recorder.record(usageModelInfo, snapshot, inputTokens, outputTokens, totalTokens, cachedTokens, retryCount, fallbackFlag);
            if (traceRecorder != null) {
                TraceSpanState traceState = this.resolveTraceState(context.attributes().get(TRACE_STATE_KEY));
                if (traceState != null) {
                    long latencyMs = System.currentTimeMillis() - traceState.getStartMillis();
                    traceRecorder.recordModelSpan(traceState, usageModelInfo, latencyMs, inputTokens, outputTokens,
                            retryCount, fallbackFlag, null);
                }
            }
        } catch (Exception e) {
            logger.warn("model usage onResponse error, modelId={}", modelInfo.getModelId(), e);
        }
    }

    @Override
    public void onError(ChatModelErrorContext context) {
        if (traceRecorder == null) {
            return;
        }
        try {
            TraceSpanState traceState = this.resolveTraceState(context.attributes().get(TRACE_STATE_KEY));
            if (traceState == null) {
                return;
            }
            ModelRetryContext retryContext = this.resolveRetryContext(context.attributes().get(RETRY_CONTEXT_KEY));
            ModelInfo actualModelInfo = retryContext.getActualModelInfo();
            ModelInfo errorModelInfo = actualModelInfo == null ? modelInfo : actualModelInfo;
            ModelErrorTypeEnum errorType = ModelErrorClassifier.classify(context.error());
            long latencyMs = System.currentTimeMillis() - traceState.getStartMillis();
            traceRecorder.recordModelSpan(traceState, errorModelInfo, latencyMs, null, null,
                    retryContext.getRetryCount(), retryContext.isFallback(), errorType.name());
        } catch (Exception e) {
            logger.warn("model trace onError error, modelId={}", modelInfo.getModelId(), e);
        }
    }

    /**
     * 解析会话快照，缺失时按系统调用兜底
     * @param value attributes中的快照
     * @return 会话快照
     */
    private UsageSnapshot resolveSnapshot(Object value) {
        if (value instanceof UsageSnapshot) {
            return (UsageSnapshot) value;
        }
        return new UsageSnapshot(null, null, null, ModelUsageSceneEnum.OTHER.getValue());
    }

    /**
     * 解析逻辑调用重试上下文
     * @param value attributes中的上下文
     * @return 重试上下文
     */
    private ModelRetryContext resolveRetryContext(Object value) {
        if (value instanceof ModelRetryContext retryContext) {
            return retryContext;
        }
        return new ModelRetryContext();
    }

    /**
     * 解析span起始状态，缺失时返回null
     * @param value attributes中的状态
     * @return span起始状态
     */
    private TraceSpanState resolveTraceState(Object value) {
        if (value instanceof TraceSpanState) {
            return (TraceSpanState) value;
        }
        return null;
    }

    /**
     * 提取缓存命中输入token，仅OpenAI协议用量携带，其余返回null
     * @param tokenUsage token用量
     * @return 缓存命中输入token
     */
    private Integer resolveCachedTokens(TokenUsage tokenUsage) {
        if (!(tokenUsage instanceof OpenAiTokenUsage openAiTokenUsage)) {
            return null;
        }
        OpenAiTokenUsage.InputTokensDetails inputTokensDetails = openAiTokenUsage.inputTokensDetails();
        if (inputTokensDetails == null) {
            return null;
        }
        return inputTokensDetails.cachedTokens();
    }
}
