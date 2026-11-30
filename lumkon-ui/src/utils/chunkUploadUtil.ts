import {
    initUploadAPI,
    uploadChunkAPI,
    queryUploadChunksAPI,
    mergeUploadAPI,
    uploadFileAPI
} from '@/api/dms/dms';
import { isOk } from '@/types/api';

// 默认分片阈值：1MB，不超过直接整包上传
const DEFAULT_THRESHOLD = 1024 * 1024;
// 默认分片大小：1MB
const DEFAULT_CHUNK_SIZE = 1024 * 1024;
// 默认分片并发数
const DEFAULT_CONCURRENCY = 3;
// 单片默认最大重试次数
const DEFAULT_MAX_RETRY = 3;

/**
 * 上传选项
 */
export interface ChunkUploadOptions {
    /**
     * 分片阈值，字节，不超过则整包上传，默认 1MB
     */
    threshold?: number;

    /**
     * 分片大小，字节，默认 1MB
     */
    chunkSize?: number;

    /**
     * 分片并发数，默认 3
     */
    concurrency?: number;

    /**
     * 单片最大重试次数，默认 3
     */
    maxRetry?: number;

    /**
     * 续传的上传会话id
     */
    uploadId?: string;

    /**
     * 归档目标父id，携带时上传完成自动归档为文档
     */
    prtId?: number | string;

    /**
     * 文档id，携带时上传完成自动生成文档新版本
     */
    docId?: number | string;

    /**
     * 文档分类id，归档为文档时挂到该分类
     */
    categoryId?: number | string;

    /**
     * 状态文案回调，如"开始分片：共 N 片"
     */
    onStatus?: (text: string) => void;

    /**
     * 进度回调
     */
    onProgress?: (progress: ChunkUploadProgress) => void;

    /**
     * 获取上传会话id的回调，用于断点续传
     */
    onUploadId?: (uploadId: string) => void;
}

/**
 * 上传进度信息
 */
export interface ChunkUploadProgress {
    /**
     * 百分比，0-100
     */
    percent: number;

    /**
     * 已上传字节数
     */
    uploadedBytes: number;

    /**
     * 文件总字节数
     */
    totalBytes: number;

    /**
     * 可读速率文本
     */
    speed: string;

    /**
     * 已上传分片数
     */
    uploadedChunks: number;

    /**
     * 分片总数
     */
    totalChunks: number;
}

/**
 * 分片上传失败时携带会话id的错误，供调用方断点续传
 */
export interface ChunkUploadError extends Error {
    /**
     * 上传会话id
     */
    uploadId?: string;
}

/**
 * 上传文件：不超过阈值直接整包上传，超过则分片上传，支持断点续传
 * @param file 待上传文件
 * @param options 上传选项
 * @returns 附件信息
 */
export async function chunkUploadFile(file: File, options: ChunkUploadOptions = {}): Promise<unknown> {
    const threshold = options.threshold || DEFAULT_THRESHOLD;
    if (file.size <= threshold) {
        return directUpload(file, options);
    }
    return chunkUpload(file, options);
}

/**
 * 整包直传，不超过阈值的小文件
 * @param file 待上传文件
 * @param options 上传选项
 * @returns 附件信息
 */
async function directUpload(file: File, options: ChunkUploadOptions): Promise<unknown> {
    const onStatus = options.onStatus || (() => {});
    const onProgress = options.onProgress || (() => {});
    onStatus('文件未超过 1MB，直接上传中');
    const res = await uploadFileAPI(file, { prtId: options.prtId, docId: options.docId, categoryId: options.categoryId });
    if (!isOk(res) || !res.data) {
        throw new Error(res?.message || '文件上传失败');
    }
    onProgress({
        percent: 100,
        uploadedBytes: file.size,
        totalBytes: file.size,
        speed: '',
        uploadedChunks: 0,
        totalChunks: 0
    });
    return res.data;
}

/**
 * 分片上传：初始化会话 -> 并发上传分片 -> 合并
 * @param file 待上传文件
 * @param options 上传选项
 * @returns 附件信息
 */
