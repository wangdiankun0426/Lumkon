/**
 * DMS 文档管理接口
 * 文档分页、修改、删除、详情、下载与批量操作，字段对齐后端 DocumentController
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request, requestBlob } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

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
 * 文档行数据，对齐后端 DocumentResult
 */
export interface DocumentResult extends BaseResultFields {
    /**
     * 归属对象id
     */
    baseId?: number;

    /**
     * 归属对象类型
     */
    baseType?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 大小
     */
    size?: number;

    /**
     * 存储路径
     */
    path?: string;

    /**
     * 拓展名
     */
    ext?: string;

    /**
     * 当前版本号
     */
    versionNo?: number;

    /**
     * 文件大小字符串，后端派生字段恒有值
     */
    sizeStr?: string;

    /**
     * 所有者ID
     */
    ownerId?: number;

    /**
     * 所有者名称
     */
    ownerName?: string;

    /**
     * 父名称
     */
    prtName?: string;

    /**
     * 文档分类id
     */
    categoryId?: number;

    /**
     * 文档分类码
     */
    categoryCode?: string;

    /**
     * 文档分类名称
     */
    categoryName?: string;

    /**
     * 当前用户是否已关注
     */
    follow?: boolean;
}

/**
 * 文档查询参数，对齐后端 DocumentQuery 及父类 BaseQuery 可绑定字段
 */
export interface DocumentQuery {
    /**
     * 文档id
     */
    id?: number;

    /**
     * 归属对象id
     */
    baseId?: number;

    /**
     * 归属对象类型
     */
    baseType?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 大小
     */
    size?: number;

    /**
     * 存储路径
     */
    path?: string;

    /**
     * 拓展名
     */
    ext?: string;

    /**
     * 所有者ID
     */
    ownerId?: number;

    /**
     * 分块索引
     */
    chunkIndex?: number;

    /**
     * 文档分类码前缀，命中该分类及其全部子分类
     */
    categoryCode?: string;

    /**
     * 仅查询未分类文档
     */
    onlyUncategorized?: boolean;

    /**
     * 仅查询当前用户关注的文档
     */
    follow?: boolean;

    /**
     * 排序条件，键为字段名，值为 asc 或 desc
     */
    sorts?: Record<string, string>;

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
 * 文档修改与删除参数，对齐后端 DocumentVO，id 必填，POST 走查询参数绑定
 */
export interface DocumentSaveParams {
    /**
     * 文档id
     */
    id: number;

    /**
     * 归属对象id
     */
    baseId?: number;

    /**
     * 归属对象类型
     */
    baseType?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 大小
     */
    size?: number;

    /**
     * 存储路径
     */
    path?: string;

    /**
     * 拓展名
     */
    ext?: string;
}

/**
 * 文档关注参数
 */
export interface DocumentFollowParams {
    /**
     * 文档id
     */
    docId: number;
}

/**
 * 我的关注文档分页查询参数，对齐后端 DocumentFollowQuery
 */
export interface DocumentFollowQuery {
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
 * 我的关注文档行，对应后端 FollowDocumentResult
 */
export interface DocumentFollowRow {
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
     * 拓展名
     */
    ext?: string;

    /**
     * 归属对象类型
     */
    baseType?: number;

    /**
     * 所有者id
     */
    ownerId?: number;

    /**
     * 所有者名称
     */
    ownerName?: string;

    /**
     * 上传时间，格式 yyyy-MM-dd HH:mm:ss
     */
    uploadDt?: string;

    /**
     * 关注时间，格式 yyyy-MM-dd HH:mm:ss
     */
    followDt?: string;
}

/**
 * 文档下载参数，服务端要求 id 与 ext 均必填
 */
export interface DocumentDownloadParams {
    /**
     * 文档id
     */
    id: number;

