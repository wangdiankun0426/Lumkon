package com.lumkon.test.llm;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.dto.ModelInfo;
import com.lumkon.common.bean.llm.entity.LlmTrace;
import com.lumkon.common.constant.DefaultBaseParam;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.TraceSpanTypeEnum;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.dao.llm.LlmTraceDao;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.common.bean.llm.TraceSpanState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
 * @since 2026-11-19 17:00:00
 * LLM调用链路span采集器的字段映射与批量落库测试
 */
public class ModelTraceRecorderTest {
    private ModelTraceRecorder modelTraceRecorder;
    private LlmTraceDao llmTraceDao;

    @BeforeEach
    void setUp() {
        modelTraceRecorder = new ModelTraceRecorder();
        llmTraceDao = mock(LlmTraceDao.class);
        ReflectionTestUtils.setField(modelTraceRecorder, "llmTraceDao", llmTraceDao);
    }

    @AfterEach
    void tearDown() {
        TraceLogUtil.removeTrackId();
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证成功模型span全字段映射正确，token转长整型且开始时间取快照时间戳
     */
    @Test
    void shouldRecordModelSpanSuccess() {
        long startMillis = System.currentTimeMillis() - 120L;
        TraceSpanState state = new TraceSpanState("trace1", "span1", startMillis, 103L, 201L, 5L, "AGENT_CHAT");
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        modelTraceRecorder.recordModelSpan(state, modelInfo, 120L, 10, 20, 2, true, null);
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao).insertBatch(batchCaptor.capture());
        List<LlmTrace> batch = batchCaptor.getValue();
        assertEquals(1, batch.size());
        LlmTrace trace = batch.get(0);
        assertEquals("trace1", trace.getTraceId());
        assertEquals("span1", trace.getSpanId());
        assertEquals(TraceSpanTypeEnum.MODEL.getValue(), trace.getSpanType());
        assertEquals(1L, trace.getModelId());
        assertEquals("gpt-test", trace.getModelName());
        assertEquals(1, trace.getStatus());
        assertNull(trace.getErrorType());
        assertEquals(2, trace.getRetryCount());
        assertEquals(1, trace.getFallbackFlag());
        assertEquals(10L, trace.getInputTokens());
        assertEquals(20L, trace.getOutputTokens());
        assertEquals(120L, trace.getLatencyMs());
        assertEquals(103L, trace.getTenantId());
        assertEquals(201L, trace.getUserId());
        assertEquals(5L, trace.getDeptId());
        assertEquals("AGENT_CHAT", trace.getScene());
        assertEquals(new Timestamp(startMillis), trace.getStartDt());
        assertEquals(201L, trace.getCreatedBy());
    }

