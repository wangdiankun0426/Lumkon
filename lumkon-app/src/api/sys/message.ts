/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 站内消息接口，覆盖我的消息分页、分类计数与已读标记
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 我的消息行
 */
export interface MessageRow {
  /**
   * 消息id
   */
  id: number;

  /**
   * 消息类型
   */
  type?: number;

  /**
   * 消息标题
   */
  title?: string;

  /**
   * 消息内容
   */
  content?: string;

  /**
   * 创建时间
   */
  createdDt?: string;

  /**
   * 已读标记，0 未读 1 已读
   */
  readFlag?: number;

  /**
   * 关联业务id，流程类消息用于跳转详情
   */
  refId?: number;
}

/**
 * 我的消息分类计数
 */
export interface MessageCountResult {
  /**
   * 全部条数
   */
  total: number;

  /**
   * 未读条数
   */
  unread: number;

  /**
   * 已读条数
   */
  readCount: number;
}

/**
 * 分页查询当前用户消息列表
 * @param params 查询参数，含 pageNo、pageSize 与 filterType，filterType 取 all、unread、read
 * @returns 消息分页数据
 */
export function pageMyMessageListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<MessageRow>> | undefined> {
  return request<PageData<MessageRow>>({
    url: '/sys/message/pageMyList',
    method: 'get',
    params: params
  });
}

/**
 * 查询我的消息分类计数，覆盖全部、未读、已读
 * @returns 分类计数
 */
export function queryMyMessageCountAPI(): Promise<ApiResult<MessageCountResult> | undefined> {
  return request<MessageCountResult>({
    url: '/sys/message/myCount',
    method: 'get'
  });
}

/**
 * 标记消息已读，已读状态在服务端持久化，重复调用幂等
 * @param data 消息数据，至少含 id
 * @returns 仅状态信封
 */
export function readMessageAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/sys/message/read',
    method: 'post',
    params: data
  });
}
