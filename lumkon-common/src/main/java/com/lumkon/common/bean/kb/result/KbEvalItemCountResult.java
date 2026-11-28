package com.lumkon.common.bean.kb.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 评测集题目数量统计结果
 */
@Data
public class KbEvalItemCountResult extends BaseResult {

    /**
     * 评测集id
     */
    private Long setId;

    /**
     * 题目数量
     */
    private Integer itemCount;
}
