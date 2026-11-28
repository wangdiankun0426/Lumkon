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
 * 检索评测运行结果
 */
@Data
public class KbEvalRunResult extends BaseResult {

    /**
     * 评测集id
     */
    private Long setId;

    /**
     * 知识库id
     */
    private Long kbId;

    /**
     * 状态
     */
    private Integer status;

    /**
     * 状态名称
     */
    private String statusName;

    /**
     * 题目总数
     */
    private Integer totalCount;

    /**
     * 命中题数
     */
    private Integer hitCount;

    /**
     * 命中率
     */
    private Double hitRate;

    /**
     * 平均倒数排名
     */
    private Double mrr;

    /**
     * 召回数量快照
     */
    private Integer topK;

    /**
     * 向量模型id快照
     */
    private Long vectorModelId;

    /**
     * 向量模型名称
     */
    private String vectorModelName;

    /**
     * 排序模型id快照
     */
    private Long rerankModelId;

    /**
     * 排序模型名称
     */
    private String rerankModelName;

    /**
     * 最小相似度快照
     */
    private Double minSimilarity;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 耗时毫秒
     */
    private Long durationMs;

    /**
     * 题目明细列表
     */
    private List<KbEvalRunItemResult> items;
}
