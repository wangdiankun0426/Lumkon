package com.lumkon.common.bean.dms.vo;

import com.lumkon.common.bean.base.BaseVO;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类写操作入参
 */
@Data
public class DocumentCategoryVO extends BaseVO {

    /**
     * 归属对象id
     **/
    private Long ownerId;

    /**
     * 分类名称
     **/
    private String name;

    /**
     * 父分类id
     **/
    private Long prtId;

    /**
     * 排序
     **/
    private Integer orderNum;
}
