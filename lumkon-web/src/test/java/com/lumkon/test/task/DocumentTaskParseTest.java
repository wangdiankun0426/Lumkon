package com.lumkon.test.task;

import com.lumkon.common.bean.kg.dto.KgRelationTypeSchema;
import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.entity.KgRelation;
import com.lumkon.task.service.impl.DocumentTaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private static final String SOURCE_TEXT = "Lumkon平台由Lumkon团队开发。\nLumkon 平台支持知识库与工作流。";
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
                  {"name": "Lumkon平台", "type": "产品", "evidence": "Lumkon平台由Lumkon团队开发"},
                  {"name": "知识库", "type": "概念", "evidence": "Lumkon 平台支持\\n知识库"},
                  {"name": "幻觉实体", "type": "概念"},
                  {"name": "改写实体", "type": "概念", "evidence": "Lumkon平台是伟大的产品"}
                ]
                """;
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, SOURCE_TEXT, null);
        assertEquals(2, entities.size());
        assertEquals("Lumkon平台", entities.get(0).getName());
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
                  {"head": "Lumkon平台", "tail": "知识库", "relationType": "支持", "evidence": "平台支持知识库"},
                  {"head": "Lumkon平台", "tail": "知识库", "relationType": "属于"},
                  {"head": "Lumkon平台", "tail": "知识库", "relationType": "对立", "evidence": "两者毫无关联"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT, null);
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
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT, null);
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
                  {"name": "Lumkon平台", "type": "产品", "evidence": "Lumkon平台由Lumkon团队开发"},
                  {"name": "工作流", "type": "概念", "evidence": "知识库与工作流"}
                ]
                ```
                """;
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, SOURCE_TEXT, null);
        assertEquals(2, entities.size());
    }

    /**
     * 验证非法响应与空响应解析返回空列表，不抛异常中断整块抽取
     */
    @Test
    void shouldReturnEmptyForInvalidResponse() {
        List<KgEntity> invalidEntities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", "不是JSON", SOURCE_TEXT, null);
        assertTrue(invalidEntities.isEmpty());
        List<KgEntity> nullEntities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", null, SOURCE_TEXT, null);
        assertTrue(nullEntities.isEmpty());
    }

    /**
     * 验证源文本为空时全部实体因无法回验被丢弃，不允许无原文佐证的抽取入库
     */
    @Test
    void shouldDropAllEntitiesWhenSourceBlank() {
        String response = """
                [
                  {"name": "Lumkon平台", "type": "产品", "evidence": "Lumkon平台由Lumkon团队开发"}
                ]
                """;
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, " ", null);
        assertTrue(entities.isEmpty());
    }

    /**
     * 验证实体类型不在schema集合内时丢弃，合法类型与evidence命中的实体保留
     */
    @Test
    void shouldDropEntityWhenTypeOutOfRange() {
        String response = """
                [
                  {"name": "Lumkon平台", "type": "产品", "evidence": "Lumkon平台由Lumkon团队开发"},
                  {"name": "知识库", "type": "未知类型", "evidence": "知识库与工作流"}
                ]
                """;
        Set<String> validTypes = new HashSet<>();
        validTypes.add("产品");
        validTypes.add("概念");
        List<KgEntity> entities = ReflectionTestUtils.invokeMethod(documentTaskService, "parseEntities", response, SOURCE_TEXT, validTypes);
        assertEquals(1, entities.size());
        assertEquals("Lumkon平台", entities.get(0).getName());
    }

    /**
     * 验证关系类型不在schema内时丢弃，schema内且端点匹配的关系保留
     */
    @Test
    void shouldDropRelationWhenTypeOutOfRange() {
        Map<String, KgEntity> entityMap = this.buildTypedEntityMap();
        List<KgRelationTypeSchema> schemas = this.buildRelationSchemas("产品", "概念");
        String response = """
                [
                  {"head": "Lumkon平台", "tail": "知识库", "relationType": "支持", "evidence": "平台支持知识库"},
                  {"head": "Lumkon平台", "tail": "知识库", "relationType": "自创关系", "evidence": "平台支持知识库"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT, schemas);
        assertEquals(1, relations.size());
        assertEquals("支持", relations.get(0).getRelationType());
    }

    /**
     * 验证头尾实体类型与schema端点不匹配且非互换时按端点不匹配丢弃
     */
    @Test
    void shouldDropRelationWhenEndpointMismatch() {
        Map<String, KgEntity> entityMap = this.buildTypedEntityMap();
        List<KgRelationTypeSchema> schemas = this.buildRelationSchemas("产品", "概念");
        String response = """
                [
                  {"head": "知识库", "tail": "知识库", "relationType": "支持", "evidence": "平台支持知识库"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT, schemas);
        assertTrue(relations.isEmpty());
    }

    /**
     * 验证头尾类型恰好与schema端点互换时按方向倒置丢弃，不自动反转关系
     */
    @Test
    void shouldDropRelationWhenDirectionReversed() {
        Map<String, KgEntity> entityMap = this.buildTypedEntityMap();
        List<KgRelationTypeSchema> schemas = this.buildRelationSchemas("产品", "概念");
        String response = """
                [
                  {"head": "知识库", "tail": "Lumkon平台", "relationType": "支持", "evidence": "平台支持知识库"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT, schemas);
        assertTrue(relations.isEmpty());
    }

    /**
     * 验证schema端点为空表示不限类型，任意头尾类型的关系均保留
     */
    @Test
    void shouldKeepRelationWhenEndpointsBlank() {
        Map<String, KgEntity> entityMap = this.buildTypedEntityMap();
        List<KgRelationTypeSchema> schemas = this.buildRelationSchemas(null, null);
        String response = """
                [
                  {"head": "知识库", "tail": "Lumkon平台", "relationType": "支持", "evidence": "平台支持知识库"}
                ]
                """;
        List<KgRelation> relations = ReflectionTestUtils.invokeMethod(documentTaskService, "parseRelations", response, entityMap, SOURCE_TEXT, schemas);
        assertEquals(1, relations.size());
    }

    /**
     * 构造实体名称到实体的映射
     * @return 实体映射
     */
    private Map<String, KgEntity> buildEntityMap() {
        KgEntity headEntity = new KgEntity();
        headEntity.setId(11L);
        headEntity.setName("Lumkon平台");
        KgEntity tailEntity = new KgEntity();
        tailEntity.setId(12L);
        tailEntity.setName("知识库");
        Map<String, KgEntity> entityMap = new HashMap<>();
        entityMap.put("Lumkon平台", headEntity);
        entityMap.put("知识库", tailEntity);
        return entityMap;
    }

    /**
     * 构造带类型的实体映射，头实体为产品尾实体为概念
     * @return 实体映射
     */
    private Map<String, KgEntity> buildTypedEntityMap() {
        Map<String, KgEntity> entityMap = this.buildEntityMap();
        KgEntity headEntity = entityMap.get("Lumkon平台");
        headEntity.setType("产品");
        KgEntity tailEntity = entityMap.get("知识库");
        tailEntity.setType("概念");
        return entityMap;
    }

    /**
     * 构造单条支持关系schema
     * @param headType 头实体类型限制
     * @param tailType 尾实体类型限制
     * @return schema列表
     */
    private List<KgRelationTypeSchema> buildRelationSchemas(String headType, String tailType) {
        KgRelationTypeSchema schema = new KgRelationTypeSchema();
        schema.setName("支持");
        schema.setHeadType(headType);
        schema.setTailType(tailType);
        List<KgRelationTypeSchema> schemas = new ArrayList<>();
        schemas.add(schema);
        return schemas;
    }
}