/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * LLM调用链路接口，覆盖链路聚合分页与span明细
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 调用链路聚合行，对应后端 LlmTraceResult
 */
export interface LlmTraceRow {
    /**
     * 聚合记录id
     */
    id?: number;

    /**
     * 链路追踪id
     */
    traceId?: string;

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
     * 链路开始时间
     */
    startDt?: string;

    /**
     * span总数
     */
    spanCount?: number;

    /**
     * 模型调用数
     */
    modelCount?: number;

    /**
     * 工具调用数
     */
    toolCount?: number;

    /**
     * 知识检索数
     */
    retrieveCount?: number;

    /**
     * 失败span数
     */
    errorCount?: number;

    /**
     * 总耗时毫秒
     */
    totalLatencyMs?: number;

    /**
     * 输入token总数
     */
    inputTokens?: number;

    /**
     * 输出token总数
     */
    outputTokens?: number;

    /**
     * 场景编码集合
     */
    scenes?: string;

    /**
     * 场景名称集合
     */
    sceneName?: string;
}

/**
 * 调用链路span明细行，对应后端 LlmTraceSpanResult
 */
export interface LlmTraceSpanRow {
    /**
     * span记录id
     */
    id?: number;

    /**
     * 链路追踪id
     */
    traceId?: string;

    /**
     * span唯一id
     */
    spanId?: string;

    /**
     * 父span id
     */
    parentSpanId?: string;

    /**
     * span类型：1模型，2工具，3检索
     */
    spanType?: number;

    /**
     * span类型名称
     */
    spanTypeName?: string;

    /**
     * 调用场景编码
     */
    scene?: string;

    /**
     * 调用场景名称
     */
    sceneName?: string;

    /**
     * 模型id
     */
    modelId?: number;

    /**
     * 模型名称
     */
    modelName?: string;

    /**
     * 工具名称
     */
    toolName?: string;

    /**
     * 检索来源：kb知识库，kg知识图谱
     */
    retrieveSource?: string;

    /**
     * 检索来源名称
     */
    retrieveSourceName?: string;

    /**
     * 状态：1成功，-1失败
     */
    status?: number;

    /**
     * 错误分类编码
     */
    errorType?: string;

    /**
     * 重试次数
     */
    retryCount?: number;

    /**
     * 是否经降级：0否，1是
     */
    fallbackFlag?: number;

    /**
     * 输入token数
     */
    inputTokens?: number;

    /**
     * 输出token数
     */
    outputTokens?: number;

    /**
     * 耗时毫秒
     */
    latencyMs?: number;

    /**
     * span开始时间
     */
    startDt?: string;
}

/**
 * 链路分页查询参数，对应后端 LlmTraceQuery，附 BaseQuery 分页字段
 */
export interface TracePageQuery {
    /**
     * 链路追踪id
     */
    traceId?: string;

    /**
     * 调用场景编码
     */
    scene?: string;

    /**
     * 使用人id
     */
    userId?: number;

    /**
     * 状态：1成功，-1失败
     */
    status?: number;

    /**
     * 起始时间，yyyy-MM-dd HH:mm:ss
     */
    startTime?: string;

    /**
     * 结束时间，yyyy-MM-dd HH:mm:ss
     */
    endTime?: string;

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
 * span明细查询参数，后端绑定 LlmTraceQuery，仅消费 traceId
 */
export interface TraceSpanQuery {
    /**
     * 链路追踪id
     */
    traceId?: string;
}

/**
 * 分页查询调用链路聚合列表
 * @param query 查询参数
 * @returns 链路分页数据
 */
export function pageTraceListAPI(query: TracePageQuery): Promise<ApiResult<PageData<LlmTraceRow>> | undefined> {
    return request<PageData<LlmTraceRow>>({
        url: '/llm/trace/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询单条链路的全部span明细
 * @param query { traceId } 链路id
 * @returns span明细数组
 */
export function queryTraceSpanListAPI(query: TraceSpanQuery): Promise<ApiResult<LlmTraceSpanRow[]> | undefined> {
    return request<LlmTraceSpanRow[]>({
        url: '/llm/trace/spanList',
        method: 'get',
        params: query
    });
}
