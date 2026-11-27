/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 聊天通讯录接口，覆盖我的聊天用户分页查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 我的聊天用户行，带会话空间id与未读数
 */
export interface ChatUserRow {
  /**
   * 用户id
   */
  id: number;

  /**
   * 用户姓名
   */
  name: string;

  /**
   * 部门名称
   */
  deptName?: string;

  /**
   * 部门全路径
   */
  deptPath?: string;

  /**
   * 未读消息数
   */
  noReadCount?: number;

  /**
   * 会话空间id
   */
  chatSpaceId?: number;
}

/**
 * 分页查询我的聊天用户列表，带会话空间id与未读数
 * @param params 查询参数，含 pageNo、pageSize、name
 * @returns 聊天用户分页数据
 */
export function pageUserMyListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<ChatUserRow>> | undefined> {
  return request<PageData<ChatUserRow>>({
    url: '/chat/user/pageMyList',
    method: 'get',
    params: params
  });
}
