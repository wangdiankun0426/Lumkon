/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 工作台首页接口，覆盖综合推荐榜查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 综合推荐榜条目
 */
export interface HomeRecommendItem {
  /**
   * 推荐对象id
   */
  id: number;

  /**
   * 热度类型，model、agent、workflow
   */
  hotType: string;

  /**
   * 推荐对象名称
   */
  name?: string;

  /**
   * 使用次数
   */
  count?: number;
}

/**
 * 查询综合推荐榜
 * @returns 推荐条目数组
 */
export function queryRecommendAPI(): Promise<ApiResult<HomeRecommendItem[]> | undefined> {
  return request<HomeRecommendItem[]>({
    url: '/home/recommend',
    method: 'get'
  });
}