async function chunkUpload(file: File, options: ChunkUploadOptions): Promise<unknown> {
    const chunkSize = options.chunkSize || DEFAULT_CHUNK_SIZE;
    const concurrency = options.concurrency || DEFAULT_CONCURRENCY;
    const maxRetry = options.maxRetry || DEFAULT_MAX_RETRY;
    const onStatus = options.onStatus || (() => {});
    const onProgress = options.onProgress || (() => {});
    const totalChunks = Math.ceil(file.size / chunkSize);
    onStatus(`开始分片：共 ${totalChunks} 片，每片 ${formatFileSize(chunkSize)}`);

    // 已上传分片集合（断点续传时跳过）
    const uploadedSet = new Set<number>();
    let uploadId = options.uploadId;
    if (uploadId) {
        const chunksRes = await queryUploadChunksAPI({ uploadId });
        if (isOk(chunksRes) && Array.isArray(chunksRes.data)) {
            chunksRes.data.forEach((chunkIndex: number) => uploadedSet.add(chunkIndex));
        } else {
            // 会话已失效，改走新会话
            uploadId = undefined;
        }
    }
    if (!uploadId) {
        const initRes = await initUploadAPI({ fileName: file.name, fileSize: file.size, totalChunks, prtId: options.prtId, docId: options.docId, categoryId: options.categoryId });
        if (!isOk(initRes) || !initRes.data) {
            throw new Error(initRes?.message || '初始化分片上传失败');
        }
        uploadId = initRes.data;
    }
    // 暴露 uploadId 给调用方，用于断点续传
    if (options.onUploadId) {
        options.onUploadId(uploadId);
    }

    let uploadedBytes = 0;
    for (let i = 0; i < totalChunks; i++) {
        if (uploadedSet.has(i)) {
            uploadedBytes += chunkBytes(i, chunkSize, file.size);
        }
    }
    const startTime = Date.now();
    const reportProgress = () => {
        const elapsed = (Date.now() - startTime) / 1000;
        const speed = elapsed > 0 ? uploadedBytes / elapsed : 0;
        onProgress({
            percent: Math.floor(uploadedBytes / file.size * 100),
            uploadedBytes,
            totalBytes: file.size,
            speed: formatFileSize(speed) + '/s',
            uploadedChunks: uploadedSet.size,
            totalChunks
        });
    };

    const uploadChunkWithRetry = async (chunkIndex: number): Promise<void> => {
        const start = chunkIndex * chunkSize;
        const end = Math.min(start + chunkSize, file.size);
        const chunkFile = file.slice(start, end);
        for (let attempt = 0; attempt <= maxRetry; attempt++) {
            try {
                const res = await uploadChunkAPI({ uploadId, chunkIndex }, chunkFile);
                // 此处保留非谓词判断：isOk 的 false 分支会把 res 收窄为 undefined 丢失业务 message
                if (res && res.code === 200) {
                    uploadedSet.add(chunkIndex);
                    uploadedBytes += end - start;
                    onStatus(`分片上传中 ${uploadedSet.size}/${totalChunks}`);
                    reportProgress();
                    return;
                }
                throw new Error(res?.message || '分片上传失败');
            } catch (err) {
                if (attempt === maxRetry) {
                    // 记录会话id供断点续传使用
                    const uploadError = err as ChunkUploadError;
                    uploadError.uploadId = uploadId;
                    throw uploadError;
                }
            }
        }
    };

    const pendingList: number[] = [];
    for (let i = 0; i < totalChunks; i++) {
        if (!uploadedSet.has(i)) {
            pendingList.push(i);
        }
    }
    let nextIndex = 0;
    const worker = async () => {
        while (nextIndex < pendingList.length) {
            const chunkIndex = pendingList[nextIndex];
            nextIndex++;
            if (chunkIndex === undefined) {
                continue;
            }
            await uploadChunkWithRetry(chunkIndex);
        }
    };
    const workerList: Promise<void>[] = [];
    const workerCount = Math.min(concurrency, pendingList.length);
    for (let i = 0; i < workerCount; i++) {
        workerList.push(worker());
    }
    await Promise.all(workerList);

    onStatus('分片上传完成，服务器合并中');
    const mergeRes = await mergeUploadAPI({ uploadId });
    if (!isOk(mergeRes) || !mergeRes.data) {
        throw new Error(mergeRes?.message || '分片合并失败');
    }
    reportProgress();
    return mergeRes.data;
}

/**
 * 计算指定分片的字节数
 * @param chunkIndex 分片序号
 * @param chunkSize 分片大小
 * @param fileSize 文件总字节数
 * @returns 分片字节数
 */
function chunkBytes(chunkIndex: number, chunkSize: number, fileSize: number): number {
    const start = chunkIndex * chunkSize;
    const end = Math.min(start + chunkSize, fileSize);
    return end - start;
}

/**
 * 格式化文件大小
 * @param bytes 字节数
 * @returns 格式化大小
 */
function formatFileSize(bytes: number): string {
    if (!bytes || bytes <= 0) {
        return '0 B';
    }
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return (bytes / Math.pow(k, i)).toFixed(2) + ' ' + sizes[i];
}
