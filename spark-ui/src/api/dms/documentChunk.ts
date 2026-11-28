/**
 * DMS 文档分块接口
 * 分块与QA分页、统计、重新分块与内容编辑，行数据为 ES 原始 _source 映射
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 分块分页查询参数，文档id走后端 DocumentQuery 的 id 字段
 */
export interface DocumentChunkQuery {
    /**
     * 文档id
     */
    id: number;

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
 * 分块QA分页查询参数，服务端要求 id 与 chunkIndex 均必填
 */
export interface DocumentChunkQAQuery {
    /**
     * 文档id
     */
    id: number;

    /**
     * 分块索引，从 1 开始
     */
    chunkIndex: number;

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
 * 分块行数据，对齐 ES 分块索引 _source，时间字段为毫秒时间戳
 */
export interface DocumentChunkRow {
    /**
     * 分块id
     */
    id?: number;

    /**
     * 父ID
     */
    prtId?: number;

    /**
     * 文档归属类型
     */
    documentType?: number;

    /**
     * 文档id
     */
    docId?: number;

    /**
     * 分块索引，从 1 开始
     */
    chunkIndex?: number;

    /**
     * 分块内容
     */
    content?: string;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 创建时间，ES 原始毫秒时间戳
     */
    createdDt?: number;

    /**
     * 修改人
     */
    updatedBy?: number;

    /**
     * 修改时间，ES 原始毫秒时间戳
     */
    updatedDt?: number;
}

/**
 * 分块QA行数据，对齐 ES QA 索引 _source，时间字段为毫秒时间戳
 */
export interface DocumentChunkQARow {
    /**
     * QA行id
     */
    id?: number;

    /**
     * 所属分块id
     */
    chunkId?: number;

    /**
     * 父ID
     */
    prtId?: number;

    /**
     * 文档归属类型
     */
    documentType?: number;

    /**
     * 文档id
     */
    docId?: number;

    /**
     * 问题
     */
    question?: string;

    /**
     * 答案
     */
    answer?: string;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 创建时间，ES 原始毫秒时间戳
     */
    createdDt?: number;

    /**
     * 修改人
     */
    updatedBy?: number;

    /**
     * 修改时间，ES 原始毫秒时间戳
     */
    updatedDt?: number;
}

/**
 * 分块统计信息，对齐后端返回 Map 键
 */
export interface DocumentChunkStats {
    /**
     * 分块总数
     */
    chunkCount?: number;

    /**
     * 分块策略，默认 paragraph
     */
    chunkStrategy?: string;
}

/**
 * 分块内容编辑参数，对齐后端普通入参
 */
export interface ChunkUpdateParams {
    /**
     * 文档id
     */
    docId: number;

    /**
     * 分块索引
     */
    chunkIndex: number;

    /**
     * 分块内容
     */
    content: string;
}

/**
 * 分页查询文档分块
 * @param query 查询条件，文档id走 id 字段
 * @returns 分块分页信封
 */
export function pageDocumentChunkListAPI(query: DocumentChunkQuery): Promise<ApiResult<PageData<DocumentChunkRow>> | undefined> {
    return request<PageData<DocumentChunkRow>>({
        url: '/dms/document/chunk/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询文档分块QA，chunkIndex 必填
 * @param query 查询条件
 * @returns QA分页信封
 */
export function pageDocumentChunkQAListAPI(query: DocumentChunkQAQuery): Promise<ApiResult<PageData<DocumentChunkQARow>> | undefined> {
    return request<PageData<DocumentChunkQARow>>({
        url: '/dms/document/chunk/pageQAList',
        method: 'get',
        params: query
    });
}

/**
 * 查询文档分块统计信息
 * @param docId 文档id
 * @returns 统计信息信封
 */
export function getDocumentChunkStatsAPI(docId: number): Promise<ApiResult<DocumentChunkStats> | undefined> {
    return request<DocumentChunkStats>({
        url: '/dms/document/chunk/stats',
        method: 'get',
        params: { docId }
    });
}

/**
 * 重新分块文档
 * @param docId 文档id
 * @returns 无数据信封
 */
export function rechunkDocumentAPI(docId: number): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/chunk/rechunk',
        method: 'get',
        params: { docId }
    });
}

/**
 * 编辑分块内容
 * @param data 编辑参数
 * @returns 无数据信封
 */
export function updateChunkAPI(data: ChunkUpdateParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/chunk/update',
        method: 'post',
        params: data
    });
}
