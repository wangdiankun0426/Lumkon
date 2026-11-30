package com.lumkon.kg.schema;

import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;

import com.lumkon.common.bean.kg.dto.KgEntityTypeSchema;
import com.lumkon.common.bean.kg.dto.KgRelationTypeSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 21:00:00
 * 知识图谱Schema解析校验与提示词渲染工具
 */
public class KgSchemaUtil {
    private final static Logger logger = LoggerFactory.getLogger(KgSchemaUtil.class);

    /**
     * 解析实体类型Schema，空文本返回空列表，非法JSON返回null
     * @param json 实体类型Schema JSON
     * @return 实体类型卡片列表
     */
    public static List<KgEntityTypeSchema> parseEntityTypes(String json) {
        if (StringUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            return JsonUtil.toList(json, KgEntityTypeSchema.class);
        } catch (Exception e) {
            logger.error("parseEntityTypes fail, json={}", json, e);
            return null;
        }
    }

    /**
     * 解析关系类型Schema，空文本返回空列表，非法JSON返回null
     * @param json 关系类型Schema JSON
     * @return 关系类型卡片列表
     */
    public static List<KgRelationTypeSchema> parseRelationTypes(String json) {
        if (StringUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            return JsonUtil.toList(json, KgRelationTypeSchema.class);
        } catch (Exception e) {
            logger.error("parseRelationTypes fail, json={}", json, e);
            return null;
        }
    }

    /**
     * 校验Schema结构，名称非空且唯一，关系端点类型必须存在于实体类型
     * @param entityTypes 实体类型卡片列表
     * @param relationTypes 关系类型卡片列表
     * @return 校验结果
     */
    public static boolean validateSchema(List<KgEntityTypeSchema> entityTypes, List<KgRelationTypeSchema> relationTypes) {
        if (entityTypes == null || relationTypes == null) {
            return false;
        }
        Set<String> entityNames = new HashSet<>();
        for (KgEntityTypeSchema entityType : entityTypes) {
            if (entityType == null || StringUtil.isBlank(entityType.getName())) {
                return false;
            }
            boolean added = entityNames.add(entityType.getName());
            if (!added) {
                return false;
            }
        }
        Set<String> relationNames = new HashSet<>();
        for (KgRelationTypeSchema relationType : relationTypes) {
            if (relationType == null || StringUtil.isBlank(relationType.getName())) {
                return false;
            }
            boolean added = relationNames.add(relationType.getName());
            if (!added) {
                return false;
            }
            String headType = relationType.getHeadType();
            if (StringUtil.isNotBlank(headType) && !entityNames.contains(headType)) {
                return false;
            }
            String tailType = relationType.getTailType();
            if (StringUtil.isNotBlank(tailType) && !entityNames.contains(tailType)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 渲染实体类型提示词文本，每行一个类型含描述与命名规范
     * @param entityTypes 实体类型卡片列表
     * @return 提示词文本
     */
    public static String buildEntityTypesText(List<KgEntityTypeSchema> entityTypes) {
        StringBuilder text = new StringBuilder();
        if (entityTypes == null) {
            return text.toString();
        }
        for (KgEntityTypeSchema entityType : entityTypes) {
            if (entityType == null || StringUtil.isBlank(entityType.getName())) {
                continue;
            }
            StringBuilder line = new StringBuilder("- ").append(entityType.getName());
            String description = entityType.getDescription();
            if (StringUtil.isNotBlank(description)) {
                line.append("：").append(description);
            }
            String rule = entityType.getRule();
            if (StringUtil.isNotBlank(rule)) {
                line.append("。命名规范：").append(rule);
            }
            text.append(line).append("\n");
        }
        return text.toString();
    }

    /**
     * 渲染关系类型提示词文本，每行一个三元组含方向端点与描述规范
     * @param relationTypes 关系类型卡片列表
     * @return 提示词文本
     */
    public static String buildRelationTypesText(List<KgRelationTypeSchema> relationTypes) {
        StringBuilder text = new StringBuilder();
        if (relationTypes == null) {
            return text.toString();
        }
        for (KgRelationTypeSchema relationType : relationTypes) {
            if (relationType == null || StringUtil.isBlank(relationType.getName())) {
                continue;
            }
            String headType = relationType.getHeadType();
            if (StringUtil.isBlank(headType)) {
                headType = "不限";
            }
            String tailType = relationType.getTailType();
            if (StringUtil.isBlank(tailType)) {
                tailType = "不限";
            }
            StringBuilder line = new StringBuilder("- ").append(relationType.getName());
            line.append("（头实体类型：").append(headType).append(" → 尾实体类型：").append(tailType).append("）");
            String description = relationType.getDescription();
            if (StringUtil.isNotBlank(description)) {
                line.append("：").append(description);
            }
            String rule = relationType.getRule();
            if (StringUtil.isNotBlank(rule)) {
                line.append("。命名规范：").append(rule);
            }
            text.append(line).append("\n");
        }
        return text.toString();
    }
}