package com.lumkon.common.bean.kb.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 检索评测题目查询
 */
@Data
public class KbEvalItemQuery extends BaseQuery {

    /**
     * 评测集id
     */
    private Long setId;
}
