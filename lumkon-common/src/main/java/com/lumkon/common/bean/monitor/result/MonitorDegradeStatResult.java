package com.lumkon.common.bean.monitor.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

import java.math.BigDecimal;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 10:00:00
 * 降级点位统计
 */
@Data
public class MonitorDegradeStatResult extends BaseResult {

    /**
     * 降级点位编码
     */
    private String point;

    /**
     * 降级点位名称
     */
    private String pointName;

    /**
     * 样本总数
     */
    private Long totalCount;

    /**
     * 降级次数
     */
    private Long degradeCount;

    /**
     * 触发率
     */
    private BigDecimal degradeRate;
}