    /**
     * 拓展名
     */
    ext: string;
}

/**
 * 分页查询文档
 * @param query 查询条件
 * @returns 文档分页信封
 */
export function pageDocumentListAPI(query: DocumentQuery): Promise<ApiResult<PageData<DocumentResult>> | undefined> {
    return request<PageData<DocumentResult>>({
        url: '/dms/document/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改文档
 * @param data 文档参数
 * @returns 无数据信封
 */
export function updateDocumentAPI(data: DocumentSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除文档
 * @param data 文档参数，仅 id 生效
 * @returns 无数据信封
 */
export function deleteDocumentAPI(data: DocumentSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询文档详情
 * @param query 查询条件，id 必填
 * @returns 文档详情信封
 */
export function queryDocumentDetailAPI(query: DocumentQuery): Promise<ApiResult<DocumentResult> | undefined> {
    return request<DocumentResult>({
        url: '/dms/document/detail',
        method: 'get',
        params: query
    });
}

/**
 * 下载文档，二进制流
 * @param query 查询条件，id 与 ext 必填
 * @returns Blob，601 场景解析为 undefined
 */
export function downloadDocumentAPI(query: DocumentDownloadParams): Promise<Blob | undefined> {
    return requestBlob({
        url: '/dms/document/download',
        method: 'get',
        params: query
    });
}

/**
 * 批量删除文档，ids 以数组参数传递
 * @param ids 文档ID列表
 * @returns 无数据信封
 */
export function batchDeleteDocumentAPI(ids: number[]): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/batchDelete',
        method: 'post',
        params: { ids }
    });
}

/**
 * 批量重新处理文档，ids 以数组参数传递
 * @param ids 文档ID列表
 * @returns 无数据信封
 */
export function batchResetDocumentEventAPI(ids: number[]): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/batchResetEvent',
        method: 'post',
        params: { ids }
    });
}

/**
 * 关注文档
 * @param data 关注参数
 * @returns 无数据信封
 */
export function followDocumentAPI(data: DocumentFollowParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/follow',
        method: 'post',
        params: data
    });
}

/**
 * 取消关注文档
 * @param data 关注参数
 * @returns 无数据信封
 */
export function unfollowDocumentAPI(data: DocumentFollowParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/unfollow',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询当前用户关注的文档列表
 * @param query 查询参数
 * @returns 关注文档分页信封
 */
export function pageDocumentFollowListAPI(query: DocumentFollowQuery): Promise<ApiResult<PageData<DocumentFollowRow>> | undefined> {
    return request<PageData<DocumentFollowRow>>({
        url: '/dms/document/followPageList',
        method: 'get',
        params: query
    });
}

/**
 * 我的回收站文档分页查询参数，对齐后端 DocumentRecycleQuery
 */
export interface DocumentRecycleQuery {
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
 * 我的回收站文档行，对应后端 DocumentRecycleResult
 */
export interface DocumentRecycleRow {
    /**
     * 回收站记录id
     */
    id?: number;

    /**
     * 文档id
     */
    docId?: number;

    /**
     * 文档名称
     */
    name?: string;

    /**
     * 拓展名
     */
    ext?: string;

    /**
     * 文档大小
     */
    size?: number;

    /**
     * 文档大小文本
     */
    sizeStr?: string;

    /**
     * 版本号
     */
    versionNo?: number;

    /**
     * 归属对象类型
     */
    baseType?: number;

    /**
     * 所有者名称
     */
    ownerName?: string;

    /**
     * 上传时间
     */
    uploadDt?: string;

    /**
     * 删除时间
     */
    createdDt?: string;
}

/**
 * 回收站操作参数
 */
export interface DocumentRecycleParams {
    /**
     * 回收站记录id
     */
    id: number;
}

/**
 * 分页查询当前用户的回收站文档
 * @param query 查询参数
 * @returns 回收站文档分页信封
 */
export function pageDocumentRecycleListAPI(query: DocumentRecycleQuery): Promise<ApiResult<PageData<DocumentRecycleRow>> | undefined> {
    return request<PageData<DocumentRecycleRow>>({
        url: '/dms/document/recyclePageList',
        method: 'get',
        params: query
    });
}

/**
 * 还原回收站文档
 * @param data 回收站操作参数
 * @returns 无数据信封
 */
export function restoreDocumentAPI(data: DocumentRecycleParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/restore',
        method: 'post',
        params: data
    });
}

/**
 * 彻底删除回收站文档
 * @param data 回收站操作参数
 * @returns 无数据信封
 */
export function purgeDocumentAPI(data: DocumentRecycleParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/purge',
        method: 'post',
        params: data
    });
}
