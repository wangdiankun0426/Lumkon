package com.lumkon.test.kg;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kg.entity.KgCommunity;
import com.lumkon.kg.retrieve.KgCommunityRetrieve;
import com.lumkon.kg.store.KgCommunityVectorStore;
import com.lumkon.llm.trace.ModelTraceRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 16:00:00
 * 社区报告召回的格式化与检索span上报测试
 */
public class KgCommunityRetrieveTest {
    private KgCommunityRetrieve kgCommunityRetrieve;
    private KgCommunityVectorStore kgCommunityVectorStore;
    private ModelTraceRecorder modelTraceRecorder;

    @BeforeEach
    void setUp() {
        kgCommunityRetrieve = new KgCommunityRetrieve();
        kgCommunityVectorStore = mock(KgCommunityVectorStore.class);
        modelTraceRecorder = mock(ModelTraceRecorder.class);
        ReflectionTestUtils.setField(kgCommunityRetrieve, "kgCommunityVectorStore", kgCommunityVectorStore);
        ReflectionTestUtils.setField(kgCommunityRetrieve, "modelTraceRecorder", modelTraceRecorder);
    }

    /**
     * 验证命中报告按社区标题格式化输出，空标题兜底未命名社区，空报告行被跳过，span按成功上报
     */
    @Test
    void shouldFormatReportsAndSkipBlank() {
        KgCommunity named = buildCommunity(1L, "供应链主题", "核心实体围绕采购与物流展开。");
        KgCommunity unnamed = buildCommunity(2L, null, "另一社区综述。");
        KgCommunity blank = buildCommunity(3L, "空报告社区", null);
        List<KgCommunity> hits = List.of(named, unnamed, blank);
        when(kgCommunityVectorStore.semanticSearch(anyString(), any(), anyInt())).thenReturn(hits);
        ResultData<List<String>> result = kgCommunityRetrieve.retrieve("整体脉络是什么", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(2, result.getData().size());
        assertEquals("【社区：供应链主题】\n核心实体围绕采购与物流展开。", result.getData().get(0));
        assertEquals("【社区：未命名社区】\n另一社区综述。", result.getData().get(1));
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_COMMUNITY), anyLong(), isNull());
    }

    /**
     * 验证语义检索无命中时返回空列表，span仍按成功上报
     */
    @Test
    void shouldReturnEmptyOnNoHit() {
        when(kgCommunityVectorStore.semanticSearch(anyString(), any(), anyInt())).thenReturn(new ArrayList<>());
        ResultData<List<String>> result = kgCommunityRetrieve.retrieve("整体脉络是什么", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertTrue(result.getData().isEmpty());
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_COMMUNITY), anyLong(), isNull());
    }

    /**
     * 验证检索异常时返回空列表不抛出，span携带错误分类上报
     */
    @Test
    void shouldRecordErrorSpanOnException() {
        when(kgCommunityVectorStore.semanticSearch(anyString(), any(), anyInt())).thenThrow(new RuntimeException("elasticsearch down"));
        ResultData<List<String>> result = kgCommunityRetrieve.retrieve("整体脉络是什么", List.of(1L));
        assertEquals(ResultData.OK, result.getCode());
        assertTrue(result.getData().isEmpty());
        verify(modelTraceRecorder).recordRetrieveSpan(eq(ModelTraceRecorder.RETRIEVE_SOURCE_COMMUNITY), anyLong(), eq("UNKNOWN"));
    }

    /**
     * 验证问题为空或图谱列表为空时守护直接返回，不触达存储也不上报span
     */
    @Test
    void shouldSkipGuardedRetrieve() {
        ResultData<List<String>> blankResult = kgCommunityRetrieve.retrieve("", List.of(1L));
        assertEquals(ResultData.OK, blankResult.getCode());
        assertTrue(blankResult.getData().isEmpty());
        ResultData<List<String>> emptyGraphResult = kgCommunityRetrieve.retrieve("整体脉络是什么", new ArrayList<>());
        assertEquals(ResultData.OK, emptyGraphResult.getCode());
        assertTrue(emptyGraphResult.getData().isEmpty());
        verifyNoInteractions(kgCommunityVectorStore, modelTraceRecorder);
    }

    /**
     * 构造社区报告
     * @param id 报告id
     * @param title 社区主题名
     * @param report 综述报告
     * @return 社区报告
     */
    private KgCommunity buildCommunity(Long id, String title, String report) {
        KgCommunity community = new KgCommunity();
        community.setId(id);
        community.setTitle(title);
        community.setReport(report);
        return community;
    }
}