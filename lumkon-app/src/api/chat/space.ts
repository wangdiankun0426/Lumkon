/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 会话空间接口，覆盖创建会话与我的AI会话分页检索
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 创建会话空间结果
 */
export interface ChatSpaceCreateResult {
  /**
   * 会话空间id
   */
  spaceId: number;
}

/**
 * 会话空间行
 */
export interface ChatSpaceRow {
  /**
   * 会话空间id
   */
  spaceId: number;

  /**
   * 会话标题
   */
  title?: string;

  /**
   * 模型名称
   */
  modelName?: string;

  /**
   * 创建时间
   */
  createdDt?: string;
}

/**
 * 创建聊天空间
 * @param data 含 senderId、receiverId 的创建参数
 * @returns 新建会话空间id
 */
export function createChatSpaceAPI(data: Record<string, unknown>): Promise<ApiResult<ChatSpaceCreateResult> | undefined> {
  return request<ChatSpaceCreateResult>({
    url: '/chat/space/create',
    method: 'post',
    params: data
  });
}

/**
 * 创建AI会话
 * @param data 含 receiverId 的创建参数
 * @returns 新建会话空间id
 */
export function createAiChatSpaceAPI(data: Record<string, unknown>): Promise<ApiResult<ChatSpaceCreateResult> | undefined> {
  return request<ChatSpaceCreateResult>({
    url: '/chat/space/aiCreate',
    method: 'post',
    params: data
  });
}

/**
 * 分页查询我的AI会话列表，支持按接收人与标题检索
 * @param params 查询参数，含 spaceType、receiverId、title、pageNo、pageSize
 * @returns 会话空间分页数据
 */
export function pageMyChatSpaceListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<ChatSpaceRow>> | undefined> {
  return request<PageData<ChatSpaceRow>>({
    url: '/chat/space/pageMyList',
    method: 'get',
    params: params
  });
}
