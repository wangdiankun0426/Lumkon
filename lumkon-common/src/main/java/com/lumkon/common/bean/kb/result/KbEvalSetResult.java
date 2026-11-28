package com.lumkon.common.bean.kb.result;

import com.lumkon.common.bean.base.BaseResult;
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
 * 检索评测集结果
 */
@Data
public class KbEvalSetResult extends BaseResult {

    /**
     * 名称
     */
    private String name;

    /**
     * 知识库id
     */
    private Long kbId;

    /**
     * 知识库名称
     */
    private String kbName;

    /**
     * 描述
     */
    private String description;

    /**
     * 题目数量
     */
    private Integer itemCount;

    /**
     * 题目列表
     */
    private List<KbEvalItemResult> items;
}
