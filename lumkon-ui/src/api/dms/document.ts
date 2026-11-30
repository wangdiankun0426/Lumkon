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
     * 父ID
     */
    prtId?: number;

    /**
     * 文档归属类型
     */
    documentType?: number;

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
     * 父ID
     */
    prtId?: number;

    /**
     * 文档归属类型
     */
    documentType?: number;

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
     * 父ID
     */
    prtId?: number;

    /**
     * 文档归属类型
     */
    documentType?: number;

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
 * zip导入结果回报，对齐后端 ZipImportResult
 */
export interface ZipImportResult {
    /**
     * 成功创建的文档数量
     */
    createdCount?: number;

    /**
     * 新建的分类数量
     */
    createdCategoryCount?: number;

    /**
     * 后缀不支持被跳过的文件相对路径
     */
    skippedFiles?: string[];

    /**
     * 创建失败的文件相对路径
     */
    failedFiles?: string[];
}

/**
 * 批量移动文档到分类，categoryId 传0或不传表示移回未分类
 * @param ids 文档ID列表
 * @param categoryId 目标分类id
 * @returns 无数据信封
 */
export function batchMoveDocumentAPI(ids: number[], categoryId?: number): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/batchMove',
        method: 'post',
        params: { ids, categoryId }
    });
}

/**
 * zip整包导入，按文件夹层级自动建分类并创建文档
 * @param file zip压缩包
 * @param prtId 归档目标父id
 * @returns 导入结果信封
 */
export function importZipAPI(file: File, prtId: number): Promise<ApiResult<ZipImportResult> | undefined> {
    const formData = new FormData();
    formData.append('file', file);
    return request<ZipImportResult>({
        url: '/dms/upload/importZip',
        method: 'post',
        params: { prtId },
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
    });
}
