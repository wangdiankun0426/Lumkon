package com.lumkon.common.bean.dms.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类实体，归属对象下的多级目录树
 */
@Data
public class DocumentCategory extends BaseEntity {

    /**
     * 归属对象id
     **/
    private Long ownerId;

    /**
     * 归属对象类型
     **/
    private Integer ownerType;

    /**
     * 分类名称
     **/
    private String name;

    /**
     * 层级节点码
     **/
    private String code;

    /**
     * 父分类id
     **/
    private Long prtId;

    /**
     * 排序
     **/
    private Integer orderNum;
}
