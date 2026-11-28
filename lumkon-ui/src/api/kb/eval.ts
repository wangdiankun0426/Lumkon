/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 检索评估接口，覆盖评测集管理、题目全量保存与评测运行
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 评测题目行，对应后端 KbEvalItemResult
 */
export interface KbEvalItemRow {
    /**
     * 题目id
     */
    id?: number;

    /**
     * 评测集id
     */
    setId?: number;

    /**
     * 问题
     */
    question?: string;

    /**
     * 期望文档id列表，逗号分隔
     */
    expectDocIds?: string;
}

/**
 * 评测集行，对应后端 KbEvalSetResult
 */
export interface KbEvalSetRow {
    /**
     * 评测集id
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 知识库id
     */
    kbId?: number;

    /**
     * 知识库名称
     */
    kbName?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 题目数量
     */
    itemCount?: number;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * 题目列表，详情接口返回
     */
    items?: KbEvalItemRow[];
}

/**
 * 评测运行题目明细行，对应后端 KbEvalRunItemResult
 */
export interface KbEvalRunItemRow {
    /**
     * 明细id
     */
    id?: number;

    /**
     * 运行id
     */
    runId?: number;

    /**
     * 问题
     */
    question?: string;

    /**
     * 期望文档id列表，逗号分隔
     */
    expectDocIds?: string;

    /**
     * 召回文档id排名列表，逗号分隔
     */
    retrievedDocIds?: string;

    /**
     * 首个命中排名
     */
    firstHitRank?: number;

    /**
     * 是否命中
     */
    hit?: number;

    /**
     * 倒数排名
     */
    rr?: number;

    /**
     * 错误信息
     */
    errorMsg?: string;

    /**
     * 期望文档名称列表
     */
    expectDocNames?: string[];

    /**
     * 召回文档名称列表
     */
    retrievedDocNames?: string[];
}

/**
 * 评测运行行，对应后端 KbEvalRunResult
 */
export interface KbEvalRunRow {
    /**
     * 运行id
     */
    id?: number;

    /**
     * 评测集id
     */
    setId?: number;

    /**
     * 知识库id
     */
    kbId?: number;

    /**
     * 状态
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 题目总数
     */
    totalCount?: number;

    /**
     * 命中题数
     */
    hitCount?: number;

    /**
     * 命中率
     */
    hitRate?: number;

    /**
     * 平均倒数排名
     */
    mrr?: number;

    /**
     * 召回数量快照
     */
    topK?: number;

    /**
     * 向量模型id快照
     */
    vectorModelId?: number;

    /**
     * 向量模型名称
     */
    vectorModelName?: string;

    /**
     * 排序模型id快照
     */
    rerankModelId?: number;

    /**
     * 排序模型名称
     */
    rerankModelName?: string;

    /**
     * 最小相似度快照
     */
    minSimilarity?: number;

    /**
     * 错误信息
     */
    errorMsg?: string;

    /**
     * 耗时毫秒
     */
    durationMs?: number;

    /**
     * 创建人名称，触发人
     */
    createdByName?: string;

    /**
     * 创建时间，运行时间
     */
    createdDt?: string;

    /**
     * 题目明细列表，详情接口返回
     */
    items?: KbEvalRunItemRow[];
}

/**
 * 评测集分页查询参数，对应后端 KbEvalSetQuery，附 BaseQuery 分页字段
 */
export interface EvalSetQuery {
    /**
     * 名称，模糊匹配
     */
    name?: string;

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
 * 评测集详情查询参数，后端绑定 KbEvalSetQuery，仅消费 id
 */
export interface EvalSetDetailQuery {
    /**
     * 评测集id
     */
    id?: number;
}

/**
 * 评测集创建/修改参数，对应后端 KbEvalSetVO
 */
export interface EvalSetSaveParams {
    /**
     * 评测集id，修改时必传
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 知识库id
     */
    kbId?: number;

