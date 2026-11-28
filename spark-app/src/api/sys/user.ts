/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 系统用户接口，覆盖用户分页、改密、密码规则与头像上传
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import store from '@/store';
import { request } from '@/api/request';
import { parseAs } from '@/utils/json';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 系统用户行
 */
export interface SysUserRow {
  /**
   * 用户id
   */
  id: number;

  /**
   * 用户姓名
   */
  name: string;
}

/**
 * 当前租户密码长度规则
 */
export interface PasswordRuleResult {
  /**
   * 密码最小长度
   */
  minLength: number;

  /**
   * 密码最大长度
   */
  maxLength: number;
}

/**
 * 分页查询用户列表
 * @param query 查询参数，含 page、pageNo、pageSize、name
 * @returns 用户分页数据
 */
export function pageUserListAPI(query: Record<string, unknown>): Promise<ApiResult<PageData<SysUserRow>> | undefined> {
  return request<PageData<SysUserRow>>({
    url: '/sys/user/pageList',
    method: 'get',
    params: query
  });
}

/**
 * 修改密码
 * @param data 含 oldPassword、newPassword、keyId 的加密参数
 * @returns 仅状态信封
 */
export function updatePasswordAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/sys/user/updatePassword',
    method: 'post',
    params: data
  });
}

/**
 * 查询当前租户密码长度规则
 * @returns 密码长度规则
 */
export function getPasswordRuleAPI(): Promise<ApiResult<PasswordRuleResult> | undefined> {
  return request<PasswordRuleResult>({
    url: '/sys/tenant/config/passwordRule',
    method: 'get'
  });
}

/**
 * 上传头像，使用 uni.uploadFile
 * @param filePath 文件路径
 * @returns 上传信封，仅消费状态码
 */
export function uploadAvatarAPI(filePath: string): Promise<ApiResult<null>> {
  return new Promise((resolve, reject) => {
    const baseUrl = process.env.BASE_HTTP_API;
    const token = (store.getters['user/getToken'] as string) || '';
    uni.uploadFile({
      url: baseUrl + '/sys/user/upload/avatar',
      filePath: filePath,
      name: 'file',
      header: {
        'Authorization': token
      },
      success: uploadFileRes => {
        const data = parseAs<ApiResult<null>>(uploadFileRes.data);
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
