/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 租户接口，覆盖我的租户列表与默认租户切换
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 我的租户行，对应后端 TenantResult 中消费字段
 */
export interface TenantRow {
  /**
   * 租户id
   */
  id: number;

  /**
   * 租户名
   */
  name: string;

  /**
   * 服务截止时间
   */
  deadline?: string;
}

/**
 * 查询当前用户已加入且可用的租户列表
 * @returns 租户数组
 */
export function queryMyTenantListAPI(): Promise<ApiResult<TenantRow[]> | undefined> {
  return request<TenantRow[]>({
    url: '/sys/tenant/user/myList',
    method: 'get'
  });
}

/**
 * 切换当前用户默认租户
 * @param data 含 id 的租户参数
 * @returns 仅状态信封
 */
export function switchTenantAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/sys/tenant/user/switch',
    method: 'post',
    params: data
  });
}
