/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 智能体接口，覆盖智能体分页列表查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 智能体列表行
 */
export interface AgentRow {
  /**
   * 智能体id
   */
  id: number;

  /**
   * 智能体名称
   */
  name: string;

  /**
   * 智能体描述
   */
  description?: string;
}

/**
 * 查询智能体列表
 * @param params 查询参数，含 pageNo、pageSize
 * @returns 智能体分页数据
 */
export function agentPageListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<AgentRow>> | undefined> {
  return request<PageData<AgentRow>>({
    url: '/llm/agent/pageList',
    method: 'get',
    params: params
  });
}
