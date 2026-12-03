package com.lumkon.common.bean.dms.dto;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 19:10:00
 * 文档分类归属对象基础信息
 */
@Data
public class DocumentCategoryBase {

    /**
     * 归属对象id
     **/
    private Long baseId;

    /**
     * 归属对象租户id
     **/
    private Long tenantId;

    /**
     * 归属对象类型
     **/
    private Integer baseType;
}