package com.lumkon.test.dms;

import com.lumkon.common.bean.dms.result.DocumentIndex;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 18:20:00
 * 文档索引记录测试，校验公共字段与Map存放
 */
public class DocumentIndexTest {

    /**
     * 公共字段写入后按Map键保存，索引特有字段可直接放入
     */
    @Test
    void shouldStoreCommonFieldsInMap() {
        DocumentIndex documentIndex = new DocumentIndex();
        documentIndex.setId(1L);
        documentIndex.setName("测试文档");
        documentIndex.setBaseType(1);
        documentIndex.setContent("正文");
        documentIndex.put("chunkIndex", 2);
        assertEquals(1L, documentIndex.get("id"));
        assertEquals("测试文档", documentIndex.get("name"));
        assertEquals(1, documentIndex.get("baseType"));
        assertEquals("正文", documentIndex.get("content"));
        assertEquals(2, documentIndex.get("chunkIndex"));
    }

    /**
     * 由索引结果Map构造后可按属性读取公共字段
     */
    @Test
    void shouldReadCommonFieldsFromSourceMap() {
        Map<String, Object> source = new HashMap<>();
        source.put("id", 5L);
        source.put("name", "测试文档");
        source.put("baseType", 1);
        source.put("ownerId", 201L);
        DocumentIndex documentIndex = new DocumentIndex(source);
        assertEquals(5L, documentIndex.getId());
        assertEquals("测试文档", documentIndex.getName());
        assertEquals(1, documentIndex.getBaseType());
        assertEquals(201L, documentIndex.getOwnerId());
    }
}