    /**
     * 验证失败模型span状态为负一且错误分类落库，token缺失保持空值
     */
    @Test
    void shouldRecordModelSpanFailure() {
        long startMillis = System.currentTimeMillis();
        TraceSpanState state = new TraceSpanState("trace2", "span2", startMillis, 103L, 201L, 5L, "CHAT");
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        modelTraceRecorder.recordModelSpan(state, modelInfo, 80L, null, null, 0, false, "TIMEOUT");
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao).insertBatch(batchCaptor.capture());
        List<LlmTrace> batch = batchCaptor.getValue();
        LlmTrace trace = batch.get(0);
        assertEquals(-1, trace.getStatus());
        assertEquals("TIMEOUT", trace.getErrorType());
        assertNull(trace.getInputTokens());
        assertNull(trace.getOutputTokens());
        assertEquals(0, trace.getFallbackFlag());
    }

    /**
     * 验证快照缺失会话身份时按系统调用兜底，场景缺失归入其他
     */
    @Test
    void shouldFallbackToSystemIdentity() {
        long startMillis = System.currentTimeMillis();
        TraceSpanState state = new TraceSpanState("trace3", "span3", startMillis, null, null, null, null);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        modelTraceRecorder.recordModelSpan(state, modelInfo, 10L, null, null, 0, false, null);
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao).insertBatch(batchCaptor.capture());
        List<LlmTrace> batch = batchCaptor.getValue();
        LlmTrace trace = batch.get(0);
        assertEquals(DefaultBaseParam.SYSTEM_TENANT_ID, trace.getTenantId());
        assertEquals(DefaultBaseParam.SYSTEM_USER_ID, trace.getUserId());
        assertEquals(DefaultBaseParam.SYSTEM_DEPT_ID, trace.getDeptId());
        assertEquals(ModelUsageSceneEnum.OTHER.getValue(), trace.getScene());
    }

    /**
     * 验证快照为空或链路id为空或模型元数据为空时不采集，落库不被触发
     */
    @Test
    void shouldSkipModelSpanWithInvalidParam() {
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        modelTraceRecorder.recordModelSpan(null, modelInfo, 10L, null, null, 0, false, null);
        long startMillis = System.currentTimeMillis();
        TraceSpanState blankState = new TraceSpanState("", "span4", startMillis, 103L, 201L, 5L, "CHAT");
        modelTraceRecorder.recordModelSpan(blankState, modelInfo, 10L, null, null, 0, false, null);
        TraceSpanState state = new TraceSpanState("trace4", "span4", startMillis, 103L, 201L, 5L, "CHAT");
        modelTraceRecorder.recordModelSpan(state, null, 10L, null, null, 0, false, null);
        modelTraceRecorder.flush();
        verify(llmTraceDao, never()).insertBatch(anyList());
    }

    /**
     * 验证当前线程有链路追踪id时工具span入队，身份与场景取自当前会话
     */
    @Test
    void shouldRecordToolSpanWithTrackId() {
        TraceLogUtil.generateTrackId("toolTrace1");
        SessionHolder.setCurrentTenantId(103L);
        SessionHolder.setCurrentUserId(201L);
        SessionHolder.setCurrentDeptId(5L);
        modelTraceRecorder.recordToolSpan("searchKnowledge", 30L, null);
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao).insertBatch(batchCaptor.capture());
        List<LlmTrace> batch = batchCaptor.getValue();
        assertEquals(1, batch.size());
        LlmTrace trace = batch.get(0);
        assertEquals("toolTrace1", trace.getTraceId());
        assertNotNull(trace.getSpanId());
        assertEquals(TraceSpanTypeEnum.TOOL.getValue(), trace.getSpanType());
        assertEquals("searchKnowledge", trace.getToolName());
        assertEquals(1, trace.getStatus());
        assertEquals(0, trace.getRetryCount());
        assertEquals(0, trace.getFallbackFlag());
        assertEquals(30L, trace.getLatencyMs());
        assertEquals(103L, trace.getTenantId());
        assertEquals(201L, trace.getUserId());
        assertEquals(5L, trace.getDeptId());
    }

    /**
     * 验证当前线程无链路追踪id时工具span跳过，避免后台场景产生孤儿trace
     */
    @Test
    void shouldSkipToolSpanWithoutTrackId() {
        TraceLogUtil.removeTrackId();
        modelTraceRecorder.recordToolSpan("searchKnowledge", 30L, null);
        modelTraceRecorder.flush();
        verify(llmTraceDao, never()).insertBatch(anyList());
    }

    /**
     * 验证当前线程有链路追踪id时检索span入队，来源与身份场景字段映射正确
     */
    @Test
    void shouldRecordRetrieveSpanWithTrackId() {
        TraceLogUtil.generateTrackId("retrieveTrace1");
        SessionHolder.setCurrentTenantId(103L);
        SessionHolder.setCurrentUserId(201L);
        SessionHolder.setCurrentDeptId(5L);
        modelTraceRecorder.recordRetrieveSpan(ModelTraceRecorder.RETRIEVE_SOURCE_KB, 45L, null);
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao).insertBatch(batchCaptor.capture());
        List<LlmTrace> batch = batchCaptor.getValue();
        assertEquals(1, batch.size());
        LlmTrace trace = batch.get(0);
        assertEquals("retrieveTrace1", trace.getTraceId());
        assertNotNull(trace.getSpanId());
        assertEquals(TraceSpanTypeEnum.RETRIEVE.getValue(), trace.getSpanType());
        assertEquals("kb", trace.getRetrieveSource());
        assertNull(trace.getModelName());
        assertNull(trace.getToolName());
        assertEquals(1, trace.getStatus());
        assertNull(trace.getErrorType());
        assertEquals(0, trace.getRetryCount());
        assertEquals(0, trace.getFallbackFlag());
        assertNull(trace.getInputTokens());
        assertNull(trace.getOutputTokens());
        assertEquals(45L, trace.getLatencyMs());
        assertEquals(103L, trace.getTenantId());
        assertEquals(201L, trace.getUserId());
        assertEquals(5L, trace.getDeptId());
    }

    /**
     * 验证检索失败span状态为负一且错误分类落库
     */
    @Test
    void shouldRecordRetrieveSpanFailure() {
        TraceLogUtil.generateTrackId("retrieveTrace2");
        modelTraceRecorder.recordRetrieveSpan(ModelTraceRecorder.RETRIEVE_SOURCE_KG, 10L, "TIMEOUT");
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao).insertBatch(batchCaptor.capture());
        List<LlmTrace> batch = batchCaptor.getValue();
        LlmTrace trace = batch.get(0);
        assertEquals("kg", trace.getRetrieveSource());
        assertEquals(-1, trace.getStatus());
        assertEquals("TIMEOUT", trace.getErrorType());
    }

    /**
     * 验证无链路追踪id或检索来源为空时检索span跳过，避免后台场景产生孤儿trace
     */
    @Test
    void shouldSkipRetrieveSpanWithInvalidParam() {
        TraceLogUtil.removeTrackId();
        modelTraceRecorder.recordRetrieveSpan(ModelTraceRecorder.RETRIEVE_SOURCE_KB, 30L, null);
        TraceLogUtil.generateTrackId("retrieveTrace3");
        modelTraceRecorder.recordRetrieveSpan("", 30L, null);
        modelTraceRecorder.flush();
        verify(llmTraceDao, never()).insertBatch(anyList());
    }

    /**
     * 验证超过单批上限时按批拆分落库，五百条一批余数单独一批
     */
    @Test
    void shouldFlushInBatches() {
        TraceLogUtil.generateTrackId("toolTrace2");
        for (int i = 0; i < 501; i++) {
            modelTraceRecorder.recordToolSpan("tool" + i, 1L, null);
        }
        modelTraceRecorder.flush();
        ArgumentCaptor<List> batchCaptor = ArgumentCaptor.forClass(List.class);
        verify(llmTraceDao, times(2)).insertBatch(batchCaptor.capture());
        List<List> allBatch = batchCaptor.getAllValues();
        assertEquals(500, allBatch.get(0).size());
        assertEquals(1, allBatch.get(1).size());
    }

    /**
     * 验证过期清理按三十天保留期计算截止时间并委托DAO物理删除
     */
    @Test
    void shouldCleanExpiredByRetainDays() {
        when(llmTraceDao.deleteTraceExpired(any(Date.class))).thenReturn(5);
        modelTraceRecorder.cleanExpired();
        ArgumentCaptor<Date> expireCaptor = ArgumentCaptor.forClass(Date.class);
        verify(llmTraceDao).deleteTraceExpired(expireCaptor.capture());
        Date expireTime = expireCaptor.getValue();
        Date now = new Date();
        assertTrue(expireTime.before(now));
        long retainMillis = 30L * 24 * 60 * 60 * 1000;
        assertTrue(now.getTime() - expireTime.getTime() >= retainMillis - 60000L);
    }
}