package com.lumkon.test.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.llm.result.RetrieveResult;
import com.lumkon.llm.retrieve.IKbRetriever;
import com.lumkon.llm.retrieve.IKgRetriever;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.llm.tools.KnowledgeSearchTool;
import com.lumkon.llm.tools.UnifiedSearchTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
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
 * @since 2026-11-21 12:00:00
 * 知识库与知识图谱统一检索工具测试
 */
public class UnifiedSearchToolTest {
    private static final String MEMORY_ID = "space-1";
    private IKbRetriever kbRetrieve;
    private IKgRetriever kgRetrieve;
    private KnowledgeDao knowledgeDao;
    private KnowledgeSearchTool knowledgeSearchTool;
    private UnifiedSearchTool tool;

    @BeforeEach
    void setUp() {
        kbRetrieve = mock(IKbRetriever.class);
        kgRetrieve = mock(IKgRetriever.class);
        knowledgeDao = mock(KnowledgeDao.class);
        knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        UnifiedSearchTool singleton = new UnifiedSearchTool();
        ReflectionTestUtils.setField(singleton, "kbRetrieve", kbRetrieve);
        ReflectionTestUtils.setField(singleton, "kgRetrieve", kgRetrieve);
        ReflectionTestUtils.setField(singleton, "knowledgeDao", knowledgeDao);
        ReflectionTestUtils.setField(singleton, "knowledgeSearchTool", knowledgeSearchTool);
        List<Long> kbIds = List.of(10001L);
        List<Long> graphIds = List.of(10016L);
        tool = singleton.forAgent(kbIds, graphIds);
    }

    /**
     * 验证两路均有结果时图谱三元组前置文档块跟随，参考文档写入会话引用上下文，收尾禁再调提示齐全
     */
    @Test
    void shouldReturnGraphFirstThenKb() {
        List<String> triplets = List.of("北京大学-属于-高校");
        this.stubKg(triplets);
        List<Long> references = List.of(100L);
        this.stubKb(List.of("文档内容"), references);
        String answer = tool.searchUnified(MEMORY_ID, "北京大学属于什么");
        assertTrue(answer.startsWith("【知识图谱关系，共 1 条】"));
        int graphIndex = answer.indexOf("北京大学-属于-高校");
        int kbIndex = answer.indexOf("【知识库内容，共 1 条】");
        assertTrue(graphIndex >= 0);
        assertTrue(kbIndex > graphIndex);
        assertTrue(answer.contains("文档内容"));
        assertTrue(answer.endsWith("【检索结束。请基于以上内容回答，不要再次调用本工具】"));
        verify(knowledgeSearchTool).putReferences(MEMORY_ID, references);
    }

    /**
     * 验证图谱为空时只输出知识库段，不出现图谱段
     */
    @Test
    void shouldReturnOnlyKbWhenGraphEmpty() {
        this.stubKg(new ArrayList<>());
        this.stubKb(List.of("文档内容"), new ArrayList<>());
        String answer = tool.searchUnified(MEMORY_ID, "问题");
        assertFalse(answer.contains("知识图谱关系"));
        assertTrue(answer.contains("【知识库内容，共 1 条】"));
        assertTrue(answer.contains("文档内容"));
    }

    /**
     * 验证知识库为空时只输出图谱段，不写入引用上下文
     */
    @Test
    void shouldReturnOnlyGraphWhenKbEmpty() {
        this.stubKg(List.of("北京大学-属于-高校"));
        this.stubKb(new ArrayList<>(), new ArrayList<>());
        String answer = tool.searchUnified(MEMORY_ID, "问题");
        assertTrue(answer.contains("【知识图谱关系，共 1 条】"));
        assertFalse(answer.contains("知识库内容"));
        verify(knowledgeSearchTool, never()).putReferences(any(), anyList());
    }

    /**
     * 验证两路均为空时返回固定未找到文案
     */
    @Test
    void shouldReturnNotFoundWhenBothEmpty() {
        this.stubKg(new ArrayList<>());
        this.stubKb(new ArrayList<>(), new ArrayList<>());
        String answer = tool.searchUnified(MEMORY_ID, "问题");
        assertEquals("根据当前知识库与知识图谱，无法找到与您的问题相关的内容。", answer);
    }

    /**
     * 验证memoryId为空、查询为空、未同时绑定两路时守护拦截返回对应异常文案
     */
    @Test
    void shouldGuardInvalidParams() {
        String nullMemoryAnswer = tool.searchUnified(null, "问题");
        assertEquals("检索异常:memoryId为空", nullMemoryAnswer);
        String blankQueryAnswer = tool.searchUnified(MEMORY_ID, " ");
        assertEquals("检索异常:搜索关键词不能为空", blankQueryAnswer);
        UnifiedSearchTool unbound = tool.forAgent(new ArrayList<>(), new ArrayList<>());
        String unboundAnswer = unbound.searchUnified(MEMORY_ID, "问题");
        assertEquals("检索异常:当前Agent未同时关联知识库与知识图谱", unboundAnswer);
    }

    /**
     * 验证检索抛异常时返回中文异常文案不向模型抛错
     */
    @Test
    void shouldReturnErrorOnException() {
        this.stubKg(List.of("北京大学-属于-高校"));
        KnowledgeResult knowledge = new KnowledgeResult();
        when(knowledgeDao.queryKnowledge(any())).thenReturn(knowledge);
        when(kbRetrieve.retrieve(anyString(), anyList(), any(KnowledgeResult.class))).thenThrow(new RuntimeException("elasticsearch down"));
        String answer = tool.searchUnified(MEMORY_ID, "问题");
        assertEquals("抱歉，统一知识检索过程中出现异常", answer);
    }

    /**
     * 打桩图谱检索结果
     * @param triplets 三元组列表
     */
    private void stubKg(List<String> triplets) {
        ResultData<List<String>> result = new ResultData<>();
        result.setCode(ResultData.OK);
        result.setData(triplets);
        when(kgRetrieve.retrieve(anyString(), anyList())).thenReturn(result);
    }

    /**
     * 打桩知识库检索结果与库配置
     * @param contents 文档内容列表
     * @param references 参考文档id列表
     */
    private void stubKb(List<String> contents, List<Long> references) {
        KnowledgeResult knowledge = new KnowledgeResult();
        when(knowledgeDao.queryKnowledge(any())).thenReturn(knowledge);
        RetrieveResult retrieveResult = new RetrieveResult();
        retrieveResult.setContents(contents);
        retrieveResult.setReferences(references);
        when(kbRetrieve.retrieve(anyString(), anyList(), any(KnowledgeResult.class))).thenReturn(retrieveResult);
    }
}