/**
 * DMS 文档事件接口
 * 文档处理事件详情与状态重置，字段对齐后端 DocumentEventController
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 后端 BaseResult 公共审计字段，空值经 NON_NULL 序列化时省略
 */
interface BaseResultFields {
    /**
     * id
     */
    id?: number;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 创建时间，格式 yyyy-MM-dd HH:mm:ss
     */
    createdDt?: string;

    /**
     * 修改人
     */
    updatedBy?: number;

    /**
     * 修改人名称
     */
    updatedByName?: string;

    /**
     * 修改时间，格式 yyyy-MM-dd HH:mm:ss
     */
    updatedDt?: string;

    /**
     * 删除标记位
     */
    deleteFlag?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 租户id
     */
    tenantId?: number;
}

/**
 * 文档事件详情，对齐后端 DocumentEventResult
 */
export interface DocumentEventResult extends BaseResultFields {
    /**
     * 文档id
     */
    docId?: number;

    /**
     * 提取文件内容状态
     */
    contentStatus?: number;

    /**
     * 提取文件内容状态名称
     */
    contentStatusName?: string;

    /**
     * 提取文件内容备注
     */
    contentRemark?: string;

    /**
     * 创建索引状态
     */
    indexStatus?: number;

    /**
     * 创建索引状态名称
     */
    indexStatusName?: string;

    /**
     * 创建索引备注
     */
    indexRemark?: string;

    /**
     * 分块状态
     */
    chunkStatus?: number;

    /**
     * 分块状态名称
     */
    chunkStatusName?: string;

    /**
     * 分块备注
     */
    chunkRemark?: string;

    /**
     * 向量化状态
     */
    vectorStatus?: number;

    /**
     * 向量化状态名称，后端声明为整型但序列化走字符串派生getter
     */
    vectorStatusName?: string;

    /**
     * 向量化备注
     */
    vectorRemark?: string;

    /**
     * 构建知识图谱状态
     */
    graphStatus?: number;

    /**
     * 构建知识图谱状态名称
     */
    graphStatusName?: string;

    /**
     * 构建知识图谱备注
     */
    graphRemark?: string;
}

/**
 * 文档事件详情查询参数，对齐后端 DocumentEventQuery，服务端按 docId 定位
 */
export interface DocumentEventQuery {
    /**
     * 文档id
     */
    docId: number;
}

/**
 * 文档事件重置参数，对齐后端 DocumentEventVO，事件行 id 必填
 */
export interface DocumentEventUpdateParams {
    /**
     * 文档事件行id
     */
    id: number;

    /**
     * 文档id
     */
    docId?: number;

    /**
     * 创建内容状态
     */
    contentStatus?: number;

    /**
     * 创建索引状态
     */
    indexStatus?: number;

    /**
     * 分块状态
     */
    chunkStatus?: number;

    /**
     * 向量化状态
     */
    vectorStatus?: number;

    /**
     * 构建知识图谱状态
     */
    graphStatus?: number;
}

/**
 * 查询文档事件详情
 * @param query 查询条件，docId 必填
 * @returns 文档事件信封
 */
export function queryDocumentEventDetailAPI(query: DocumentEventQuery): Promise<ApiResult<DocumentEventResult> | undefined> {
    return request<DocumentEventResult>({
        url: '/dms/document/event/detail',
        method: 'get',
        params: query
    });
}

/**
 * 修改文档事件，用于重置索引事件或向量化事件
 * @param data 事件参数，id 必填
 * @returns 无数据信封
 */
export function updateDocumentEventAPI(data: DocumentEventUpdateParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/event/update',
        method: 'post',
        params: data
    });
}
