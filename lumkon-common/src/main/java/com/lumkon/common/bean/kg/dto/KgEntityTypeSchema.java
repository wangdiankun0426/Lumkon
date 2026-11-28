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
 * 知识图谱实体类型Schema卡片
 */
@Data
public class KgEntityTypeSchema {

    /**
     * 类型名称
     */
    private String name;

    /**
     * 识别范围描述
     */
    private String description;

    /**
     * 命名规范
     */
    private String rule;

}