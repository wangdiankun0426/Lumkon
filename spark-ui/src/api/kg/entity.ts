/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 知识图谱实体接口，覆盖实体分页检索、详情、增删改与LLM实体消解
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 实体行，对应后端 KgEntityResult
 */
export interface KgEntityRow {
    /**
     * 实体id
     */
    id?: number;

    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 图谱名称
     */
    graphName?: string;

    /**
     * 实体名称
     */
    name?: string;

    /**
     * 实体类型
     */
    type?: string;

    /**
     * 实体描述
     */
    description?: string;

    /**
     * 来源id
     */
    sourceId?: number;

    /**
     * 状态
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 实体消解单组明细，对应后端消解报告 details 元素
 */
export interface KgResolveDetailRow {
    /**
     * 主实体名称
     */
    main?: string;

    /**
     * 被合并实体名称列表
     */
    merged?: string[];

    /**
     * 合并理由
     */
    reason?: string;
}

/**
 * 实体消解报告，对应后端 resolve 接口返回的 Map 结构
 */
export interface KgResolveReport {
    /**
     * 消解组数
     */
    groupCount?: number;

    /**
     * 合并实体数
     */
    mergedCount?: number;

    /**
     * 消解明细列表
     */
    details?: KgResolveDetailRow[];
}

/**
 * 实体分页查询参数，对应后端 KgEntityQuery，附 BaseQuery 分页字段
 */
export interface KgEntityPageQuery {
    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 实体名称，模糊匹配
     */
    name?: string;

    /**
     * 实体类型
     */
    type?: string;

    /**
     * 来源id
     */
    sourceId?: number;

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
 * 实体详情查询参数，后端绑定 KgEntityQuery，仅消费 id
 */
export interface KgEntityDetailQuery {
    /**
     * 实体id
     */
    id?: number;
}

/**
 * 实体创建/修改参数，对应后端 KgEntityVO
 */
export interface KgEntitySaveParams {
    /**
     * 实体id，修改时必传
     */
    id?: number;

    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 实体名称
     */
    name?: string;

    /**
     * 实体类型
     */
    type?: string;

    /**
     * 实体描述
     */
    description?: string;

    /**
     * 来源id，接口创建存用户id，文档解析存文档id
     */
    sourceId?: number;

    /**
     * 状态（0-无效 1-有效）
     */
    status?: number;
}

/**
 * 实体删除参数，后端绑定 KgEntityVO，仅消费 id
 */
export interface KgEntityDeleteParams {
    /**
     * 实体id
     */
    id?: number;
}

/**
 * 实体消解参数，后端 @RequestParam graphId
 */
export interface KgEntityResolveParams {
    /**
     * 图谱id
     */
    graphId?: number;
}

/**
 * 分页查询实体列表
 * @param query 查询条件
 * @returns 实体分页数据
 */
export function pageEntityListAPI(query: KgEntityPageQuery): Promise<ApiResult<PageData<KgEntityRow>> | undefined> {
    return request<PageData<KgEntityRow>>({
        url: '/kg/entity/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询实体详情
 * @param query { id } 实体id
 * @returns 实体详情
 */
export function queryEntityDetailAPI(query: KgEntityDetailQuery): Promise<ApiResult<KgEntityRow> | undefined> {
    return request<KgEntityRow>({
        url: '/kg/entity/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建实体
 * @param data 实体信息
 * @returns 仅状态信封
 */
export function createEntityAPI(data: KgEntitySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/entity/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改实体
 * @param data 实体信息
 * @returns 仅状态信封
 */
export function updateEntityAPI(data: KgEntitySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/entity/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除实体
 * @param data { id } 实体id
 * @returns 仅状态信封
 */
export function deleteEntityAPI(data: KgEntityDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/entity/delete',
        method: 'post',
        params: data
    });
}

/**
 * LLM实体消解，按类型分批判重并直接合并
 * @param data { graphId } 图谱id
 * @returns 消解报告
 */
export function resolveEntityAPI(data: KgEntityResolveParams): Promise<ApiResult<KgResolveReport> | undefined> {
    return request<KgResolveReport>({
        url: '/kg/entity/resolve',
        method: 'post',
        params: data
    });
}
