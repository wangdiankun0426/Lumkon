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
 * 模型成本总计
 */
@Data
public class ModelCostSummaryResult {

    /**
     * 调用次数
     **/
    private Long callCount;

    /**
     * 总token数
     **/
    private Long totalTokens;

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

}
