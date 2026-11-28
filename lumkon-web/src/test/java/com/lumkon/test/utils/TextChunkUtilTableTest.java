package com.lumkon.test.utils;

import com.lumkon.common.utils.TextChunkUtil;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 12:00:00
 * 分块表格原子保留测试
 */
public class TextChunkUtilTableTest {

    /**
     * 验证小表整块输出不被切断，标题随表段，表内井号不被清洗
     */
    @Test
    void shouldKeepSmallTableAtomic() {
        String content = "【表格：Sheet1】\n| A | B |\n| --- | --- |\n| #1 | 2 |\n";
        List<String> chunks = TextChunkUtil.handleChunk(content, 250, null);
        assertEquals(1, chunks.size());
        String chunk = chunks.get(0);
        assertTrue(chunk.startsWith("【表格：Sheet1】"));
        assertTrue(chunk.contains("| A | B |"));
        assertTrue(chunk.contains("| #1 | 2 |"));
    }

    /**
     * 验证超长表按数据行组切分，每组重复标题表头分隔行，全部数据行不丢失
     */
    @Test
    void shouldSplitLargeTableByRowGroups() {
        StringBuilder content = new StringBuilder();
        content.append("【表格：T】\n| A | B |\n| --- | --- |\n");
        for (int i = 1; i <= 10; i++) {
            String index = i < 10 ? "0" + i : String.valueOf(i);
            content.append("| r").append(index).append(" | v").append(index).append(" |\n");
        }
        List<String> chunks = TextChunkUtil.handleChunk(content.toString(), 60, null);
        assertTrue(chunks.size() > 1);
        String joined = String.join("\n", chunks);
        for (String chunk : chunks) {
            assertTrue(chunk.startsWith("【表格：T】"));
            assertTrue(chunk.contains("| A | B |"));
            assertTrue(chunk.contains("| --- | --- |"));
        }
        for (int i = 1; i <= 10; i++) {
            String index = i < 10 ? "0" + i : String.valueOf(i);
            String row = "| r" + index + " | v" + index + " |";
            assertTrue(joined.contains(row));
        }
    }

    /**
     * 验证文本与表格混排时按原文顺序输出，前文表格后文各自成块
     */
    @Test
    void shouldPreserveMixedOrder() {
        String content = "前文段落。\n\n【表格：T】\n| A |\n| --- |\n| 1 |\n\n后文段落。";
        List<String> chunks = TextChunkUtil.handleChunk(content, 250, null);
        assertEquals(3, chunks.size());
        assertEquals("前文段落。", chunks.get(0));
        assertTrue(chunks.get(1).startsWith("【表格：T】"));
        assertTrue(chunks.get(1).contains("| 1 |"));
        assertEquals("后文段落。", chunks.get(2));
    }

    /**
     * 验证纯文本短段落按原段落策略合并为一块，连续换行清洗为单换行，默认参数生效
     */
    @Test
    void shouldKeepPlainTextBehavior() {
        String content = "第一段\n\n第二段";
        List<String> chunks = TextChunkUtil.handleChunk(content, null, null);
        assertEquals(1, chunks.size());
        assertEquals("第一段\n第二段", chunks.get(0));
    }

    /**
     * 验证无标题的裸表格同样整块保留
     */
    @Test
    void shouldHandleBareTable() {
        String content = "| A | B |\n| --- | --- |\n| 1 | 2 |";
        List<String> chunks = TextChunkUtil.handleChunk(content, 250, null);
        assertEquals(1, chunks.size());
        String chunk = chunks.get(0);
        assertTrue(chunk.contains("| A | B |"));
        assertTrue(chunk.contains("| 1 | 2 |"));
    }
}