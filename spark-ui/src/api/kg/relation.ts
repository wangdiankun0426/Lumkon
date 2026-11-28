/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 知识图谱关系接口，覆盖关系分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 关系行，对应后端 KgRelationResult
 */
export interface KgRelationRow {
    /**
     * 关系id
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
     * 头实体id
     */
    headEntityId?: number;

    /**
     * 头实体名称
     */
    headEntityName?: string;

    /**
     * 尾实体id
     */
    tailEntityId?: number;

    /**
     * 尾实体名称
     */
    tailEntityName?: string;

    /**
     * 关系类型
     */
    relationType?: string;

    /**
     * 关系权重
     */
    weight?: number;

    /**
     * 来源id，接口创建存用户id，文档解析存文档id
     */
    sourceId?: number;

    /**
     * 来源类型
     */
    sourceType?: number;

    /**
     * 来源类型名称
     */
    sourceTypeName?: string;

    /**
     * 置信度分数
     */
    confidence?: number;

    /**
     * 状态（0-无效 1-有效）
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
 * 关系分页查询参数，对应后端 KgRelationQuery，附 BaseQuery 分页字段
 */
export interface KgRelationPageQuery {
    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 头实体id
     */
    headEntityId?: number;

    /**
     * 尾实体id
     */
    tailEntityId?: number;

    /**
     * 关系类型
     */
    relationType?: string;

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
 * 关系详情查询参数，后端绑定 KgRelationQuery，仅消费 id
 */
export interface KgRelationDetailQuery {
    /**
     * 关系id
     */
    id?: number;
}

/**
 * 关系创建/修改参数，对应后端 KgRelationVO
 */
export interface KgRelationSaveParams {
    /**
     * 关系id，修改时必传
     */
    id?: number;

    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 头实体id
     */
    headEntityId?: number;

    /**
     * 尾实体id
     */
    tailEntityId?: number;

    /**
     * 关系类型
     */
    relationType?: string;

    /**
     * 关系权重
     */
    weight?: number;

    /**
     * 来源id，接口创建存用户id，文档解析存文档id
     */
    sourceId?: number;

    /**
     * 来源类型
     */
    sourceType?: number;

    /**
     * 置信度分数
     */
    confidence?: number;

    /**
     * 状态
     */
    status?: number;
}

/**
 * 关系删除参数，后端绑定 KgRelationVO，仅消费 id
 */
export interface KgRelationDeleteParams {
    /**
     * 关系id
     */
    id?: number;
}

/**
 * 分页查询关系列表
 * @param query 查询条件
 * @returns 关系分页数据
 */
export function pageRelationListAPI(query: KgRelationPageQuery): Promise<ApiResult<PageData<KgRelationRow>> | undefined> {
    return request<PageData<KgRelationRow>>({
        url: '/kg/relation/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询关系详情
 * @param query { id } 关系id
 * @returns 关系详情
 */
export function queryRelationDetailAPI(query: KgRelationDetailQuery): Promise<ApiResult<KgRelationRow> | undefined> {
    return request<KgRelationRow>({
        url: '/kg/relation/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建关系
 * @param data 关系信息
 * @returns 仅状态信封
 */
export function createRelationAPI(data: KgRelationSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/relation/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改关系
 * @param data 关系信息
 * @returns 仅状态信封
 */
export function updateRelationAPI(data: KgRelationSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/relation/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除关系
 * @param data { id } 关系id
 * @returns 仅状态信封
 */
export function deleteRelationAPI(data: KgRelationDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/relation/delete',
        method: 'post',
        params: data
    });
}
