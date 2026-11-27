/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 表单数据接口，覆盖按对象查询表单值详情
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 表单值行，对应后端 FormObjValueResult 中消费字段
 */
export interface FormValueItem {
  /**
   * 字段code
   */
  code: string;

  /**
   * 字段值
   */
  value?: string;

  /**
   * 字段展示值
   */
  showValue?: string;
}

/**
 * 表单数据详情，对应后端 FormObjResult 中消费字段
 */
export interface FormValueDetail {
  /**
   * 表单json
   */
  formJson?: string;

  /**
   * 表单值列表
   */
  values?: FormValueItem[];
}

/**
 * 查询表单数据
 * @param query 查询参数 {objId: 实例ID}
 * @returns 表单数据详情
 */
export function detailFormValueAPI(query: Record<string, unknown>): Promise<ApiResult<FormValueDetail> | undefined> {
  return request<FormValueDetail>({
    url: '/form/value/detail',
    method: 'get',
    params: query
  });
}
