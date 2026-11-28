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
 * 检索评测运行题目明细结果
 */
@Data
public class KbEvalRunItemResult extends BaseResult {

    /**
     * 运行id
     */
    private Long runId;

    /**
     * 问题
     */
    private String question;

    /**
     * 期望文档id列表，逗号分隔
     */
    private String expectDocIds;

    /**
     * 召回文档id排名列表，逗号分隔
     */
    private String retrievedDocIds;

    /**
     * 首个命中排名
     */
    private Integer firstHitRank;

    /**
     * 是否命中
     */
    private Integer hit;

    /**
     * 倒数排名
     */
    private Double rr;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 期望文档名称列表
     */
    private List<String> expectDocNames;

    /**
     * 召回文档名称列表
     */
    private List<String> retrievedDocNames;
}
