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
 * @since 2026-12-04 10:00:00
 * 文档关注实体，记录用户与文档的关注关系
 */
@Data
public class DocumentFollow extends BaseEntity {

    /**
     * 关注用户id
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