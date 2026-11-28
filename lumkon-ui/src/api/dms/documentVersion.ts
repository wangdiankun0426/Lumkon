/**
 * DMS 文档版本接口
 * 版本回滚、删除、分页与历史版本下载，字段对齐后端 DocumentVersionController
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
 * 文档版本行数据，对齐后端 DocumentVersionResult
 */
export interface DocumentVersionResult extends BaseResultFields {
    /**
     * 文档id
     */
    docId?: number;

    /**
     * 版本号
     */
    versionNo?: number;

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
     * 文件大小字符串，后端派生字段恒有值
     */
    sizeStr?: string;

    /**
     * 是否当前版本
     */
    currentFlag?: boolean;
}

/**
 * 文档版本分页查询参数，对齐后端 DocumentVersionQuery，服务端要求 docId 必填
 */
export interface DocumentVersionQuery {
    /**
     * 文档id
     */
    docId: number;

    /**
     * 版本号
     */
    versionNo?: number;

    /**
     * 拓展名
     */
    ext?: string;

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
 * 版本回滚与删除参数，对齐后端 DocumentVersionVO，版本行 id 必填
 */
export interface DocumentVersionParams {
    /**
     * 文档版本行id
     */
    id: number;
}

/**
 * 历史版本下载参数，服务端要求 id 与 ext 均必填
 */
export interface DocumentVersionDownloadParams {
    /**
     * 文档版本行id
     */
    id: number;

    /**
     * 拓展名
     */
    ext: string;
}

/**
 * 回滚文档版本
 * @param data 版本参数，id 必填
 * @returns 无数据信封
 */
export function rollbackDocumentVersionAPI(data: DocumentVersionParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/version/rollback',
        method: 'post',
        params: data
    });
}

/**
 * 删除文档历史版本
 * @param data 版本参数，id 必填
 * @returns 无数据信封
 */
export function deleteDocumentVersionAPI(data: DocumentVersionParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/document/version/delete',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询文档版本
 * @param query 查询参数，docId 必填
 * @returns 版本分页信封
 */
export function pageDocumentVersionListAPI(query: DocumentVersionQuery): Promise<ApiResult<PageData<DocumentVersionResult>> | undefined> {
    return request<PageData<DocumentVersionResult>>({
        url: '/dms/document/version/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 下载文档历史版本，二进制流
 * @param query 查询条件，id 与 ext 必填
 * @returns Blob，601 场景解析为 undefined
 */
export function downloadDocumentVersionAPI(query: DocumentVersionDownloadParams): Promise<Blob | undefined> {
    return requestBlob({
        url: '/dms/document/version/download',
        method: 'get',
        params: query
    });
}
