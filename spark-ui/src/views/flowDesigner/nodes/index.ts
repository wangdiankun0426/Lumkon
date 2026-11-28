/**
 * 流程设计器（Flowable）节点类型表
 *
 * 每种类型一个独立组件，自带包裹/颜色/图标/标签等全部样式；
 * 元数据同时供画布定位（width/height）、未配置组件时的兜底渲染与右键菜单
 * （name/icon/color/bgColor）使用。
 *
 * 本模块同时收口流程设计器共享的数据结构（节点/连线/bpmJson 等），
 * 只读预览等场景传入的是原始 bpmJson 对象，故画布入参形状字段全可选。
 */
import StartNode from './StartNode.vue'
import EndNode from './EndNode.vue'
import GatewayNode from './GatewayNode.vue'
import UserTaskNode from './UserTaskNode.vue'
import type { Component } from 'vue'

export const NODE_COMPONENTS = {
  // 开始
  startEvent: StartNode,
  // 结束
  endEvent: EndNode,
  // 条件分支
  exclusiveGateway: GatewayNode,
  // 用户任务
  userTask: UserTaskNode
} as const

/**
 * 节点类型元数据：名称 + 默认尺寸 + 图标/配色
 * 只保留后端有处理逻辑的类型；未登记的类型画布走兜底渲染（用节点自带名称）
 */
export const NODE_META = {
  startEvent: { name: '开始', icon: 'VideoPlay', color: '#52c41a', bgColor: '#f6ffed', width: 196, height: 62 },
  endEvent: { name: '结束', icon: 'CircleClose', color: '#ff4d4f', bgColor: '#fff2f0', width: 196, height: 62 },
  exclusiveGateway: { name: '条件分支', icon: 'Share', color: '#fa8c16', bgColor: '#fffbe6', width: 196, height: 62 },
  userTask: { name: '用户任务', icon: 'User', color: '#1890ff', bgColor: '#e6f7ff', width: 196, height: 78 }
} as const

/** 设计器已登记的节点类型 */
export type FlowNodeKind = keyof typeof NODE_META

/** 单类型节点元数据条目 */
export type FlowNodeMeta = (typeof NODE_META)[FlowNodeKind]

/** 类型表按运行时字符串索引的查询视图，未登记类型取值为 undefined */
const nodeMetaMap = NODE_META as unknown as Record<string, FlowNodeMeta | undefined>

/**
 * 按类型字符串取节点元数据
 * @param type 节点类型，历史数据可能为空
 * @returns 元数据条目，未登记的类型返回 undefined
 */
export function nodeMetaOf(type?: string): FlowNodeMeta | undefined {
  return type ? nodeMetaMap[type] : undefined
}

/**
 * 画布节点数据：与 bpmJson 存储结构一致
 */
export type FlowNode = {
  /**
   * 节点 id
   */
  id: string;

  /**
   * 节点类型，历史数据可能含未登记类型故为宽字符串
   */
  type: string;

  /**
   * 节点名称
   */
  name?: string;

  /**
   * 画布坐标 x，由自动布局写入
   */
  x: number;

  /**
   * 画布坐标 y
   */
  y: number;

  /**
   * 节点宽，布局回写后用于渲染
   */
  width?: number;

  /**
   * 节点高
   */
  height?: number;

  /**
   * 审批人类型，用户任务专用
   */
  assigneeType?: string;

  /**
   * 审批人 id 串或表单字段编码
   */
  assignee?: string;

  /**
   * 审批人回显名称
   */
  assigneeLabel?: string;

  /**
   * 审批类型：1或签 2会签 3依次审批
   */
  approveType?: string;

  /**
   * 定时催办开关
   */
  urgeEnabled?: boolean;

  /**
   * 催办间隔小时
   */
  urgeInterval?: number;

  /**
   * 节点权限累加值
   */
  permission?: number;
}

/**
 * 画布节点宽松形状：只读预览传入原始 bpmJson 对象，字段可缺省
 */
