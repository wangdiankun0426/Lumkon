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
 * @since 2026-12-04 16:00:00
 * 文档回收站实体，记录共享库与个人库中被删除的文档
 */
@Data
public class DocumentRecycle extends BaseEntity {

    /**
     * 删除用户id
     */
    private Long userId;

    /**
     * 文档id
     */
    private Long docId;

    /**
     * 删除标识：1有效，-1无效
     */
    private Integer deleteFlag;
}