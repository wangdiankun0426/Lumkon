package com.lumkon.test.kb;

import com.lumkon.common.bean.kb.entity.KbEvalRun;
import com.lumkon.common.bean.kb.entity.KbEvalRunItem;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.enums.EvalRunStatusEnum;
import com.lumkon.dao.kb.KbEvalRunDao;
import com.lumkon.dao.kb.KbEvalRunItemDao;
import com.lumkon.kb.eval.KbEvalRunner;
import com.lumkon.kb.retrieve.KbRetrieve;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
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
 * @since 2026-11-20 16:00:00
 * 检索评估异步执行器的指标计算与终态测试
 */
public class KbEvalRunnerTest {
    private KbEvalRunner kbEvalRunner;
    private KbRetrieve kbRetrieve;
    private KbEvalRunDao kbEvalRunDao;
    private KbEvalRunItemDao kbEvalRunItemDao;

    @BeforeEach
    void setUp() {
        kbEvalRunner = new KbEvalRunner();
        kbRetrieve = mock(KbRetrieve.class);
        kbEvalRunDao = mock(KbEvalRunDao.class);
        kbEvalRunItemDao = mock(KbEvalRunItemDao.class);
        ReflectionTestUtils.setField(kbEvalRunner, "kbRetrieve", kbRetrieve);
        ReflectionTestUtils.setField(kbEvalRunner, "kbEvalRunDao", kbEvalRunDao);
        ReflectionTestUtils.setField(kbEvalRunner, "kbEvalRunItemDao", kbEvalRunItemDao);
    }

    /**
     * 验证三题混合命中场景的逐题指标与汇总指标
     * 题一排名5、9、3期望9与7首命中第2位rr为0.5，题二期望8未命中rr为0，题三排名7期望7首命中第1位rr为1，
     * 汇总命中2题命中率0.6667、MRR为0.5，终态成功且耗时非空
     */
    @Test
    void shouldComputeHitRateAndMrr() {
        List<KbEvalItemResult> items = buildThreeItems();
        KnowledgeResult knowledge = new KnowledgeResult();
        List<Long> kbIds = List.of(1L);
        when(kbRetrieve.retrieveDocRanking(eq("问题一"), anyList(), any(KnowledgeResult.class))).thenReturn(List.of(5L, 9L, 3L));
        when(kbRetrieve.retrieveDocRanking(eq("问题二"), anyList(), any(KnowledgeResult.class))).thenReturn(List.of(5L, 9L));
        when(kbRetrieve.retrieveDocRanking(eq("问题三"), anyList(), any(KnowledgeResult.class))).thenReturn(List.of(7L));
        kbEvalRunner.execute(1021L, items, kbIds, knowledge);
        ArgumentCaptor<KbEvalRunItem> itemCaptor = ArgumentCaptor.forClass(KbEvalRunItem.class);
        verify(kbEvalRunItemDao, times(3)).insertDB(itemCaptor.capture());
        KbEvalRunItem first = itemCaptor.getAllValues().get(0);
        assertEquals(1, first.getHit());
        assertEquals(2, first.getFirstHitRank());
        assertEquals(0.5, first.getRr());
        assertEquals("5,9,3", first.getRetrievedDocIds());
        assertNull(first.getErrorMsg());
        KbEvalRunItem second = itemCaptor.getAllValues().get(1);
        assertEquals(0, second.getHit());
        assertNull(second.getFirstHitRank());
        assertEquals(0.0, second.getRr());
        KbEvalRunItem third = itemCaptor.getAllValues().get(2);
        assertEquals(1, third.getHit());
        assertEquals(1, third.getFirstHitRank());
        assertEquals(1.0, third.getRr());
        ArgumentCaptor<KbEvalRun> runCaptor = ArgumentCaptor.forClass(KbEvalRun.class);
        verify(kbEvalRunDao, times(4)).updateDBById(runCaptor.capture());
        KbEvalRun finish = runCaptor.getAllValues().get(3);
        assertEquals(EvalRunStatusEnum.SUCCESS.getValue(), finish.getStatus());
        assertEquals(2, finish.getHitCount());
        assertEquals(0.6667, finish.getHitRate());
        assertEquals(0.5, finish.getMrr());
        assertNotNull(finish.getDurationMs());
    }

