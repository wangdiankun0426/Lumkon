package com.lumkon.llm.trace;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.TraceSpanState;
import com.lumkon.common.bean.llm.dto.ModelInfo;
import com.lumkon.common.bean.llm.entity.LlmTrace;
import com.lumkon.common.constant.DefaultBaseParam;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.TraceSpanTypeEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.dao.llm.LlmTraceDao;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路span采集器
 * 调用线程入队、定时批量落库，采集失败不影响模型主链路
 */
@Component
public class ModelTraceRecorder {

    private final static Logger logger = LoggerFactory.getLogger(ModelTraceRecorder.class);

    /**
     * 内存队列容量
     */
    private static final int QUEUE_CAPACITY = 20000;

    /**
     * 单批落库条数
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 队列丢弃告警最小间隔毫秒
     */
    private static final long DROP_WARN_INTERVAL_MS = 60000L;

    /**
     * span明细保留天数
     */
    private static final int RETAIN_DAYS = 30;

    /**
     * 检索来源：知识库
     */
    public static final String RETRIEVE_SOURCE_KB = "kb";

    /**
     * 检索来源：知识图谱
     */
    public static final String RETRIEVE_SOURCE_KG = "kg";

    /**
     * 检索来源：社区报告
     */
    public static final String RETRIEVE_SOURCE_COMMUNITY = "community";

    @Autowired
    private LlmTraceDao llmTraceDao;

