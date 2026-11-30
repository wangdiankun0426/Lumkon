/**
 * DMS 上传接口
 * 整包上传与分片上传会话，字段对齐后端 DmsUploadController；附件类型复用 attachment.ts
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { AttachmentResult } from './attachment';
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
 * 整包上传查询参数，对齐后端 @RequestParam
 */
export interface UploadFileParams {
    /**
     * 归档目标父id，携带时上传完成归档为文档
     */
    prtId?: number | string;

    /**
     * 文档id，携带时上传完成生成文档新版本
     */
    docId?: number | string;

    /**
     * 文档分类id，null或不传表示未分类
     */
    categoryId?: number | string;
}

/**
 * 分片上传会话初始化参数，对齐后端 @RequestParam
 */
export interface InitUploadParams {
    /**
     * 文件名
     */
    fileName: string;

    /**
     * 文件总字节数
     */
    fileSize: number;

    /**
     * 分片总数
     */
    totalChunks: number;

    /**
     * 归档目标父id
     */
    prtId?: number | string;

    /**
     * 文档id，携带时合并后生成文档新版本
     */
    docId?: number | string;

    /**
     * 文档分类id，合并后归档到该分类
     */
    categoryId?: number | string;
}

/**
 * 单分片上传参数，对齐后端 @RequestParam
 */
export interface UploadChunkParams {
    /**
     * 分片上传会话id
     */
    uploadId: string;

    /**
     * 分片序号，从 0 开始
     */
    chunkIndex: number;
}

/**
 * 已上传分片查询参数
 */
export interface UploadChunksQuery {
    /**
     * 分片上传会话id
     */
    uploadId: string;
}

/**
 * 分片合并参数
 */
export interface MergeUploadParams {
    /**
     * 分片上传会话id
     */
    uploadId: string;
}

/**
 * 通用上传文件，携带 docId 生成文档新版本，携带 prtId 归档为文档，否则保存为附件
 * @param file 文件对象
 * @param params 归档参数
 * @returns 附件信息信封
 */
export function uploadFileAPI(file: File, params?: UploadFileParams): Promise<ApiResult<AttachmentResult> | undefined> {
    const formData = new FormData();
    formData.append('file', file);
    return request<AttachmentResult>({
        url: '/dms/upload',
        method: 'post',
        params,
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
    });
}

/**
 * 初始化分片上传会话
 * @param params 分片参数
 * @returns 上传会话id信封
 */
export function initUploadAPI(params: InitUploadParams): Promise<ApiResult<string> | undefined> {
    return request<string>({
        url: '/dms/upload/init',
        method: 'post',
        params
    });
}

/**
 * 上传单个分片
 * @param params 分片参数
 * @param chunkFile 分片文件
 * @returns 无数据信封
 */
export function uploadChunkAPI(params: UploadChunkParams, chunkFile: Blob): Promise<ApiResult<null> | undefined> {
    const formData = new FormData();
    formData.append('file', chunkFile);
    return request<null>({
        url: '/dms/upload/chunk',
        method: 'post',
        params,
        data: formData,
        headers: { 'Content-Type': 'multipart/form-data' }
    });
}

/**
 * 查询已上传的分片序号
 * @param params 查询参数
 * @returns 分片序号列表信封
 */
export function queryUploadChunksAPI(params: UploadChunksQuery): Promise<ApiResult<number[]> | undefined> {
    return request<number[]>({
        url: '/dms/upload/chunks',
        method: 'get',
        params
    });
}

/**
 * 合并分片，按会话携带的归档目标保存为文档或附件
 * @param params 合并参数
 * @returns 附件信息信封
 */
export function mergeUploadAPI(params: MergeUploadParams): Promise<ApiResult<AttachmentResult> | undefined> {
    return request<AttachmentResult>({
        url: '/dms/upload/merge',
        method: 'post',
        params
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
