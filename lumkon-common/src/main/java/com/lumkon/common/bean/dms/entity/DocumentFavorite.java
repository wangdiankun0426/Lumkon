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
 * @since 2026-12-03 18:00:00
 * 文档收藏实体，记录用户与文档的收藏关系
 */
@Data
public class DocumentFavorite extends BaseEntity {

    /**
     * 收藏用户id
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