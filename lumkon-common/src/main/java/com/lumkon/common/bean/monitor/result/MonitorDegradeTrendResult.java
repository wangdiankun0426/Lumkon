package com.lumkon.common.bean.monitor.result;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 10:00:00
 * 降级分钟趋势点
 */
@Data
public class MonitorDegradeTrendResult extends BaseResult {

    /**
     * 快照时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Date snapshotDt;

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
