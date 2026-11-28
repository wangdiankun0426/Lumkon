package com.lumkon.test.kg;

import com.lumkon.common.bean.kg.dto.KgEntityTypeSchema;
import com.lumkon.common.bean.kg.dto.KgRelationTypeSchema;
import com.lumkon.common.utils.KgSchemaUtil;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 10:00:00
 * 知识图谱Schema解析校验与提示词渲染测试
 */
public class KgSchemaUtilTest {

    /**
     * 验证卡片JSON解析出名称描述规范与关系端点字段，空文本返回空列表，非法JSON返回null
     */
    @Test
    void shouldParseSchemaCards() {
        String entityJson = "[{\"name\":\"人物\",\"description\":\"真实或虚构的人\",\"rule\":\"使用全名\"}]";
        List<KgEntityTypeSchema> entityTypes = KgSchemaUtil.parseEntityTypes(entityJson);
        assertEquals(1, entityTypes.size());
        assertEquals("人物", entityTypes.get(0).getName());
        assertEquals("真实或虚构的人", entityTypes.get(0).getDescription());
        assertEquals("使用全名", entityTypes.get(0).getRule());
        String relationJson = "[{\"name\":\"属于\",\"headType\":\"人物\",\"tailType\":\"组织\"}]";
        List<KgRelationTypeSchema> relationTypes = KgSchemaUtil.parseRelationTypes(relationJson);
        assertEquals(1, relationTypes.size());
        assertEquals("人物", relationTypes.get(0).getHeadType());
        assertEquals("组织", relationTypes.get(0).getTailType());
        List<KgEntityTypeSchema> blankTypes = KgSchemaUtil.parseEntityTypes(" ");
        assertTrue(blankTypes.isEmpty());
        List<KgEntityTypeSchema> invalidTypes = KgSchemaUtil.parseEntityTypes("不是JSON");
        assertNull(invalidTypes);
        List<KgRelationTypeSchema> invalidRelations = KgSchemaUtil.parseRelationTypes("{broken");
        assertNull(invalidRelations);
    }

    /**
     * 验证名称重复、名称为空、端点引用未知实体类型时校验拒绝，null列表拒绝
     */
    @Test
    void shouldRejectInvalidSchema() {
        List<KgEntityTypeSchema> entityTypes = this.buildEntityTypes("人物", "组织");
        List<KgRelationTypeSchema> duplicateRelations = this.buildRelations("属于", "属于");
        assertFalse(KgSchemaUtil.validateSchema(entityTypes, duplicateRelations));
        List<KgEntityTypeSchema> duplicateEntities = this.buildEntityTypes("人物", "人物");
        List<KgRelationTypeSchema> relations = this.buildRelations("属于");
        assertFalse(KgSchemaUtil.validateSchema(duplicateEntities, relations));
        List<KgEntityTypeSchema> blankNameEntities = this.buildEntityTypes("人物", " ");
        assertFalse(KgSchemaUtil.validateSchema(blankNameEntities, relations));
        List<KgRelationTypeSchema> unknownEndpointRelations = new ArrayList<>();
        KgRelationTypeSchema unknownEndpoint = new KgRelationTypeSchema();
        unknownEndpoint.setName("属于");
        unknownEndpoint.setHeadType("未知类型");
        unknownEndpointRelations.add(unknownEndpoint);
        assertFalse(KgSchemaUtil.validateSchema(entityTypes, unknownEndpointRelations));
        assertFalse(KgSchemaUtil.validateSchema(null, relations));
        assertFalse(KgSchemaUtil.validateSchema(entityTypes, null));
    }

    /**
     * 验证端点为空表示不限时放行，端点引用存在的实体类型时放行
     */
    @Test
    void shouldAcceptValidSchema() {
        List<KgEntityTypeSchema> entityTypes = this.buildEntityTypes("人物", "组织");
        List<KgRelationTypeSchema> relations = this.buildRelations("属于");
        assertTrue(KgSchemaUtil.validateSchema(entityTypes, relations));
        KgRelationTypeSchema relation = relations.get(0);
        relation.setHeadType("人物");
        relation.setTailType("组织");
        assertTrue(KgSchemaUtil.validateSchema(entityTypes, relations));
        assertTrue(KgSchemaUtil.validateSchema(new ArrayList<>(), new ArrayList<>()));
    }

    /**
     * 验证实体类型渲染文本包含名称描述与命名规范，空段省略
     */
    @Test
    void shouldBuildEntityTypesText() {
        List<KgEntityTypeSchema> entityTypes = this.buildEntityTypes("人物", "组织");
        KgEntityTypeSchema person = entityTypes.get(0);
        person.setDescription("真实或虚构的人");
        person.setRule("使用全名");
        String text = KgSchemaUtil.buildEntityTypesText(entityTypes);
        assertTrue(text.contains("- 人物：真实或虚构的人。命名规范：使用全名"));
        assertTrue(text.contains("- 组织\n"));
    }

    /**
     * 验证关系类型渲染文本包含头尾端点方向，空端点显示不限
     */
    @Test
    void shouldBuildRelationTypesText() {
        List<KgRelationTypeSchema> relations = this.buildRelations("属于", "相关");
        KgRelationTypeSchema belong = relations.get(0);
        belong.setHeadType("人物");
        belong.setTailType("组织");
        belong.setDescription("成员归属");
        String text = KgSchemaUtil.buildRelationTypesText(relations);
        assertTrue(text.contains("- 属于（头实体类型：人物 → 尾实体类型：组织）：成员归属"));
        assertTrue(text.contains("- 相关（头实体类型：不限 → 尾实体类型：不限）"));
    }

    /**
     * 构造实体类型卡片列表
     * @param names 类型名称
     * @return 卡片列表
     */
    private List<KgEntityTypeSchema> buildEntityTypes(String... names) {
        List<KgEntityTypeSchema> list = new ArrayList<>();
        for (String name : names) {
            KgEntityTypeSchema schema = new KgEntityTypeSchema();
            schema.setName(name);
            list.add(schema);
        }
        return list;
    }

    /**
     * 构造关系类型卡片列表，端点默认不限
     * @param names 关系名称
     * @return 卡片列表
     */
    private List<KgRelationTypeSchema> buildRelations(String... names) {
        List<KgRelationTypeSchema> list = new ArrayList<>();
        for (String name : names) {
            KgRelationTypeSchema schema = new KgRelationTypeSchema();
            schema.setName(name);
            list.add(schema);
        }
        return list;
    }
}
