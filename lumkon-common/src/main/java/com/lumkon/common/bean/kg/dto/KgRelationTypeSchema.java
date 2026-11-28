package com.lumkon.common.bean.kg.dto;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 21:00:00
 * 知识图谱关系类型Schema卡片，头尾类型为空表示该端点不限类型
 */
@Data
public class KgRelationTypeSchema {

    /**
     * 关系名称
     */
    private String name;

    /**
     * 头实体类型
     */
    private String headType;

    /**
     * 尾实体类型
     */
    private String tailType;

    /**
     * 识别范围描述
     */
    private String description;

    /**
     * 命名规范
     */
    private String rule;

}