package com.lumkon.web.rest.controller.monitor;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.monitor.query.MonitorSnapshotQuery;
import com.lumkon.common.bean.monitor.result.MonitorDegradeStatResult;
import com.lumkon.common.bean.monitor.result.MonitorDegradeTrendResult;
import com.lumkon.monitor.service.IMonitorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 10:00:00
 * 降级监控
 */
@RestController
@RequestMapping("monitor/degrade")
public class DegradeMonitorController {

    @Autowired
    private IMonitorService monitorService;

    /**
     * 查询降级点位聚合统计
     * @param query 查询参数
     * @return 点位统计
     */
    @GetMapping("pointStats")
    public ResultData<List<MonitorDegradeStatResult>> queryDegradePointStats(MonitorSnapshotQuery query) {
        return monitorService.queryDegradePointStats(query);
    }

    /**
     * 查询降级分钟趋势
     * @param query 查询参数
     * @return 分钟趋势
     */
    @GetMapping("trend")
    public ResultData<List<MonitorDegradeTrendResult>> queryDegradeTrend(MonitorSnapshotQuery query) {
        return monitorService.queryDegradeTrend(query);
    }
}