    private final BlockingQueue<LlmTrace> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);

    /**
     * 上次队列丢弃告警时间
     */
    private final AtomicLong lastDropWarnTime = new AtomicLong(0L);

    /**
     * 采集一条模型调用span
     * @param state 调用起始状态快照
     * @param modelInfo 实际目标模型元数据
     * @param latencyMs 耗时毫秒
     * @param inputTokens 输入token
     * @param outputTokens 输出token
     * @param retryCount 重试次数
     * @param fallbackFlag 是否经降级
     * @param errorType 错误分类编码，成功传null
     */
    public void recordModelSpan(TraceSpanState state, ModelInfo modelInfo, long latencyMs, Integer inputTokens,
                                Integer outputTokens, int retryCount, boolean fallbackFlag, String errorType) {
        if (state == null || StringUtil.isBlank(state.getTraceId()) || modelInfo == null) {
            return;
        }
        try {
            LlmTrace trace = this.createBaseTrace(state);
            trace.setSpanType(TraceSpanTypeEnum.MODEL.getValue());
            trace.setModelId(modelInfo.getModelId());
            trace.setModelName(modelInfo.getModelName());
            trace.setStatus(errorType == null ? 1 : -1);
            trace.setErrorType(errorType);
            trace.setRetryCount(retryCount);
            trace.setFallbackFlag(fallbackFlag ? 1 : 0);
            trace.setInputTokens(inputTokens == null ? null : inputTokens.longValue());
            trace.setOutputTokens(outputTokens == null ? null : outputTokens.longValue());
            trace.setLatencyMs(latencyMs);
            this.offerSpan(trace);
        } catch (Exception e) {
            logger.warn("record model span error, traceId={}", state.getTraceId(), e);
        }
    }

    /**
     * 采集一条工具调用span，当前线程无链路追踪id时跳过
     * @param toolName 工具名称
     * @param latencyMs 耗时毫秒
     * @param errorType 错误分类编码，成功传null
     */
    public void recordToolSpan(String toolName, long latencyMs, String errorType) {
        if (StringUtil.isBlank(toolName)) {
            return;
        }
        String traceId = TraceLogUtil.getTrackId();
        if (StringUtil.isBlank(traceId)) {
            return;
        }
        try {
            long startMillis = System.currentTimeMillis() - latencyMs;
            String spanId = UUID.randomUUID().toString().replaceAll("-", "");
            Long tenantId = SessionHolder.getCurrentTenantId();
            Long userId = SessionHolder.getCurrentUserId();
            Long deptId = SessionHolder.getCurrentDeptId();
            String scene = ModelUsageSceneHolder.current().getValue();
            TraceSpanState state = new TraceSpanState(traceId, spanId, startMillis, tenantId, userId, deptId, scene);
            LlmTrace trace = this.createBaseTrace(state);
            trace.setSpanType(TraceSpanTypeEnum.TOOL.getValue());
            trace.setToolName(toolName);
            trace.setStatus(errorType == null ? 1 : -1);
            trace.setErrorType(errorType);
            trace.setRetryCount(0);
            trace.setFallbackFlag(0);
            trace.setLatencyMs(latencyMs);
            this.offerSpan(trace);
        } catch (Exception e) {
            logger.warn("record tool span error, traceId={}, toolName={}", traceId, toolName, e);
        }
    }

    /**
     * 采集一条知识检索span，当前线程无链路追踪id时跳过
     * @param retrieveSource 检索来源，kb知识库或kg知识图谱
     * @param latencyMs 耗时毫秒
     * @param errorType 错误分类编码，成功传null
     */
    public void recordRetrieveSpan(String retrieveSource, long latencyMs, String errorType) {
        if (StringUtil.isBlank(retrieveSource)) {
            return;
        }
        String traceId = TraceLogUtil.getTrackId();
        if (StringUtil.isBlank(traceId)) {
            return;
        }
        try {
            long startMillis = System.currentTimeMillis() - latencyMs;
            String spanId = UUID.randomUUID().toString().replaceAll("-", "");
            Long tenantId = SessionHolder.getCurrentTenantId();
            Long userId = SessionHolder.getCurrentUserId();
            Long deptId = SessionHolder.getCurrentDeptId();
            String scene = ModelUsageSceneHolder.current().getValue();
            TraceSpanState state = new TraceSpanState(traceId, spanId, startMillis, tenantId, userId, deptId, scene);
            LlmTrace trace = this.createBaseTrace(state);
            trace.setSpanType(TraceSpanTypeEnum.RETRIEVE.getValue());
            trace.setRetrieveSource(retrieveSource);
            trace.setStatus(errorType == null ? 1 : -1);
            trace.setErrorType(errorType);
            trace.setRetryCount(0);
            trace.setFallbackFlag(0);
            trace.setLatencyMs(latencyMs);
            this.offerSpan(trace);
        } catch (Exception e) {
            logger.warn("record retrieve span error, traceId={}, retrieveSource={}", traceId, retrieveSource, e);
        }
    }

    /**
     * 将队列span批量落库
     */
    public void flush() {
        if (queue.isEmpty()) {
            return;
        }
        List<LlmTrace> buffer = new ArrayList<>();
        queue.drainTo(buffer);
        if (buffer.isEmpty()) {
            return;
        }
        for (int from = 0; from < buffer.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, buffer.size());
            List<LlmTrace> batch = buffer.subList(from, to);
            try {
                llmTraceDao.insertBatch(batch);
            } catch (Exception e) {
                logger.error("flush llm trace error, batchSize={}", batch.size(), e);
            }
        }
        logger.info("flush llm trace success, size={}", buffer.size());
    }

    /**
     * 物理删除超过保留期的span明细
     */
    public void cleanExpired() {
        Timestamp expireTime = Timestamp.valueOf(LocalDateTime.now().minusDays(RETAIN_DAYS));
        int count = llmTraceDao.deleteTraceExpired(expireTime);
        logger.info("cleanExpired llm trace finished, count={}", count);
    }

    /**
     * 停机前尽量落库，避免队列数据丢失
     */
    @PreDestroy
    public void onDestroy() {
        try {
            this.flush();
            queue.clear();
        } catch (Exception e) {
            logger.warn("destroy flush llm trace error", e);
        }
    }

    /**
     * 构建span基础字段，会话缺失按系统调用兜底
     * @param state 调用起始状态快照
     * @return span明细
     */
    private LlmTrace createBaseTrace(TraceSpanState state) {
        Long tenantId = state.getTenantId() == null ? DefaultBaseParam.SYSTEM_TENANT_ID : state.getTenantId();
        Long userId = state.getUserId() == null ? DefaultBaseParam.SYSTEM_USER_ID : state.getUserId();
        Long deptId = state.getDeptId() == null ? DefaultBaseParam.SYSTEM_DEPT_ID : state.getDeptId();
        String scene = state.getScene() == null ? ModelUsageSceneEnum.OTHER.getValue() : state.getScene();
        LlmTrace trace = new LlmTrace();
        trace.setTenantId(tenantId);
        trace.setUserId(userId);
        trace.setDeptId(deptId);
        trace.setTraceId(state.getTraceId());
        trace.setSpanId(state.getSpanId());
        trace.setScene(scene);
        trace.setStartDt(new Timestamp(state.getStartMillis()));
        trace.setCreatedBy(userId);
        trace.setUpdatedBy(userId);
        return trace;
    }

    /**
     * 队列满时限频告警
     */
    private void warnDrop() {
        long now = System.currentTimeMillis();
        long last = lastDropWarnTime.get();
        if (now - last > DROP_WARN_INTERVAL_MS && lastDropWarnTime.compareAndSet(last, now)) {
            logger.warn("llm trace queue is full, drop record, queueSize={}", QUEUE_CAPACITY);
        }
    }

    /**
     * span入队，队列满时告警丢弃
     * @param trace span明细
     */
    private void offerSpan(LlmTrace trace) {
        if (!queue.offer(trace)) {
            this.warnDrop();
        }
    }
}