    /**
     * 验证单题召回异常时记录错误信息并继续后续题目，异常题按未命中计入汇总
     */
    @Test
    void shouldContinueOnItemError() {
        List<KbEvalItemResult> items = new ArrayList<>();
        KbEvalItemResult first = buildItem("问题一", "9");
        items.add(first);
        KbEvalItemResult second = buildItem("问题二", "7");
        items.add(second);
        KnowledgeResult knowledge = new KnowledgeResult();
        List<Long> kbIds = List.of(1L);
        when(kbRetrieve.retrieveDocRanking(eq("问题一"), anyList(), any(KnowledgeResult.class))).thenThrow(new RuntimeException("elasticsearch down"));
        when(kbRetrieve.retrieveDocRanking(eq("问题二"), anyList(), any(KnowledgeResult.class))).thenReturn(List.of(7L));
        kbEvalRunner.execute(1021L, items, kbIds, knowledge);
        ArgumentCaptor<KbEvalRunItem> itemCaptor = ArgumentCaptor.forClass(KbEvalRunItem.class);
        verify(kbEvalRunItemDao, times(2)).insertDB(itemCaptor.capture());
        KbEvalRunItem errorItem = itemCaptor.getAllValues().get(0);
        assertEquals(0, errorItem.getHit());
        assertEquals(0.0, errorItem.getRr());
        assertEquals("elasticsearch down", errorItem.getErrorMsg());
        ArgumentCaptor<KbEvalRun> runCaptor = ArgumentCaptor.forClass(KbEvalRun.class);
        verify(kbEvalRunDao, times(3)).updateDBById(runCaptor.capture());
        KbEvalRun finish = runCaptor.getAllValues().get(2);
        assertEquals(EvalRunStatusEnum.SUCCESS.getValue(), finish.getStatus());
        assertEquals(1, finish.getHitCount());
        assertEquals(0.5, finish.getHitRate());
        assertEquals(0.5, finish.getMrr());
    }

    /**
     * 验证明细落库异常等灾难故障时运行终态置为失败并记录错误信息
     */
    @Test
    void shouldMarkFailedOnCatastrophicError() {
        List<KbEvalItemResult> items = new ArrayList<>();
        KbEvalItemResult first = buildItem("问题一", "9");
        items.add(first);
        KnowledgeResult knowledge = new KnowledgeResult();
        List<Long> kbIds = List.of(1L);
        when(kbRetrieve.retrieveDocRanking(anyString(), anyList(), any(KnowledgeResult.class))).thenReturn(List.of(9L));
        when(kbEvalRunItemDao.insertDB(any(KbEvalRunItem.class))).thenThrow(new RuntimeException("db down"));
        kbEvalRunner.execute(1021L, items, kbIds, knowledge);
        ArgumentCaptor<KbEvalRun> runCaptor = ArgumentCaptor.forClass(KbEvalRun.class);
        verify(kbEvalRunDao).updateDBById(runCaptor.capture());
        KbEvalRun failed = runCaptor.getValue();
        assertEquals(EvalRunStatusEnum.FAILED.getValue(), failed.getStatus());
        assertEquals("db down", failed.getErrorMsg());
        assertNotNull(failed.getDurationMs());
    }

    /**
     * 验证运行id为空或题目为空时直接跳过，不触达召回与数据库
     */
    @Test
    void shouldSkipGuardedExecute() {
        KnowledgeResult knowledge = new KnowledgeResult();
        List<Long> kbIds = List.of(1L);
        List<KbEvalItemResult> items = buildThreeItems();
        kbEvalRunner.execute(null, items, kbIds, knowledge);
        kbEvalRunner.execute(1021L, new ArrayList<>(), kbIds, knowledge);
        verifyNoInteractions(kbRetrieve, kbEvalRunDao, kbEvalRunItemDao);
    }

    /**
     * 构造三道题目
     * @return 题目列表
     */
    private List<KbEvalItemResult> buildThreeItems() {
        List<KbEvalItemResult> items = new ArrayList<>();
        KbEvalItemResult first = buildItem("问题一", "9,7");
        items.add(first);
        KbEvalItemResult second = buildItem("问题二", "8");
        items.add(second);
        KbEvalItemResult third = buildItem("问题三", "7");
        items.add(third);
        return items;
    }

    /**
     * 构造单道题目
     * @param question 问题
     * @param expectDocIds 期望文档id串
     * @return 题目结果
     */
    private KbEvalItemResult buildItem(String question, String expectDocIds) {
        KbEvalItemResult item = new KbEvalItemResult();
        item.setQuestion(question);
        item.setExpectDocIds(expectDocIds);
        return item;
    }
}