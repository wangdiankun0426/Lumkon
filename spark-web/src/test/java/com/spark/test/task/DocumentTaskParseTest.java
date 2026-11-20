package com.spark.test.task;

import com.spark.common.bean.kg.entity.KgEntity;
import com.spark.common.bean.kg.entity.KgRelation;
import com.spark.task.service.impl.DocumentTaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 19:00:00
 * 知识图谱抽取结果解析与evidence原文回验测试
 */
public class DocumentTaskParseTest {
    private static final String SOURCE_TEXT = "星火平台由星火团队开发。\n星火 平台支持知识库与工作流。";
    private DocumentTaskServiceImpl documentTaskService;

    @BeforeEach
    void setUp() {
        documentTaskService = new DocumentTaskServiceImpl();
    }

    /**
     * 验证实体evidence逐字命中或仅空白差异时保留，缺失evidence与改写不匹配的实体丢弃
     */
    @Test
    void shouldKeepEntitiesWithMatchedEvidence() {
        String response = """
                [
                  {"name": "星火平台", "type": "产品", "evidence": "星火平台由星火团队开发"},
                  {"name": "知识库", "type": "概念", "evidence": "星火 平台支持\\n知识库"},
                  {"name": "幻觉实体", "type": "概念"},
                  {"name": "改写实体", "type": "概念", "evidence": "星火平台是伟大的产品"}
                ]
                """;
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, SOURCE_TEXT);
        assertEquals(2, entities.size());
        assertEquals("星火平台", entities.get(0).getName());
        assertEquals("知识库", entities.get(1).getName());
    }

    /**
     * 验证关系evidence命中源文本时保留并回填两端实体id，缺失与改写evidence的关系丢弃
     */
    @Test
    void shouldKeepRelationsWithMatchedEvidence() {
        Map<String, KgEntity> entityMap = this.buildEntityMap();
        String response = """
                [
                  {"head": "星火平台", "tail": "知识库", "relationType": "支持", "evidence": "平台支持知识库"},
                  {"head": "星火平台", "tail": "知识库", "relationType": "属于"},
                  {"head": "星火平台", "tail": "知识库", "relationType": "对立", "evidence": "两者毫无关联"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT);
        assertEquals(1, relations.size());
        KgRelation relation = relations.get(0);
        assertEquals(11L, relation.getHeadEntityId());
        assertEquals(12L, relation.getTailEntityId());
        assertEquals("支持", relation.getRelationType());
        assertEquals(1.0, relation.getWeight());
    }

    /**
     * 验证关系evidence命中但两端实体不在已抽取实体映射中时丢弃，不产生悬空关系
     */
    @Test
    void shouldDropRelationWhenEntityMissing() {
        Map<String, KgEntity> entityMap = this.buildEntityMap();
        String response = """
                [
                  {"head": "未知实体", "tail": "知识库", "relationType": "支持", "evidence": "平台支持知识库"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT);
        assertTrue(relations.isEmpty());
    }

    /**
     * 验证代码块包裹的JSON数组正常解析为多条目，回归数组解析修复后抽取链路不再静默失效
     */
    @Test
    void shouldParseCodeBlockWrappedArray() {
        String response = """
                ```json
                [
                  {"name": "星火平台", "type": "产品", "evidence": "星火平台由星火团队开发"},
                  {"name": "工作流", "type": "概念", "evidence": "知识库与工作流"}
                ]
                ```
                """;
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, SOURCE_TEXT);
        assertEquals(2, entities.size());
    }

    /**
     * 验证非法响应与空响应解析返回空列表，不抛异常中断整块抽取
     */
    @Test
    void shouldReturnEmptyForInvalidResponse() {
        List<KgEntity> invalidEntities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", "不是JSON", SOURCE_TEXT);
        assertTrue(invalidEntities.isEmpty());
        List<KgEntity> nullEntities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", null, SOURCE_TEXT);
        assertTrue(nullEntities.isEmpty());
    }

    /**
     * 验证源文本为空时全部实体因无法回验被丢弃，不允许无原文佐证的抽取入库
     */
    @Test
    void shouldDropAllEntitiesWhenSourceBlank() {
        String response = """
                [
                  {"name": "星火平台", "type": "产品", "evidence": "星火平台由星火团队开发"}
                ]
                """;
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, " ");
        assertTrue(entities.isEmpty());
    }

    /**
     * 构造实体名称到实体的映射
     * @return 实体映射
     */
    private Map<String, KgEntity> buildEntityMap() {
        KgEntity headEntity = new KgEntity();
        headEntity.setId(11L);
        headEntity.setName("星火平台");
        KgEntity tailEntity = new KgEntity();
        tailEntity.setId(12L);
        tailEntity.setName("知识库");
        Map<String, KgEntity> entityMap = new HashMap<>();
        entityMap.put("星火平台", headEntity);
        entityMap.put("知识库", tailEntity);
        return entityMap;
    }
}