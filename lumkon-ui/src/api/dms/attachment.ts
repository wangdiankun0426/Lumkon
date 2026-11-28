/**
 * DMS 系统附件接口
 * 附件详情与附件下载，字段对齐后端 AttachmentController 与 AttachmentResult
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request, requestBlob } from '@/api/request';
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
 * 系统附件详情，对齐后端 AttachmentResult
 */
export interface AttachmentResult extends BaseResultFields {
    /**
     * 文件名称
     */
    name?: string;

    /**
     * 文件大小
     */
    size?: number;

    /**
     * 文件大小字符串，后端派生字段恒有值
     */
    sizeStr?: string;

    /**
     * 存储路径
     */
    path?: string;

    /**
     * 拓展名
     */
    ext?: string;

    /**
     * 上传人ID
     */
    ownerId?: number;

    /**
     * 上传人名称
     */
    ownerName?: string;

    /**
     * 归档文档id
     */
    docId?: number;
}

/**
 * 附件详情查询参数，对齐后端 AttachmentQuery，服务端要求 id 必填
 */
export interface AttachmentQuery {
    /**
     * 附件id
     */
    id: number;

    /**
     * 文件名称，模糊查询
     */
    name?: string;

    /**
     * 上传人ID
     */
    ownerId?: number;

    /**
     * 所属部门id
     */
    deptId?: number;
}

/**
 * 附件下载参数，服务端要求 id 必填
 */
export interface AttachmentDownloadParams {
    /**
     * 附件id
     */
    id: number;
}

/**
 * 查询系统附件详情
 * @param query 查询条件
 * @returns 附件信息信封
 */
export function queryAttachmentDetailAPI(query: AttachmentQuery): Promise<ApiResult<AttachmentResult> | undefined> {
    return request<AttachmentResult>({
        url: '/dms/attachment/detail',
        method: 'get',
        params: query
    });
}

/**
 * 下载系统附件，二进制流
 * @param query 查询条件
 * @returns Blob，601 场景解析为 undefined
 */
export function downloadAttachmentAPI(query: AttachmentDownloadParams): Promise<Blob | undefined> {
    return requestBlob({
        url: '/dms/attachment/download',
        method: 'get',
        params: query
    });
}
