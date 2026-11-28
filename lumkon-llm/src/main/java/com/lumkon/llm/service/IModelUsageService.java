package com.lumkon.llm.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.home.result.DashboardHotResult;
import com.lumkon.common.bean.home.result.DashboardUsageSummaryResult;
import com.lumkon.common.bean.llm.query.ModelUsageQuery;
import com.lumkon.common.bean.llm.result.ModelCostStatResult;
import com.lumkon.common.bean.llm.result.ModelCostSummaryResult;
import com.lumkon.common.bean.llm.result.ModelCostTrendResult;
import com.lumkon.common.bean.llm.result.ModelUsageResult;
import com.lumkon.common.bean.llm.result.ModelUsageSummaryResult;
import com.lumkon.common.bean.llm.result.ModelUsageTrendResult;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/10/27 10:00:00
 */
public interface IModelUsageService {

    /**
     * 分页查询模型用量明细
     * @param query 查询条件
     * @return 分页结果
     */
    ResultData<PageResult<ModelUsageResult>> pageUsageList(ModelUsageQuery query);

    /**
     * 按模型类型汇总用量
     * @param query 查询条件
     * @return 汇总列表
     */
    ResultData<List<ModelUsageSummaryResult>> queryUsageSummary(ModelUsageQuery query);

    /**
     * 按日期与类型查询用量趋势
     * @param query 查询条件
     * @return 趋势列表
     */
    ResultData<List<ModelUsageTrendResult>> queryUsageTrend(ModelUsageQuery query);

    /**
     * 查询我的用量总计
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 用量总计
     */
    DashboardUsageSummaryResult queryMyUsageSummary(String startTime, String endTime);

    /**
     * 查询我的用量趋势
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 趋势列表
     */
    List<ModelUsageTrendResult> queryMyUsageTrend(String startTime, String endTime);

    /**
     * 查询我的热门语言模型，仅统计语言模型调用
     * @param limit 条数
     * @return 热门模型列表
     */
    List<DashboardHotResult> queryMyHotModels(int limit);

    /**
     * 查询成本总计
     * @param query 查询条件
     * @return 成本总计
     */
    ResultData<ModelCostSummaryResult> queryCostSummary(ModelUsageQuery query);

    /**
     * 按日期查询成本趋势
     * @param query 查询条件
     * @return 趋势列表
     */
    ResultData<List<ModelCostTrendResult>> queryCostTrend(ModelUsageQuery query);

    /**
     * 按维度统计成本
     * @param query 查询条件
     * @return 维度统计列表
     */
    ResultData<List<ModelCostStatResult>> queryCostStats(ModelUsageQuery query);

}
