/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 工作流运行实例接口，覆盖实例分页、详情、节点记录、运行与人工审核
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 运行实例列表行
 */
export interface WfInstanceRow {
  /**
   * 实例id
   */
  id: number;

  /**
   * 模板名称
   */
  templateName?: string;

  /**
   * 实例名称，历史字段与 templateName 兼容取用
   */
  name?: string;

  /**
   * 实例状态
   */
  status?: number;

  /**
   * 状态名称
   */
  statusName?: string;

  /**
   * 创建时间
   */
  createdDt?: string;

  /**
   * 运行耗时毫秒数
   */
  durationMs?: number;
}

/**
 * 待我审核实例行
 */
export interface WfReviewRow {
  /**
   * 节点运行记录id
   */
  nodeRunId?: number;

  /**
   * 所属实例id，跳转详情使用
   */
  instanceId: number;

  /**
   * 模板名称
   */
  templateName?: string;

  /**
   * 实例状态
   */
  status?: number;

  /**
   * 状态名称
   */
  statusName?: string;

  /**
   * 审核提示语
   */
  prompt?: string;

  /**
   * 提交人名称
   */
  createdByName?: string;

  /**
   * 创建时间
   */
  createdDt?: string;
}

/**
 * 运行实例详情
 */
export interface WfInstanceDetail {
  /**
   * 模板名称
   */
  templateName?: string;

  /**
   * 模板版本号
   */
  revNum?: string;

  /**
   * 实例状态
   */
  status?: number;

  /**
   * 状态名称
   */
  statusName?: string;

  /**
   * 运行耗时毫秒数
   */
  durationMs?: number;

  /**
   * 提交人名称
   */
  createdByName?: string;

  /**
   * 创建时间
   */
  createdDt?: string;

  /**
   * 失败错误信息
   */
  errorMsg?: string;
}

/**
 * 运行节点记录行
 */
export interface WfNodeRow {
  /**
   * 节点名称
   */
  nodeName?: string;

  /**
   * 节点类型
   */
  nodeType?: string;

  /**
   * 节点状态
   */
  status?: number;

  /**
   * 节点状态名称
   */
  statusName?: string;

  /**
   * 节点入参json
   */
  inputJson?: string;

  /**
   * 节点出参json
   */
  outputJson?: string;

  /**
   * 节点错误信息
   */
  errorMsg?: string;
}

/**
 * 提交人工审核参数
 */
export interface WorkflowReviewParams {
  /**
   * 实例id
   */
  instanceId: string | number;

  /**
   * 审核结论，true 通过 false 驳回
   */
  approved: boolean;

  /**
   * 审核意见
   */
  comment: string;
}

/**
 * 分页查询运行实例列表
 * @param query 查询参数，含 pageNo、pageSize
 * @returns 运行实例分页数据
 */
export function pageInstanceListAPI(query: Record<string, unknown>): Promise<ApiResult<PageData<WfInstanceRow>> | undefined> {
  return request<PageData<WfInstanceRow>>({
    url: '/workflow/instance/pageList',
    method: 'get',
    params: query
  });
}

/**
 * 查询运行实例详情
 * @param query 查询参数，含 id
 * @returns 运行实例详情
 */
export function queryInstanceDetailAPI(query: Record<string, unknown>): Promise<ApiResult<WfInstanceDetail> | undefined> {
  return request<WfInstanceDetail>({
    url: '/workflow/instance/detail',
    method: 'get',
    params: query
  });
}

/**
 * 查询运行节点记录
 * @param query 查询参数，含 instanceId
 * @returns 节点记录数组
 */
export function queryInstanceNodesAPI(query: Record<string, unknown>): Promise<ApiResult<WfNodeRow[]> | undefined> {
  return request<WfNodeRow[]>({
    url: '/workflow/instance/nodes',
    method: 'get',
    params: query
  });
}

/**
 * 运行工作流
 * @param data 运行参数
 * @returns 仅状态信封，移动端暂无消费点
 */
export function runWorkflowAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/workflow/instance/run',
    method: 'post',
    data: data
  });
}

/**
 * 分页查询待我审核实例
 * @param query 查询参数，含 pageNo、pageSize
 * @returns 待审核实例分页数据
 */
export function pageMyReviewListAPI(query: Record<string, unknown>): Promise<ApiResult<PageData<WfReviewRow>> | undefined> {
  return request<PageData<WfReviewRow>>({
    url: '/workflow/instance/pageMyReview',
    method: 'get',
    params: query
  });
}

/**
 * 提交人工审核
 * @param data 审核参数，instanceId/approved/comment
 * @returns 仅状态信封
 */
export function reviewWorkflowInstanceAPI(data: WorkflowReviewParams): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/workflow/instance/review',
    method: 'post',
    params: data
  });
}
