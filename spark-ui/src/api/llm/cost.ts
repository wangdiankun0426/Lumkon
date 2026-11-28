/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 模型成本接口，覆盖成本总计、按日趋势与维度统计
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 成本总计，对应后端 ModelCostSummaryResult
 */
export interface ModelCostSummaryRow {
    /**
     * 调用次数
     */
    callCount?: number;

    /**
     * 总token数
     */
    totalTokens?: number;

    /**
     * 输入成本 元
     */
    inputCost?: number;

    /**
     * 输出成本 元
     */
    outputCost?: number;

    /**
     * 总成本 元
     */
    totalCost?: number;
}

/**
 * 成本按日趋势行，对应后端 ModelCostTrendResult
 */
export interface ModelCostTrendRow {
    /**
     * 日期，yyyy-MM-dd
     */
    dt?: string;

    /**
     * 调用次数
     */
    callCount?: number;

    /**
     * 输入成本 元
     */
    inputCost?: number;

    /**
     * 输出成本 元
     */
    outputCost?: number;

    /**
     * 总成本 元
     */
    totalCost?: number;
}

/**
 * 成本维度统计行，对应后端 ModelCostStatResult
 */
export interface ModelCostStatRow {
    /**
     * 维度标识
     */
    dimensionId?: string;

    /**
     * 维度名称
     */
    dimensionName?: string;

    /**
     * 调用次数
     */
    callCount?: number;

    /**
     * 输入token总数
     */
    inputTokens?: number;

    /**
     * 输出token总数
     */
    outputTokens?: number;

    /**
     * 总token数
     */
    totalTokens?: number;

    /**
     * 缓存命中输入token总数
     */
    cachedTokens?: number;

    /**
     * 输入成本 元
     */
    inputCost?: number;

    /**
     * 输出成本 元
     */
    outputCost?: number;

    /**
     * 总成本 元
     */
    totalCost?: number;

    /**
     * 缓存节省成本 元
     */
    cacheSavedCost?: number;
}

/**
 * 成本查询参数，对应后端 ModelUsageQuery，附 BaseQuery 租户字段
 */
export interface ModelCostQuery {
    /**
     * 模型id
     */
    modelId?: number;

    /**
     * 厂商id
     */
    providerId?: number;

    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

    /**
     * 调用场景编码
     */
    scene?: string;

    /**
     * 使用人id
     */
    userId?: number;

    /**
     * 租户id，BaseQuery 通用字段
     */
    tenantId?: number;

    /**
     * 起始时间，yyyy-MM-dd HH:mm:ss
     */
    startTime?: string;

    /**
     * 结束时间，yyyy-MM-dd HH:mm:ss
     */
    endTime?: string;

    /**
     * 成本统计分组维度：model模型，tenant租户，scene场景
     */
    groupBy?: string;
}

/**
 * 查询成本总计
 * @param query 查询参数
 * @returns 成本总计
 */
export function queryCostSummaryAPI(query: ModelCostQuery): Promise<ApiResult<ModelCostSummaryRow> | undefined> {
    return request<ModelCostSummaryRow>({
        url: '/llm/modelCost/summary',
        method: 'get',
        params: query
    });
}

/**
 * 按日期查询成本趋势
 * @param query 查询参数
 * @returns 趋势数组
 */
export function queryCostTrendAPI(query: ModelCostQuery): Promise<ApiResult<ModelCostTrendRow[]> | undefined> {
    return request<ModelCostTrendRow[]>({
        url: '/llm/modelCost/trend',
        method: 'get',
        params: query
    });
}

/**
 * 按维度统计成本
 * @param query 查询参数
 * @returns 维度统计数组
 */
export function queryCostStatsAPI(query: ModelCostQuery): Promise<ApiResult<ModelCostStatRow[]> | undefined> {
    return request<ModelCostStatRow[]>({
        url: '/llm/modelCost/stats',
        method: 'get',
        params: query
    });
}
