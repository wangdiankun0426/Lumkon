package com.lumkon.common.bean.llm.result;

import lombok.Data;

import java.math.BigDecimal;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 模型成本按维度统计
 */
@Data
public class ModelCostStatResult {

    /**
     * 维度标识
     **/
    private String dimensionId;

    /**
     * 维度名称
     **/
    private String dimensionName;

    /**
     * 调用次数
     **/
    private Long callCount;

    /**
     * 输入token总数
     **/
    private Long inputTokens;

    /**
     * 输出token总数
     **/
    private Long outputTokens;

    /**
     * 总token数
     **/
    private Long totalTokens;

    /**
     * 缓存命中输入token总数
     **/
    private Long cachedTokens;

    /**
     * 输入成本 元
     **/
    private BigDecimal inputCost;

    /**
     * 输出成本 元
     **/
    private BigDecimal outputCost;

    /**
     * 总成本 元
     **/
    private BigDecimal totalCost;

    /**
     * 缓存节省成本 元
     **/
    private BigDecimal cacheSavedCost;

}
