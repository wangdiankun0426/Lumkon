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
 * 检索评测题目实体
 */
@Data
public class KbEvalItem extends BaseEntity {

    /**
     * 评测集id
     */
    private Long setId;

    /**
     * 问题
     */
    private String question;

    /**
     * 期望文档id列表，逗号分隔
     */
    private String expectDocIds;
}
