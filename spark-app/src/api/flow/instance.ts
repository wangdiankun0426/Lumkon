/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 流程实例接口，覆盖我的申请、待办、已办、抄送列表与审批操作
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { FormValueItem } from '@/api/form/formValue';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 流程实例行，对应后端 FlowInstanceResult 中列表消费字段
 */
export interface FlowInstanceRow {
  /**
   * 流程实例id
   */
  id: number;

  /**
   * 实例id，历史字段当前服务端不返回，消费方与 id 兼容取用
   */
  instanceId?: number;

  /**
   * 流程实例名称
   */
  name?: string;

  /**
   * 实例名称，历史字段当前服务端不返回，消费方与 name 兼容取用
   */
  instanceName?: string;

  /**
   * 流程实例状态
   */
  status?: number;

  /**
   * 状态名称
   */
  statusName?: string;

  /**
   * 流程类型名称
   */
  typeName?: string;

  /**
   * 紧急程度名称
   */
  levelName?: string;

  /**
   * 创建人名称
   */
  createdByName?: string;

  /**
   * 创建时间
   */
  createdDt?: string;
}

/**
 * 流程节点审批意见行
 */
export interface FlowDiscussRow {
  /**
   * 意见id
   */
  id?: number;

  /**
   * 审批人名称
   */
  assigneeName?: string;

  /**
   * 审批状态
   */
  status?: number;

  /**
   * 审批状态名称
   */
  statusName?: string;

  /**
   * 审批意见内容
   */
  discuss?: string;

  /**
   * 创建时间
   */
  createdDt?: string;
}

/**
 * 流程实例节点行
 */
export interface FlowInstanceNodeRow {
  /**
   * 节点id
   */
  id?: number;

  /**
   * 节点名称
   */
  name?: string;

  /**
   * 节点状态
   */
  status?: number;

  /**
   * 节点状态名称
   */
  statusName?: string;

  /**
   * 待审批人名称
   */
  unAssigneeName?: string;

  /**
   * 审批意见列表
   */
  discusses?: FlowDiscussRow[];
}

/**
 * 流程实例详情，对应后端 FlowInstanceResult 中详情消费字段
 */
export interface FlowInstanceDetail extends FlowInstanceRow {
  /**
   * 紧急程度
   */
  level?: number;

  /**
   * 申请部门名称
   */
  deptName?: string;

  /**
   * 流程实例描述
   */
  description?: string;

  /**
   * 表单json
   */
  formJson?: string;

  /**
   * 表单值列表
   */
  values?: FormValueItem[];

  /**
   * 节点列表
   */
  nodes?: FlowInstanceNodeRow[];

  /**
   * 待审批节点id
   */
  nodeId?: number;

  /**
   * 节点操作权限位掩码
   */
  permission?: number;
}

/**
 * 分页查询我申请的流程实例
 * @param params 查询参数
 * @returns 流程实例分页数据
 */
export function pageMyApplicationListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<FlowInstanceRow>> | undefined> {
  return request<PageData<FlowInstanceRow>>({
    url: '/flow/instance/pageMyApplicationList',
    method: 'get',
    params: params
  });
}

/**
 * 分页查询我的待办流程实例
 * @param params 查询参数
 * @returns 流程实例分页数据
 */
export function pageMyTodoListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<FlowInstanceRow>> | undefined> {
  return request<PageData<FlowInstanceRow>>({
    url: '/flow/instance/pageMyTodoList',
    method: 'get',
    params: params
  });
}

/**
 * 分页查询我的已办流程实例
 * @param params 查询参数
 * @returns 流程实例分页数据
 */
export function pageMyDoneListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<FlowInstanceRow>> | undefined> {
  return request<PageData<FlowInstanceRow>>({
    url: '/flow/instance/pageMyDoneList',
    method: 'get',
    params: params
  });
}

/**
 * 分页查询我的抄送列表
 * @param params 查询参数
 * @returns 流程实例分页数据
 */
export function pageCopyMyListAPI(params: Record<string, unknown>): Promise<ApiResult<PageData<FlowInstanceRow>> | undefined> {
  return request<PageData<FlowInstanceRow>>({
    url: '/flow/instance/pageCopyMyList',
    method: 'get',
    params: params
  });
}

/**
 * 查询流程实例详情
 * @param params 查询参数 {id: 实例id}
 * @returns 流程实例详情
 */
export function showInstanceDetailAPI(params: Record<string, unknown>): Promise<ApiResult<FlowInstanceDetail> | undefined> {
  return request<FlowInstanceDetail>({
    url: '/flow/instance/showDetail',
    method: 'get',
    params: params
  });
}

/**
 * 审批流程实例，通过或驳回
 * @param data 审批参数
 * @returns 仅状态信封
 */
export function approvalFlowInstanceAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/flow/instance/approval',
    method: 'post',
    params: data
  });
}

/**
 * 催办流程实例
 * @param data 催办参数
 * @returns 仅状态信封
 */
export function urgeFlowInstanceAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/flow/instance/urge',
    method: 'post',
    params: data
  });
}

/**
 * 转办流程实例
 * @param data 转办参数
 * @returns 仅状态信封
 */
export function transferFlowInstanceAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/flow/instance/transfer',
    method: 'post',
    params: data
  });
}

/**
 * 加签流程实例
 * @param data 加签参数
 * @returns 仅状态信封
 */
export function addSignFlowInstanceAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/flow/instance/addSign',
    method: 'post',
    params: data
  });
}

/**
 * 撤回流程实例
 * @param data 撤回参数
 * @returns 仅状态信封
 */
export function recallFlowInstanceAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/flow/instance/recall',
    method: 'post',
    data: data
  });
}

/**
 * 抄送流程实例
 * @param data 抄送参数
 * @returns 仅状态信封
 */
export function copyFlowInstanceAPI(data: Record<string, unknown>): Promise<ApiResult<null> | undefined> {
  return request<null>({
    url: '/flow/instance/copy',
    method: 'post',
    data: data
  });
}
