package com.lumkon.common.bean.dms.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类查询结果
 */
@Data
public class DocumentCategoryResult extends BaseResult {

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

    /**
     * 分类下文档数量
     **/
    private Integer documentCount;
}
