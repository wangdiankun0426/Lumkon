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
 * @since 2024-12-07 19:08:01
 */
@Data
public class Document extends BaseEntity {

    /**
     * 归属对象id
     **/
    private Long baseId;

    /**
     * 归属对象类型
     **/
    private Integer baseType;

    /**
     * 名称
     **/
    private String name;

    /**
     * 大小
     **/
    private Long size;

    /**
     * 存储路径
     **/
    private String path;

    /**
     * 拓展名
     **/
    private String ext;

    /**
     * 当前版本号
     **/
    private Integer versionNo;

    /**
     * 所有者ID
     **/
    private Long ownerId;

    /**
     * 文档分类id
     **/
    private Long categoryId;

    /**
     * 文档分类码
     **/
    private String categoryCode;

    /**
     * 删除标识：1有效，-1无效
     **/
    private Integer deleteFlag;
}
