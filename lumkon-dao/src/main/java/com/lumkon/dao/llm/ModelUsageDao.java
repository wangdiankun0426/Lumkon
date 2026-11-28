package com.lumkon.dao.llm;

import com.lumkon.common.bean.home.result.DashboardHotResult;
import com.lumkon.common.bean.home.result.DashboardUsageSummaryResult;
import com.lumkon.common.bean.llm.entity.ModelUsage;
import com.lumkon.common.bean.llm.query.ModelUsageQuery;
import com.lumkon.common.bean.llm.result.ModelCostStatResult;
import com.lumkon.common.bean.llm.result.ModelCostSummaryResult;
import com.lumkon.common.bean.llm.result.ModelCostTrendResult;
import com.lumkon.common.bean.llm.result.ModelUsageResult;
import com.lumkon.common.bean.llm.result.ModelUsageSummaryResult;
import com.lumkon.common.bean.llm.result.ModelUsageTrendResult;
import com.lumkon.dao.BaseDao;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/10/27 10:00:00
 * 模型token用量明细DAO，明细表只追加写，不提供单条insert，批量写入走insertBatch
 */
public interface ModelUsageDao extends BaseDao<ModelUsage> {

    /**
     * 批量新增用量明细
     * @param list 用量明细
     * @return 新增条数
     */
    int insertBatch(@Param("list") List<ModelUsage> list);

    /**
     * 查询用量明细数量
     * @param query 查询参数
     * @return 数量
     */
    int queryUsageCount(ModelUsageQuery query);

    /**
     * 查询用量明细列表
     * @param query 查询参数
     * @return 明细列表
     */
    List<ModelUsageResult> queryUsageList(ModelUsageQuery query);

    /**
     * 按模型类型汇总用量
     * @param query 查询参数
     * @return 汇总列表
     */
    List<ModelUsageSummaryResult> queryUsageSummary(ModelUsageQuery query);

    /**
     * 按日期与类型查询用量趋势
     * @param query 查询参数
     * @return 趋势列表
     */
    List<ModelUsageTrendResult> queryUsageTrend(ModelUsageQuery query);

    /**
     * 不区分类型的用量总计
     * @param query 查询参数
     * @return 用量总计
     */
    DashboardUsageSummaryResult queryUsageTotal(ModelUsageQuery query);

    /**
     * 按模型聚合调用次数
     * @param query 查询参数
     * @return 热门模型列表
     */
    List<DashboardHotResult> queryHotModels(ModelUsageQuery query);

    /**
     * 查询成本总计，按落库单价快照计算，单价缺失计零
     * @param query 查询参数
     * @return 成本总计
     */
    ModelCostSummaryResult queryCostSummary(ModelUsageQuery query);

    /**
     * 按日期查询成本趋势，按落库单价快照计算
     * @param query 查询参数
     * @return 趋势列表
     */
    List<ModelCostTrendResult> queryCostTrend(ModelUsageQuery query);

    /**
     * 按groupBy维度聚合成本，model按模型并带模型名，tenant按租户，scene按场景，按总成本倒排
     * @param query 查询参数
     * @return 维度统计列表
     */
    List<ModelCostStatResult> queryCostStats(ModelUsageQuery query);
}
