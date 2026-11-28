/**
 * 工作流变量引用的来源计算
 * 配置面板与分支条件的节点数据下拉均展示全部节点输出，口径一致
 */
import { NODE_META, getNodeOutputs } from '../nodes/index.ts';

/**
 * 变量分组注入键
 */
export const WF_VARS_KEY = Symbol('wfVarGroups');

/**
 * 工作流节点数据
 */
interface WfNode {
    /**
     * 节点id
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
     * 节点配置
     */
    config?: Record<string, unknown>;
}

/**
 * 绑定表单字段
 */
interface WfFormField {
    /**
     * 字段标题
     */
    label: string;

    /**
     * 字段编码
     */
    code: string;
}

/**
 * 下拉选项条目
 */
interface VarItem {
    /**
     * 展示文案
     */
    label: string;

    /**
     * 变量引用串
     */
    value: string;
}

/**
 * 单节点输出分组
 */
interface NodeGroup {
    /**
     * 节点id
     */
    nodeId: string | undefined;

    /**
     * 节点名称
     */
    name: string | undefined;

    /**
     * 节点主题色
     */
    color: string;

    /**
     * 输出条目
     */
    items: VarItem[];
}

/**
 * 变量下拉分组
 */
export interface VarGroup {
    /**
     * 分组类型，input、form、formTxt、node
     */
    type: string;

    /**
     * 分组标题
     */
    title: string | undefined;

    /**
     * 分组选项
     */
    items: VarItem[];

    /**
     * 节点id，节点分组携带
     */
    nodeId?: string;

    /**
     * 节点主题色，节点分组携带
     */
    color?: string;
}

/**
 * 分支条件节点数据字段选项
 */
export interface NodeFieldOption {
    /**
     * 节点id
     */
    nodeId: string | undefined;

    /**
     * 节点名称
     */
    name: string | undefined;

    /**
     * 字段选项
     */
    options: VarItem[];
}

// 节点类型表按运行时类型串索引，转成字符串字典
const nodeMetaMap = NODE_META as unknown as Record<string, { color?: string } | undefined>;

/**
 * 构建全部节点的输出分组，供变量下拉的节点数据页签展示
 * @param nodes 全部节点
 * @returns 节点分组列表
 */
function buildAllNodeGroups(nodes: WfNode[]): NodeGroup[] {
  const groups: NodeGroup[] = [];
  nodes.forEach(node => {
    if (!node) return;
    const outputs = getNodeOutputs(node);
    if (!outputs.length) return;
    groups.push({
      nodeId: node.id,
      name: node.name,
      color: nodeMetaMap[node.type ?? '']?.color || '',
      items: outputs.map(out => ({ label: out.label, value: out.value }))
    });
  });
  return groups;
}

/**
 * 构建配置面板变量下拉的分组选项
 * @param node 当前选中节点，为 null 时返回空数组
 * @param nodes 全部节点
 * @param formFields 绑定表单字段，含 label 与 code
 * @returns 分组列表
 */
export function buildVarGroups(node: WfNode | null | undefined, nodes: WfNode[], formFields?: WfFormField[]): VarGroup[] {
  if (!node) return [];
  const groups: VarGroup[] = [];
  // 需求文本恒注入 valueMap.input，服务端无同名 showValue 键，故只提供 form 壳不提供 formTxt
  groups.push({
    type: 'input',
    title: '需求文本',
    items: [{ label: '需求文本', value: '#{form:input}#' }]
  });
  const fields = formFields || [];
  if (fields.length) {
    groups.push({
      type: 'form',
      title: '表单值',
      items: fields.map(f => ({ label: f.label, value: `#{form:${f.code}}#` }))
    });
    groups.push({
      type: 'formTxt',
      title: '表单显示值',
      items: fields.map(f => ({ label: f.label, value: `#{formTxt:${f.code}}#` }))
    });
  }
  buildAllNodeGroups(nodes).forEach(g => {
    groups.push({ type: 'node', title: g.name, nodeId: g.nodeId, color: g.color, items: g.items });
  });
  return groups;
}

/**
 * 构建分支条件「节点数据」字段下拉选项，展示全部节点输出，value 为 SpEL 扁平直拼键
 * @param nodes 全部节点
 * @returns 按节点分组的选项
 */
export function buildNodeFieldOptions(nodes: WfNode[]): NodeFieldOption[] {
  return buildAllNodeGroups(nodes).map(g => ({
    nodeId: g.nodeId,
    name: g.name,
    options: g.items.map(item => ({
      label: item.label,
      value: item.value.replace(/^#\{node:/, '').replace(/\}#$/, '')
    }))
  }));
}
