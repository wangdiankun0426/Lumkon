/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 工作台接口，覆盖总览统计、用量趋势、流程数量与综合推荐榜
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 工作台总览，对应后端 DashboardOverviewResult
 */
export interface DashboardOverviewResult {
    /**
     * 模型调用次数
     */
    callCount?: number;

    /**
     * 输入token
     */
    inputTokens?: number;

    /**
     * 输出token
     */
    outputTokens?: number;

    /**
     * 总token
     */
    totalTokens?: number;

    /**
     * 模型数量
     */
    modelCount?: number;

    /**
     * 智能体数量
     */
    agentCount?: number;

    /**
     * 工作流数量
     */
    workflowCount?: number;

    /**
     * 我的文档数量
     */
    documentCount?: number;
}

/**
 * 我的用量趋势行，对应后端 ModelUsageTrendResult
 */
export interface ModelUsageTrendResult {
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
 * 文档上传趋势按天统计行，对应后端 DocumentUploadTrendResult
 */
export interface DocumentUploadTrendResult {
    /**
     * 日期，yyyy-MM-dd
     */
    dt?: string;

    /**
     * 上传文档数量
     */
    uploadCount?: number;
}

/**
 * 我关注的文档行，对应后端 FollowDocumentResult
 */
export interface FollowDocumentResult {
    /**
     * 文档id
     */
    docId?: number;

    /**
     * 文档名称
     */
    name?: string;

    /**
     * 当前版本号
     */
    versionNo?: number;

    /**
     * 关注时间，格式 yyyy-MM-dd HH:mm:ss
     */
    followDt?: string;
}

/**
 * 我的流程四项数量，对应后端 FlowCountResult
 */
export interface FlowCountResult {
    /**
     * 待办数量
     */
    todoCount?: number;

    /**
     * 已办数量
     */
    doneCount?: number;

    /**
     * 我的申请数量
     */
    applicationCount?: number;

    /**
     * 抄送我的数量
     */
    copyCount?: number;
}

/**
 * 综合推荐榜行，对应后端 DashboardHotResult
 */
export interface DashboardHotResult {
    /**
     * 对象id
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 次数
     */
    count?: number;

    /**
     * 热度类型 model/agent/workflow/flow
     */
    hotType?: string;
}

/**
 * 工作台统计查询参数，对应后端 DashboardQuery
 */
export interface DashboardQuery {
    /**
     * 统计天数，为空表示不限时间范围查全部
     */
    rangeDays?: number;
}

/**
 * 查询工作台总览，含模型用量与资产数量
 * @returns 总览数据
 */
export function queryOverviewAPI(): Promise<ApiResult<DashboardOverviewResult> | undefined> {
    return request<DashboardOverviewResult>({
        url: '/home/overview',
        method: 'get'
    });
}

/**
 * 查询我的用量趋势
 * @param params rangeDays 统计天数
 * @returns 趋势数组
 */
export function queryUsageTrendAPI(params: DashboardQuery): Promise<ApiResult<ModelUsageTrendResult[]> | undefined> {
    return request<ModelUsageTrendResult[]>({
        url: '/home/usageTrend',
        method: 'get',
        params: params
    });
}

/**
 * 查询我的流程四项数量（待办/已办/申请/抄送）
 * @returns 流程数量
 */
export function queryFlowCountAPI(): Promise<ApiResult<FlowCountResult> | undefined> {
    return request<FlowCountResult>({
        url: '/home/flowCount',
        method: 'get'
    });
}

/**
 * 查询我的文档上传趋势，按天统计
 * @param params rangeDays 统计天数
 * @returns 按天统计数组
 */
export function queryDocumentUploadTrendAPI(params: DashboardQuery): Promise<ApiResult<DocumentUploadTrendResult[]> | undefined> {
    return request<DocumentUploadTrendResult[]>({
        url: '/home/documentUploadTrend',
        method: 'get',
        params: params
    });
}

/**
 * 查询我关注的文档列表
 * @returns 关注文档数组
 */
export function queryFollowDocumentListAPI(): Promise<ApiResult<FollowDocumentResult[]> | undefined> {
    return request<FollowDocumentResult[]>({
        url: '/home/followDocuments',
        method: 'get'
    });
}

/**
 * 查询综合推荐榜
 * @returns 推荐榜数组
 */
export function queryRecommendAPI(): Promise<ApiResult<DashboardHotResult[]> | undefined> {
    return request<DashboardHotResult[]>({
        url: '/home/recommend',
        method: 'get'
    });
}
