/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 模型厂商接口，覆盖厂商分页列表查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 厂商列表行，对应后端 ProviderResult 主要字段
 */
export interface ProviderRow {
  /**
   * 厂商id
   */
  id: number;

  /**
   * 厂商名称
   */
  name?: string;

  /**
   * 厂商图标
   */
  icon?: string;

  /**
   * API地址
   */
  apiUrl?: string;

  /**
   * 厂商描述
   */
  description?: string;

  /**
   * 排序
   */
  orderNum?: number;

  /**
   * 熔断状态值
   */
  circuitState?: number;

  /**
   * 熔断状态名称
   */
  circuitStateName?: string;
}

/**
 * 分页查询厂商列表
 * @param query 查询参数，含 pageNo、pageSize
 * @returns 厂商分页数据
 */
export function pageProviderListAPI(query: Record<string, unknown>): Promise<ApiResult<PageData<ProviderRow>> | undefined> {
  return request<PageData<ProviderRow>>({
    url: '/llm/provider/pageList',
    method: 'get',
    params: query
  });
}
