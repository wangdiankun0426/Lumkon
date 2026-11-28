/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 模型接口，覆盖模型分页列表与详情查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 模型列表行
 */
export interface ModelRow {
  /**
   * 模型id
   */
  id: number;

  /**
   * 模型名称
   */
  name: string;

  /**
   * 厂商名称
   */
  providerName?: string;
}

/**
 * 分页查询模型列表
 * @param query 查询参数，含 pageNo、pageSize
 * @returns 模型分页数据
 */
export function pageModelListAPI(query: Record<string, unknown>): Promise<ApiResult<PageData<ModelRow>> | undefined> {
  return request<PageData<ModelRow>>({
    url: '/llm/model/pageList',
    method: 'get',
    params: query
  });
}

/**
 * 查询模型详情，移动端暂无消费点，按列表行字段收口
 * @param query 查询参数，含 id
 * @returns 模型详情
 */
export function queryModelDetailAPI(query: Record<string, unknown>): Promise<ApiResult<ModelRow> | undefined> {
  return request<ModelRow>({
    url: '/llm/model/detail',
    method: 'get',
    params: query
  });
}
