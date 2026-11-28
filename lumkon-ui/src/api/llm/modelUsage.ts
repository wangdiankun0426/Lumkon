/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 模型token用量接口，覆盖用量明细分页、类型汇总与趋势
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 模型用量明细行，对应后端 ModelUsageResult
 */
export interface ModelUsageRow {
    /**
     * 用量记录id
     */
    id?: number;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 使用人id
     */
    userId?: number;

    /**
     * 使用人名称
     */
    userName?: string;

    /**
     * 模型id
     */
    modelId?: number;

    /**
     * 模型名称
     */
    modelName?: string;

    /**
     * 厂商id
     */
    providerId?: number;

    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

    /**
     * 模型类型名称
     */
    typeName?: string;

    /**
     * 调用场景编码
     */
    scene?: string;

    /**
     * 调用场景名称
     */
    sceneName?: string;

    /**
     * 输入token数
     */
    inputTokens?: number;

    /**
     * 输出token数
     */
    outputTokens?: number;

    /**
     * 总token数
     */
    totalTokens?: number;

    /**
     * 缓存命中输入token数
     */
    cachedTokens?: number;

    /**
     * 重试次数
     */
    retryCount?: number;

    /**
     * 是否经降级：0否，1是
     */
    fallbackFlag?: number;

    /**
     * 是否被限流：0否，1是
     */
    rateLimitFlag?: number;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 模型用量按类型汇总行，对应后端 ModelUsageSummaryResult
 */
export interface ModelUsageSummaryRow {
    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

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
     * 调用次数
     */
    callCount?: number;

    /**
     * 降级调用次数
     */
    fallbackCount?: number;

    /**
     * 限流次数
     */
    rateLimitCount?: number;
}

/**
 * 模型用量每日趋势行，对应后端 ModelUsageTrendResult
 */
export interface ModelUsageTrendRow {
    /**
     * 日期，yyyy-MM-dd
     */
    dt?: string;

    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

    /**
     * 总token数
     */
    totalTokens?: number;

    /**
     * 调用次数
     */
    callCount?: number;
}

/**
 * 模型用量查询参数，对应后端 ModelUsageQuery，附 BaseQuery 分页字段
 */
export interface ModelUsageQuery {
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
     * 是否经降级：0否，1是
     */
    fallbackFlag?: number;

    /**
     * 是否被限流：0否，1是
     */
    rateLimitFlag?: number;

    /**
     * 起始时间，yyyy-MM-dd HH:mm:ss
     */
    startTime?: string;

    /**
     * 结束时间，yyyy-MM-dd HH:mm:ss
     */
    endTime?: string;

    /**
     * 是否分页
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页数量
     */
    pageSize?: number;
}

/**
 * 分页查询模型用量明细
 * @param query 查询参数
 * @returns 用量分页数据
 */
export function pageModelUsageListAPI(query: ModelUsageQuery): Promise<ApiResult<PageData<ModelUsageRow>> | undefined> {
    return request<PageData<ModelUsageRow>>({
        url: '/llm/modelUsage/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 按模型类型汇总用量
 * @param query 查询参数
 * @returns 汇总数组
 */
export function queryModelUsageSummaryAPI(query: ModelUsageQuery): Promise<ApiResult<ModelUsageSummaryRow[]> | undefined> {
    return request<ModelUsageSummaryRow[]>({
        url: '/llm/modelUsage/summary',
        method: 'get',
        params: query
    });
}

/**
 * 按日期与类型查询用量趋势
 * @param query 查询参数
 * @returns 趋势数组
 */
export function queryModelUsageTrendAPI(query: ModelUsageQuery): Promise<ApiResult<ModelUsageTrendRow[]> | undefined> {
    return request<ModelUsageTrendRow[]>({
        url: '/llm/modelUsage/trend',
        method: 'get',
        params: query
    });
}
