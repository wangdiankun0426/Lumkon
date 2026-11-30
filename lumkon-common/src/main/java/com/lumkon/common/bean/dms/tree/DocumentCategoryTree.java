package com.lumkon.common.bean.dms.tree;

import com.lumkon.common.bean.base.BaseTree;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类树节点
 */
@Data
public class DocumentCategoryTree extends BaseTree<DocumentCategoryTree> {

    /**
     * 归属对象id
     **/
    private Long ownerId;

    /**
     * 分类名称
     **/
    private String name;

    /**
     * 层级节点码，文档列表按前缀穿透查询子树
     **/
    private String code;

    /**
     * 排序
     **/
    private Integer orderNum;

    /**
     * 分类下文档数量
     **/
    private Integer documentCount;
}
