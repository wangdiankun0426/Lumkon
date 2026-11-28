package com.lumkon.web.rest.controller.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.llm.query.ModelUsageQuery;
import com.lumkon.common.bean.llm.result.ModelCostStatResult;
import com.lumkon.common.bean.llm.result.ModelCostSummaryResult;
import com.lumkon.common.bean.llm.result.ModelCostTrendResult;
import com.lumkon.llm.service.IModelUsageService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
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
 * @since 2026-11-20 15:00:00
 * 模型成本统计接口
 */
@RestController
@RequestMapping("llm/modelCost")
public class ModelCostController {

    @Autowired
    private IModelUsageService modelUsageService;

    /**
     * 查询成本总计
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("llm:cost:query")
    @GetMapping("summary")
    public ResultData<ModelCostSummaryResult> queryCostSummary(ModelUsageQuery query) {
        return modelUsageService.queryCostSummary(query);
    }

    /**
     * 按日期查询成本趋势
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("llm:cost:query")
    @GetMapping("trend")
    public ResultData<List<ModelCostTrendResult>> queryCostTrend(ModelUsageQuery query) {
        return modelUsageService.queryCostTrend(query);
    }

    /**
     * 按维度统计成本
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("llm:cost:query")
    @GetMapping("stats")
    public ResultData<List<ModelCostStatResult>> queryCostStats(ModelUsageQuery query) {
        return modelUsageService.queryCostStats(query);
    }

}