export type FlowCanvasNode = {
  /**
   * 节点 id
   */
  id?: string;

  /**
   * 节点类型
   */
  type?: string;

  /**
   * 节点名称
   */
  name?: string;

  /**
   * 画布坐标 x
   */
  x?: number;

  /**
   * 画布坐标 y
   */
  y?: number;

  /**
   * 节点宽
   */
  width?: number;

  /**
   * 节点高
   */
  height?: number;

  /**
   * 审批人回显名称，用户任务节点卡消费
   */
  assigneeLabel?: string;

  /**
   * 审批人类型
   */
  assigneeType?: string;

  /**
   * 审批类型
   */
  approveType?: string;
}

/**
 * 连线数据：流程设计器以 sourceRef / targetRef 为起止键
 */
export type FlowSequence = {
  /**
   * 连线 id
   */
  id: string;

  /**
   * 源节点 id
   */
  sourceRef: string;

  /**
   * 目标节点 id
   */
  targetRef: string;

  /**
   * 连线名称标注
   */
  name?: string;

  /**
   * 分支条件 SpEL 表达式
   */
  conditionExpression?: string;
}

/**
 * 画布连线宽松形状：起止键名由 sourceKey / targetKey 动态传入故保留索引签名，
 * 只读预览传入原始 bpmJson 对象
 */
export type FlowCanvasSequence = {
  [key: string]: unknown;

  /**
   * 连线 id
   */
  id?: string;

  /**
   * 连线名称标注
   */
  name?: string;

  /**
   * 分支条件表达式
   */
  conditionExpression?: string;
}

/**
 * 流程通知配置项：随 bpmJson 持久化
 */
export type FlowNoticeItem = {
  /**
   * 通知类型：2待办 3完结 4驳回 5催办
   */
  type: number;

  /**
   * 页签名称
   */
  label: string;

  /**
   * 是否启用
   */
  enabled: boolean;

  /**
   * 通知内容，支持变量占位
   */
  content: string;

  /**
   * 通知人表达式
   */
  recipient: string;
}

/**
 * 节点任务参数值：随 bpmJson 持久化
 */
export type FlowTaskParam = {
  /**
   * 参数编码
   */
  code?: string;

  /**
   * 参数名称
   */
  name?: string;

  /**
   * 参数类型：2为变量选择框
   */
  type?: number;

  /**
   * 参数值
   */
  value?: string;
}

/**
 * 节点任务配置：随 bpmJson 持久化
 */
export type FlowNodeTask = {
  /**
   * 所属节点 id
   */
  nodeId: string;

  /**
   * 任务模板 id，未选择时为空串
   */
  taskTemplateId: number | '';

  /**
   * 任务模板名称
   */
  taskTemplateName?: string;

  /**
   * 执行时机：1节点开始 2节点结束
   */
  executeType?: number;

  /**
   * 节点内执行顺序
   */
  sort?: number;

  /**
   * 模板参数值列表
   */
  params?: FlowTaskParam[];
}

/**
 * 模板基础信息：与流程图一起随「保存流程」提交
 */
export type FlowTemplateBasicInfo = {
  /**
   * 模板名称
   */
  name: string;

  /**
   * 绑定表单 id，未绑定为 null
   */
  formId: number | null;

  /**
   * 流程类型
   */
  type: number;

  /**
   * 状态：0停用 1启用
   */
  status: number;

  /**
   * 备注
   */
  remark: string;
}

/**
 * 流程表单下拉项
 */
export type FlowFormOption = {
  /**
   * 表单名称
   */
  label?: string;

  /**
   * 表单 id
   */
  value: number;
}

/**
 * 设计器表单字段选项：后端字段行必有编码，value 收口为字符串供 el-option 绑定
 */
export type FlowFieldOption = {
  /**
   * 字段标题
   */
  label?: string;

  /**
   * 字段编码
   */
  value: string;

  /**
   * 控件类型，审批人「表单数据」来源过滤用
   */
  type?: string;
}

/**
 * bpmJson 反序列化结构：与保存提交的内容一致
 */
export type FlowBpmJson = {
  /**
   * 节点列表
   */
  nodes?: FlowNode[];

  /**
   * 连线列表
   */
  sequences?: FlowSequence[];

  /**
   * 流程通知配置
   */
  notices?: FlowNoticeItem[];

  /**
   * 节点任务配置
   */
  nodeTasks?: FlowNodeTask[];
}
