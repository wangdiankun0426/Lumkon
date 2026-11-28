/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 聊天图片上传与下载，走系统附件通道，使用 uni 原生能力绕过 request 拦截器
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import store from '@/store';
import { parseAs } from '@/utils/json';
import type { ApiResult } from '@/types/api';

/**
 * 附件上传结果，对应后端 AttachmentResult 中消费字段
 */
export interface DmsUploadResult {
  /**
   * 附件id
   */
  id: number;
}

/**
 * 上传聊天图片，走系统附件上传，使用 uni.uploadFile
 * @param filePath 图片临时路径
 * @returns 上传信封，成功时 data.id 为附件id
 */
export function uploadChatImageAPI(filePath: string): Promise<ApiResult<DmsUploadResult>> {
  return new Promise((resolve, reject) => {
    const baseUrl = process.env.BASE_HTTP_API;
    const token = (store.getters['user/getToken'] as string) || '';
    uni.uploadFile({
      url: baseUrl + '/dms/upload',
      filePath: filePath,
      name: 'file',
      header: {
        'Authorization': token
      },
      success: uploadFileRes => {
        const data = parseAs<ApiResult<DmsUploadResult>>(uploadFileRes.data);
        if (data.code === 200) {
          resolve(data);
        } else {
          reject(data);
        }
      },
      fail: err => {
        reject(err);
      }
    });
  });
}

/**
 * 下载聊天图片，走系统附件下载，使用 uni.downloadFile，返回可渲染的临时路径
 * @param objId 附件 id
 * @returns 图片本地临时路径
 */
export function downloadChatImageAPI(objId: number): Promise<string> {
  return new Promise((resolve, reject) => {
    const baseUrl = process.env.BASE_HTTP_API;
    const token = (store.getters['user/getToken'] as string) || '';
    uni.downloadFile({
      url: baseUrl + '/dms/attachment/download?id=' + objId,
      header: {
        'Authorization': token
      },
      success: downloadRes => {
        if (downloadRes.statusCode === 200 && downloadRes.tempFilePath) {
          resolve(downloadRes.tempFilePath);
        } else {
          reject(downloadRes);
        }
      },
      fail: err => {
        reject(err);
      }
    });
  });
}
