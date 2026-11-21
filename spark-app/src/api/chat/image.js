import store from '@/store'

/**
 * 上传聊天图片，走系统附件上传，使用 uni.uploadFile
 * @param filePath 图片临时路径
 * @returns {Promise<any>}
 */
export function uploadChatImageAPI(filePath) {
  return new Promise((resolve, reject) => {
    const baseUrl = process.env.BASE_HTTP_API;
    const token = store.getters['user/getToken'] || '';
    uni.uploadFile({
      url: baseUrl + '/dms/upload',
      filePath: filePath,
      name: 'file',
      header: {
        'Authorization': token
      },
      success: (uploadFileRes) => {
        const data = JSON.parse(uploadFileRes.data);
        if (data.code === 200) {
          resolve(data);
        } else {
          reject(data);
        }
      },
      fail: (err) => {
        reject(err);
      }
    });
  });
}

/**
 * 下载聊天图片，走系统附件下载，使用 uni.downloadFile，返回可渲染的临时路径
 * @param objId 附件 id
 * @returns {Promise<string>}
 */
export function downloadChatImageAPI(objId) {
  return new Promise((resolve, reject) => {
    const baseUrl = process.env.BASE_HTTP_API;
    const token = store.getters['user/getToken'] || '';
    uni.downloadFile({
      url: baseUrl + '/dms/attachment/download?id=' + objId,
      header: {
        'Authorization': token
      },
      success: (downloadRes) => {
        if (downloadRes.statusCode === 200 && downloadRes.tempFilePath) {
          resolve(downloadRes.tempFilePath);
        } else {
          reject(downloadRes);
        }
      },
      fail: (err) => {
        reject(err);
      }
    });
  });
}
