package com.lumkon.common.bean.dms.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.lumkon.common.bean.base.BaseQuery;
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
public class DocumentQuery extends BaseQuery {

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
     */
    private String name;

    /**
     * 大小
     **/
    private Long size;

    /**
     * 存储路径
     */
    private String path;

    /**
     * 拓展名
     */
    private String ext;

    /**
     * 所有者ID
     **/
    private Long ownerId;

    /**
     * 分块索引
     **/
    private Integer chunkIndex;

    /**
     * 文档分类id
     **/
    private Long categoryId;

    /**
     * 文档分类码前缀，穿透查询选中分类及其全部子分类
     **/
    private String categoryCode;

    /**
     * 仅查询未分类文档
     **/
    private Boolean onlyUncategorized;

    /**
     * 仅查询当前用户收藏的文档
     **/
    private Boolean favorite;

    /**
     * 收藏筛选用户id，仅服务端按会话写入，禁止请求绑定
     **/
    @JsonIgnore
    private Long favoriteUserId;
}
