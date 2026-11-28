package com.lumkon.common.bean.kb.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 检索评测集实体
 */
@Data
public class KbEvalSet extends BaseEntity {

    /**
     * 名称
     */
    private String name;

    /**
     * 知识库id
     */
    private Long kbId;

    /**
     * 描述
     */
    private String description;
}