    /**
     * 描述
     */
    description?: string;
}

/**
 * 评测集删除参数，后端绑定 KbEvalSetVO，仅消费 id
 */
export interface EvalSetDeleteParams {
    /**
     * 评测集id
     */
    id?: number;
}

/**
 * 评测题目入参，对应后端 KbEvalItemVO
 */
export interface EvalItemParams {
    /**
     * 问题
     */
    question?: string;

    /**
     * 期望文档id列表，逗号分隔
     */
    expectDocIds?: string;
}

/**
 * 评测题目全量保存参数，对应后端 KbEvalItemBatchVO，走请求体
 */
export interface EvalItemsSaveParams {
    /**
     * 评测集id
     */
    setId?: number;

    /**
     * 题目列表
     */
    items?: EvalItemParams[];
}

/**
 * 发起评测参数，对应后端 KbEvalRunVO
 */
export interface EvalRunParams {
    /**
     * 评测集id
     */
    setId?: number;
}

/**
 * 评测运行分页查询参数，对应后端 KbEvalRunQuery，附 BaseQuery 分页字段
 */
export interface EvalRunQuery {
    /**
     * 评测集id
     */
    setId?: number;

    /**
     * 状态
     */
    status?: number;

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
 * 评测运行详情查询参数，后端绑定 KbEvalRunQuery，仅消费 id
 */
export interface EvalRunDetailQuery {
    /**
     * 运行id
     */
    id?: number;
}

/**
 * 分页查询评测集列表
 * @param query 查询条件
 * @returns 评测集分页数据
 */
export function pageEvalSetListAPI(query: EvalSetQuery): Promise<ApiResult<PageData<KbEvalSetRow>> | undefined> {
    return request<PageData<KbEvalSetRow>>({
        url: '/kb/eval/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询评测集详情，含题目列表
 * @param query { id } 评测集id
 * @returns 评测集详情
 */
export function queryEvalSetDetailAPI(query: EvalSetDetailQuery): Promise<ApiResult<KbEvalSetRow> | undefined> {
    return request<KbEvalSetRow>({
        url: '/kb/eval/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建评测集
 * @param data 评测集信息
 * @returns 仅状态信封
 */
export function createEvalSetAPI(data: EvalSetSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/eval/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改评测集
 * @param data 评测集信息
 * @returns 仅状态信封
 */
export function updateEvalSetAPI(data: EvalSetSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/eval/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除评测集
 * @param data { id } 评测集id
 * @returns 仅状态信封
 */
export function deleteEvalSetAPI(data: EvalSetDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/eval/delete',
        method: 'post',
        params: data
    });
}

/**
 * 全量保存评测题目，列表可能超8KB走body
 * @param data { setId, items } 题目批量参数
 * @returns 仅状态信封
 */
export function saveEvalItemsAPI(data: EvalItemsSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/eval/saveItems',
        method: 'post',
        data: data
    });
}

/**
 * 发起检索评估
 * @param data { setId } 评测集id
 * @returns 新建运行id
 */
export function runEvalAPI(data: EvalRunParams): Promise<ApiResult<number> | undefined> {
    return request<number>({
        url: '/kb/eval/run',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询评测运行列表
 * @param query 查询条件
 * @returns 评测运行分页数据
 */
export function pageEvalRunListAPI(query: EvalRunQuery): Promise<ApiResult<PageData<KbEvalRunRow>> | undefined> {
    return request<PageData<KbEvalRunRow>>({
        url: '/kb/eval/run/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询评测运行详情，含题目明细
 * @param query { id } 运行id
 * @returns 评测运行详情
 */
export function queryEvalRunDetailAPI(query: EvalRunDetailQuery): Promise<ApiResult<KbEvalRunRow> | undefined> {
    return request<KbEvalRunRow>({
        url: '/kb/eval/run/detail',
        method: 'get',
        params: query
    });
}
