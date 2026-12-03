package com.lumkon.common.bean.flow.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 14:00:00
 * 流程模板收藏
 */
@Data
public class FlowTemplateFavorite extends BaseEntity {

    /**
     * 收藏用户id
     */
    private Long userId;

    /**
     * 流程模板id
     */
    private Long templateId;

    /**
     * 删除标识：1有效，-1无效
     */
    private Integer deleteFlag;
}