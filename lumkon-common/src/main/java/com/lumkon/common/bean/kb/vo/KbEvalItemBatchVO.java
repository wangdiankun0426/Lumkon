package com.lumkon.common.bean.kb.vo;

import com.lumkon.common.bean.base.BaseVO;
import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 检索评测题目批量保存VO
 */
@Data
public class KbEvalItemBatchVO extends BaseVO {

    /**
     * 评测集id
     */
    private Long setId;

    /**
     * 题目列表
     */
    private List<KbEvalItemVO> items;
}
