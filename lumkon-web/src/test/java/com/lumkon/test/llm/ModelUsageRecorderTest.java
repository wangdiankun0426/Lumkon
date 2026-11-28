package com.lumkon.test.llm;

import com.lumkon.common.bean.llm.dto.ModelInfo;
import com.lumkon.common.bean.llm.dto.UsageSnapshot;
import com.lumkon.common.bean.llm.entity.ModelUsage;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.dao.llm.ModelUsageDao;
import com.lumkon.llm.usage.ModelUsageRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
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
 * @since 2026-11-20 15:00:00
 * 模型用量落库补单价快照测试
 */
public class ModelUsageRecorderTest {
    private ModelUsageRecorder recorder;
    private ModelUsageDao modelUsageDao;
    private ModelDao modelDao;

    @BeforeEach
    void setUp() {
        recorder = new ModelUsageRecorder();
        modelUsageDao = mock(ModelUsageDao.class);
        modelDao = mock(ModelDao.class);
        ReflectionTestUtils.setField(recorder, "modelUsageDao", modelUsageDao);
        ReflectionTestUtils.setField(recorder, "modelDao", modelDao);
    }

    /**
     * 验证落库前按模型补当时单价与缓存单价快照，同模型多条用量只查一次价格
     */
    @Test
    void shouldFillPriceSnapshotOnFlush() {
        ModelResult modelResult = new ModelResult();
        modelResult.setId(1L);
        modelResult.setInputPrice(new BigDecimal("2.0000"));
        modelResult.setOutputPrice(new BigDecimal("6.0000"));
        modelResult.setCacheInputPrice(new BigDecimal("0.4000"));
        List<ModelResult> modelList = List.of(modelResult);
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(modelList);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        UsageSnapshot snapshot = new UsageSnapshot(103L, 201L, 301L, "CHAT");
        recorder.record(modelInfo, snapshot, 10, 20, 30, null, 0, false);
        recorder.record(modelInfo, snapshot, 11, 21, 32, null, 0, false);
        recorder.flush();
        ArgumentCaptor<ModelQuery> queryCaptor = ArgumentCaptor.forClass(ModelQuery.class);
        verify(modelDao).queryModelList(queryCaptor.capture());
        ModelQuery priceQuery = queryCaptor.getValue();
        List<Long> expectedIds = List.of(1L);
        assertEquals(expectedIds, priceQuery.getIds());
        ArgumentCaptor<List<ModelUsage>> usageCaptor = ArgumentCaptor.forClass(List.class);
        verify(modelUsageDao).insertBatch(usageCaptor.capture());
        List<ModelUsage> usageList = usageCaptor.getValue();
        assertEquals(2, usageList.size());
        for (ModelUsage usage : usageList) {
            BigDecimal inputPrice = usage.getInputPrice();
            BigDecimal outputPrice = usage.getOutputPrice();
            BigDecimal cacheInputPrice = usage.getCacheInputPrice();
            assertEquals(0, inputPrice.compareTo(new BigDecimal("2")));
            assertEquals(0, outputPrice.compareTo(new BigDecimal("6")));
            assertEquals(0, cacheInputPrice.compareTo(new BigDecimal("0.4")));
        }
    }

    /**
     * 验证缓存命中token随用量落库，未携带缓存用量的记录该列为空
     */
    @Test
    void shouldPersistCachedTokens() {
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(List.of());
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        UsageSnapshot snapshot = new UsageSnapshot(103L, 201L, 301L, "CHAT");
        recorder.record(modelInfo, snapshot, 100, 20, 120, 60, 0, false);
        recorder.record(modelInfo, snapshot, 10, 20, 30, null, 0, false);
        recorder.flush();
        ArgumentCaptor<List<ModelUsage>> usageCaptor = ArgumentCaptor.forClass(List.class);
        verify(modelUsageDao).insertBatch(usageCaptor.capture());
        List<ModelUsage> usageList = usageCaptor.getValue();
        assertEquals(2, usageList.size());
        assertEquals(60, usageList.get(0).getCachedTokens());
        assertNull(usageList.get(1).getCachedTokens());
    }

    /**
     * 验证模型已删除查不到价格时快照为空且用量照常落库
     */
    @Test
    void shouldKeepNullPriceWhenModelMissing() {
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(List.of());
        ModelInfo modelInfo = new ModelInfo(9L, "deleted-model", 2L, 1);
        UsageSnapshot snapshot = new UsageSnapshot(103L, 201L, 301L, "CHAT");
        recorder.record(modelInfo, snapshot, 10, 20, 30, null, 0, false);
        recorder.flush();
        ArgumentCaptor<List<ModelUsage>> usageCaptor = ArgumentCaptor.forClass(List.class);
        verify(modelUsageDao).insertBatch(usageCaptor.capture());
        List<ModelUsage> usageList = usageCaptor.getValue();
        ModelUsage usage = usageList.get(0);
        assertNull(usage.getInputPrice());
        assertNull(usage.getOutputPrice());
        assertNull(usage.getCacheInputPrice());
    }

    /**
     * 验证价格查询异常不阻断用量落库，快照为空按零成本处理
     */
    @Test
    void shouldFlushWhenPriceQueryFails() {
        when(modelDao.queryModelList(any(ModelQuery.class))).thenThrow(new RuntimeException("db down"));
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        UsageSnapshot snapshot = new UsageSnapshot(103L, 201L, 301L, "CHAT");
        recorder.record(modelInfo, snapshot, 10, 20, 30, null, 0, false);
        recorder.flush();
        ArgumentCaptor<List<ModelUsage>> usageCaptor = ArgumentCaptor.forClass(List.class);
        verify(modelUsageDao).insertBatch(usageCaptor.capture());
        List<ModelUsage> usageList = usageCaptor.getValue();
        ModelUsage usage = usageList.get(0);
        assertNull(usage.getInputPrice());
        assertNull(usage.getOutputPrice());
    }

    /**
     * 验证限流拒绝记录同样补单价快照，落库链路全覆盖
     */
    @Test
    void shouldFillPriceForRateLimitedRecord() {
        ModelResult modelResult = new ModelResult();
        modelResult.setId(1L);
        modelResult.setInputPrice(new BigDecimal("1.5000"));
        List<ModelResult> modelList = List.of(modelResult);
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(modelList);
        ModelInfo modelInfo = new ModelInfo(1L, "gpt-test", 2L, 1);
        UsageSnapshot snapshot = new UsageSnapshot(103L, 201L, 301L, "CHAT");
        recorder.recordRateLimited(modelInfo, snapshot);
        recorder.flush();
        ArgumentCaptor<List<ModelUsage>> usageCaptor = ArgumentCaptor.forClass(List.class);
        verify(modelUsageDao).insertBatch(usageCaptor.capture());
        List<ModelUsage> usageList = usageCaptor.getValue();
        ModelUsage usage = usageList.get(0);
        BigDecimal inputPrice = usage.getInputPrice();
        assertEquals(0, inputPrice.compareTo(new BigDecimal("1.5")));
        assertNull(usage.getOutputPrice());
        assertEquals(1, usage.getRateLimitFlag());
    }

    /**
     * 验证空队列落库不触发价格查询与批量写入
     */
    @Test
    void shouldSkipEmptyQueue() {
        recorder.flush();
        verify(modelDao, never()).queryModelList(any());
        verify(modelUsageDao, never()).insertBatch(anyList());
    }
}
