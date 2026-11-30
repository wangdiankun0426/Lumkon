package com.lumkon.common.bean.dms.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类查询参数
 */
@Data
public class DocumentCategoryQuery extends BaseQuery {

    /**
     * 归属对象id
     **/
    private Long ownerId;

    /**
     * 归属对象类型
     **/
    private Integer ownerType;

    /**
     * 父分类id
     **/
    private Long prtId;

    /**
     * 分类名称
     **/
    private String name;

    /**
     * 分类名称精确匹配
     **/
    private String nameExact;

    /**
     * 归属对象id列表
     **/
    private List<Long> ownerIds;
}
