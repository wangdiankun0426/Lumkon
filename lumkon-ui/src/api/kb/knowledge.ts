/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 知识库接口，覆盖知识库分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 知识库行，对应后端 KnowledgeResult
 */
export interface KnowledgeRow {
    /**
     * 知识库id
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 父块大小
     */
    parentChunkSize?: number;

    /**
     * 子块大小
     */
    childChunkSize?: number;

    /**
     * 父块重叠
     */
    parentOverlap?: number;

    /**
     * 子块重叠
     */
    childOverlap?: number;

    /**
     * 分块策略: paragraph/line/sentence/word/character
     */
    chunkStrategy?: string;

    /**
     * 分块策略名称
     */
    chunkStrategyName?: string;

    /**
     * 是否生成QA
     */
    enableQa?: number;

    /**
     * 是否生成QA名称
     */
    enableQaName?: string;

    /**
     * 子块召回数
     */
    retrieveTopK?: number;

    /**
     * 最小相似度
     */
    minSimilarity?: number;

    /**
     * 向量模型id
     */
    vectorModelId?: number;

    /**
     * 排序模型id
     */
    rerankModelId?: number;

    /**
     * 状态
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 向量模型名称
     */
    vectorModelName?: string;

    /**
     * 排序模型名称
     */
    rerankModelName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * 创建人名称
     */
    createdByName?: string;
}

/**
 * 知识库分页查询参数，对应后端 KnowledgeQuery，附 BaseQuery 分页字段
 */
export interface KnowledgeQuery {
    /**
     * 名称，模糊匹配
     */
    name?: string;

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
 * 知识库详情查询参数，后端绑定 KnowledgeQuery，仅消费 id
 */
export interface KnowledgeDetailQuery {
    /**
     * 知识库id
     */
    id?: number;
}

/**
 * 知识库创建/修改参数，对应后端 KnowledgeVO
 */
export interface KnowledgeSaveParams {
    /**
     * 知识库id，修改时必传
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 父块大小
     */
    parentChunkSize?: number;

    /**
     * 子块大小
     */
    childChunkSize?: number;

    /**
     * 父块重叠
     */
    parentOverlap?: number;

    /**
     * 子块重叠
     */
    childOverlap?: number;

    /**
     * 分块策略: paragraph/line/sentence/word/character
     */
    chunkStrategy?: string;

    /**
     * 是否生成QA
     */
    enableQa?: number;

    /**
     * 子块召回数
     */
    retrieveTopK?: number;

    /**
     * 最小相似度
     */
    minSimilarity?: number;

    /**
     * 向量模型id
     */
    vectorModelId?: number;

    /**
     * 排序模型id
     */
    rerankModelId?: number;

    /**
     * 状态
     */
    status?: number;
}

/**
 * 知识库删除参数，后端绑定 KnowledgeVO，仅消费 id
 */
export interface KnowledgeDeleteParams {
    /**
     * 知识库id
     */
    id?: number;
}

/**
 * 分页查询知识库列表
 * @param query 查询条件
 * @returns 知识库分页数据
 */
export function pageKnowledgeListAPI(query: KnowledgeQuery): Promise<ApiResult<PageData<KnowledgeRow>> | undefined> {
    return request<PageData<KnowledgeRow>>({
        url: '/kb/knowledge/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询知识库详情
 * @param query { id } 知识库id
 * @returns 知识库详情
 */
export function queryKnowledgeDetailAPI(query: KnowledgeDetailQuery): Promise<ApiResult<KnowledgeRow> | undefined> {
    return request<KnowledgeRow>({
        url: '/kb/knowledge/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建知识库
 * @param data 知识库信息
 * @returns 仅状态信封
 */
export function createKnowledgeAPI(data: KnowledgeSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/knowledge/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改知识库
 * @param data 知识库信息
 * @returns 仅状态信封
 */
export function updateKnowledgeAPI(data: KnowledgeSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/knowledge/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除知识库
 * @param data { id } 知识库id
 * @returns 仅状态信封
 */
export function deleteKnowledgeAPI(data: KnowledgeDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kb/knowledge/delete',
        method: 'post',
        params: data
    });
}
