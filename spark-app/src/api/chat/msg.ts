/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 聊天消息接口，覆盖未读拉取、历史分页与失败重试
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 聊天消息附件，对应后端 ChatMsgAttResult 中消费字段
 */
export interface ChatMsgAttRow {
  /**
   * 关联对象id
   */
  objId: number;

  /**
   * 关联对象名称
   */
  objName?: string;
}

/**
 * 聊天消息行，对应后端 ChatMsgResult 中消费字段
 */
export interface ChatMsgRow {
  /**
   * 消息id
   */
  id: number;

  /**
   * 会话空间id
   */
  spaceId: number;

  /**
   * 发送人id
   */
  senderId: number;

  /**
   * 接收人id
   */
  receiverId: number;

  /**
   * 消息内容
   */
  message: string;

  /**
   * 创建时间
   */
  createdDt?: string;

  /**
   * 失败错误分类，成功消息不返回
   */
  errorType?: string;

  /**
   * 用户图片附件列表
   */
  images?: ChatMsgAttRow[];

  /**
   * 工作流实例附件列表
   */
  workflowInstances?: ChatMsgAttRow[];
}

/**
 * 获取未读消息列表，服务端同时标记已读
 * @param params 查询参数，含 spaceId
 * @returns 未读消息数组
 */
export function getNoReadMsgListAPI(params: Record<string, unknown>): Promise<ApiResult<ChatMsgRow[]> | undefined> {
  return request<ChatMsgRow[]>({
    url: '/chat/msg/noReadList',
    method: 'get',
    params: params
  });
}

/**
 * 分页查询消息列表
 * @param params 查询参数，含 spaceId、pageNo、pageSize
 * @returns 消息分页数据
 */
export function pageMsgListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<ChatMsgRow>> | undefined> {
  return request<PageData<ChatMsgRow>>({
    url: '/chat/msg/pageList',
    method: 'get',
    params: params
  });
}

/**
 * 重试失败消息
 * @param params 查询参数，id为失败消息id
 * @returns 仅状态信封
 */
export function retryMsgAPI(params: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/chat/msg/retry',
    method: 'post',
    params: params
  });
}
