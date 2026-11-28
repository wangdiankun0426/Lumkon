package com.lumkon.common.bean.kb.vo;

import com.lumkon.common.bean.base.BaseVO;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 检索评测题目VO
 */
@Data
public class KbEvalItemVO extends BaseVO {

    /**
     * 问题
     */
    private String question;

    /**
     * 期望文档id列表，逗号分隔
     */
    private String expectDocIds;
}
