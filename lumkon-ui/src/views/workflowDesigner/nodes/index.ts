/**
 * AI 工作流设计器（DAG）节点类型表
 *
 * NODE_META 供节点卡渲染（name/icon/color/bgColor）、节点选择器分组（group/desc）
 * 与画布定位（width/height）使用；userTask 为历史数据兼容类型，不进选择器分组。
 */

/**
 * 节点宽高，画布定位与几何计算共用
 */
export const NODE_SIZE = { width: 196, height: 62 } as const

/**
 * 代码执行节点默认脚本
 */
export const DEFAULT_PYTHON_CODE = 'def main(params):\n    # params 为入参字典，按需取用\n    text = params.get("text", "")\n    return {\n        "result": text,\n    }\n'

/**
 * 节点类型元数据条目
 */
export type WfNodeMeta = {
    /**
     * 类型中文名
     */
    name: string;

    /**
     * 图标名，取全局注册的 Element Plus 图标
     */
    icon: string;

    /**
     * 主题色
     */
    color: string;

    /**
     * 浅色底
     */
    bgColor: string;

    /**
     * 选择器分组名，null 表示不进选择器
     */
    group: string | null;

    /**
     * 类型说明
     */
    desc: string;
};

/**
 * 节点类型键表，as const 供 keyof 推导类型联合
 */
export const NODE_META = {
  // 流程控制
  startEvent: { name: '开始', icon: 'VideoPlay', color: '#52c41a', bgColor: '#f6ffed', group: 'flow', desc: '流程起点，接收表单输入' },
  endEvent: { name: '结束', icon: 'CircleClose', color: '#ff4d4f', bgColor: '#fff2f0', group: 'flow', desc: '流程终点，输出执行结果' },
  exclusiveGateway: { name: '条件分支', icon: 'Share', color: '#fa8c16', bgColor: '#fffbe6', group: 'flow', desc: '按条件分流，自动带两条分支' },
  iteration: { name: '迭代', icon: 'Refresh', color: '#fa541c', bgColor: '#fff2e8', group: 'flow', desc: '逐项执行子工作流并聚合输出' },
  // AI 能力
  llmTask: { name: 'LLM模型', icon: 'Cpu', color: '#004fc5', bgColor: '#e8f0fd', group: 'ai', desc: '调用大模型生成内容' },
  agentTask: { name: 'Agent任务', icon: 'MagicStick', color: '#722ed1', bgColor: '#f9f0ff', group: 'ai', desc: '带工具与记忆的智能体' },
  kbSearch: { name: '知识库检索', icon: 'Search', color: '#eb2f96', bgColor: '#fff0f6', group: 'ai', desc: '向量召回 Top K 片段' },
  kgSearch: { name: '知识图谱检索', icon: 'Share', color: '#2f54eb', bgColor: '#f0f5ff', group: 'ai', desc: '按实体关系查询图谱' },
  // 系统能力
  docParse: { name: '文档解析', icon: 'Document', color: '#13c2c2', bgColor: '#e6fffb', group: 'system', desc: 'PDF / Word 抽取正文' },
  kbArchive: { name: '知识库归档', icon: 'Collection', color: '#237804', bgColor: '#f6ffed', group: 'system', desc: '文档归档到知识库' },
  notify: { name: '发送通知', icon: 'Bell', color: '#722ed1', bgColor: '#f9f0ff', group: 'system', desc: '站内消息通知指定用户' },
  humanReview: { name: '人工审核', icon: 'UserFilled', color: '#fa8c16', bgColor: '#fffbe6', group: 'system', desc: '挂起等待人工审核' },
  // 工具
  codeExecute: { name: '代码执行', icon: 'Monitor', color: '#1890ff', bgColor: '#e6f7ff', group: 'tool', desc: '执行 Python 脚本' },
  // 历史数据兼容，不在选择器中提供
  userTask: { name: '用户任务', icon: 'User', color: '#1890ff', bgColor: '#e6f7ff', group: null, desc: '挂起等待用户处理' },
  parallelGateway: { name: '并行网关', icon: 'CopyDocument', color: '#13c2c2', bgColor: '#e6fffb', group: null, desc: '历史并行分支节点，已不再提供新建' },
  // 条件分支自动生成的分支占位：点击后选择要执行的节点类型
  placeholder: { name: '待添加节点', icon: 'Plus', color: '#8fa0bb', bgColor: '#eef2f8', group: null, desc: '点击选择要执行的节点' }
} as const

/**
 * 节点类型联合，取自元数据键表
 */
export type WfNodeKind = keyof typeof NODE_META

/**
 * 节点类型串的元数据字典，运行时类型收敛为键表条目
 */
const NODE_META_BY_TYPE = NODE_META as Record<string, WfNodeMeta | undefined>

/**
 * 选择器分组表
 */
export const NODE_GROUPS = [
  { name: 'flow', title: '流程控制' },
  { name: 'ai', title: 'AI能力' },
  { name: 'system', title: '系统能力' },
  { name: 'tool', title: '工具' }
] as const

/** 节点选择器可选类型：分组存在且非开始/结束端点 */
export const PICKER_TYPES = (Object.keys(NODE_META) as WfNodeKind[])
  .filter(type => NODE_META[type].group && type !== 'startEvent' && type !== 'endEvent')

/**
 * 节点输出键定义
 */
export type WfNodeOutputDef = {
    /**
     * 输出键名
     */
    key: string;

    /**
     * 输出中文名
     */
    label: string;
};

// 各执行器节点的输出键注册表，与后端 Executor 的 buildOutput 对齐，作为输出变量的单一事实来源
export const NODE_OUTPUTS = {
  llmTask: [{ key: 'text', label: '模型响应' }],
  agentTask: [{ key: 'text', label: 'Agent响应' }],
  kbSearch: [
    { key: 'result', label: '检索结果' },
    { key: 'content', label: '检索内容' },
    { key: 'count', label: '命中条数' },
    { key: 'references', label: '引用来源' },
    { key: 'json', label: '原始JSON' }
  ],
  kgSearch: [
    { key: 'result', label: '查询结果' },
    { key: 'content', label: '图谱内容' },
    { key: 'count', label: '三元组数' },
    { key: 'json', label: '原始JSON' }
  ],
  docParse: [
    { key: 'result', label: '处理结果' },
    { key: 'content', label: '文档内容' },
    { key: 'attId', label: '文档ID' }
  ],
  kbArchive: [
    { key: 'kbId', label: '知识库ID' },
    { key: 'fileId', label: '归档后文档ID' }
  ],
  humanReview: [
    { key: 'approved', label: '审核结果' },
    { key: 'comment', label: '审核意见' }
  ],
  iteration: [
    { key: 'results', label: '结果数组' },
    { key: 'count', label: '迭代条数' },
    { key: 'text', label: '汇总文本' },
    { key: 'failedCount', label: '失败条数' }
  ],
  notify: []
} as const

/**
 * 运行时类型串到输出注册表的字典
 */
const NODE_OUTPUTS_BY_TYPE: Record<string, readonly WfNodeOutputDef[] | undefined> = NODE_OUTPUTS

/**
 * 节点输出引用变量
 */
export type WfNodeOutput = {
    /**
     * 输出键名
     */
    key: string;

    /**
     * 输出中文名
     */
    label: string;

    /**
     * 变量引用串，形如 #{node:节点id键名}#
     */
    value: string;
};

/**
 * 输入输出声明行，outputs/inputs/defaultOutputs 共用形状
 */
export type WfVarDecl = {
    /**
     * 参数名
     */
    name?: string;

    /**
     * 键名
     */
    key?: string;

    /**
     * 默认值或变量引用
     */
    value?: string;
};

/**
 * 节点配置，dag JSON 反序列化后的宽松结构，已知键按用途标注类型
 */
export type WfNodeConfig = {
    /**
     * 输出声明行，codeExecute 为 参数名+键名，endEvent 为 键名+值
     */
    outputs?: WfVarDecl[];

    /**
     * 代码执行输入参数声明行
     */
    inputs?: WfVarDecl[];

    /**
     * 默认输出策略下的键值对
     */
    defaultOutputs?: WfVarDecl[];

    /**
     * 失败时策略，none 终止 / defaultValue 默认值 / failBranch 失败分支
     */
    errorStrategy?: string;

    /**
     * 节点执行超时毫秒
     */
    timeoutMs?: number;

    /**
     * 失败重试次数
     */
    maxRetries?: number;

    /**
     * 首次重试间隔毫秒
     */
    retryInitialInterval?: number;

    /**
     * 重试间隔递增倍数
     */
    retryMultiplier?: number;

    /**
     * 重试间隔上限毫秒
     */
    retryMaxInterval?: number;

    /**
     * LLM 模型id
     */
    modelId?: number | null;

    /**
     * 提示词或审核提示
     */
    prompt?: string;

    /**
     * 智能体id
     */
    agentId?: number | null;

    /**
     * Agent 任务描述
     */
    task?: string;

    /**
     * Agent 记忆ID
     */
    memoryId?: string;

    /**
     * 知识库多选值，历史数据为逗号分隔串
     */
    kbIds?: string | Array<string | number>;

    /**
     * 检索问题
     */
    query?: string;

    /**
     * 检索返回条数
     */
    topK?: number;

    /**
     * 知识图谱多选值，历史数据为串
     */
    graphId?: string | Array<string | number>;

    /**
     * 文档字段变量引用
     */
    fileCode?: string;

    /**
     * 归档目标知识库id
     */
    knowledgeId?: number | null;

    /**
     * 通知标题变量引用
     */
    titleCode?: string;

    /**
     * 通知内容变量引用
     */
    contentCode?: string;

    /**
     * 通知接收人变量引用
     */
    userCode?: string;

    /**
     * 通知所属对象变量引用
     */
    refCode?: string;

    /**
     * Python 脚本文本
     */
    code?: string;

    /**
     * 审核人多选值，历史数据为逗号分隔串
     */
    reviewerIds?: string | Array<string | number>;

    /**
     * 迭代子工作流模板id
     */
    templateId?: number | null;

    /**
     * 迭代数组变量引用
     */
    itemsVar?: string;

    /**
     * 迭代上限条数
     */
    maxIterations?: number;

    /**
     * 单项失败策略，abort 终止 / skip 跳过
     */
    failStrategy?: string;

    /**
     * 单项输出键
     */
    outputKey?: string;

    /**
     * 其余未声明键透传
     */
    [key: string]: unknown;
};

/**
 * 设计器 DAG 节点
 */
export type WfDagNode = {
    /**
     * 节点id，形如 n_<时间戳>
     */
    id: string;

    /**
     * 节点类型串，历史数据可能不在键表内
     */
    type: string;

    /**
     * 节点名称
     */
    name: string;

    /**
     * 画布横坐标
     */
    x: number;

    /**
     * 画布纵坐标
     */
    y: number;

    /**
     * 停用标记
     */
    disabled?: boolean;

    /**
     * 节点配置
     */
    config: WfNodeConfig;

    /**
     * 其余扩展键
     */
    [key: string]: unknown;
};

/**
 * 连线分支标记，与后端 DTO 的 branchType 对齐，目前仅失败分支
 */
export type WfEdgeBranchType = 'fail';

/**
 * 设计器 DAG 连线
 */
export type WfDagEdge = {
    /**
     * 连线id，形如 s_<时间戳>_<序号>
     */
    id: string;

    /**
     * 源节点id
     */
    source: string;

    /**
     * 目标节点id
     */
    target: string;

    /**
     * 分支名称
     */
    name?: string;

    /**
     * 条件表达式，SpEL 文本
     */
    conditionExpression?: string;

    /**
     * 分支标记，fail 为失败分支出边
     */
    branchType?: WfEdgeBranchType;

    /**
     * 其余扩展键
     */
    [key: string]: unknown;
};

/**
 * 属性面板表单态，节点深拷贝，未选中时各键缺省
 */
export type WfFormModel = {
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
     * 画布横坐标
     */
    x?: number;

    /**
     * 画布纵坐标
     */
    y?: number;

    /**
     * 停用标记
     */
    disabled?: boolean;

    /**
     * 节点配置，面板写入前保证存在
     */
    config: WfNodeConfig;
};

/**
 * 输出变量计算可消费的节点结构，兼容 DAG 节点与预览侧的松散形状
 */
export type WfNodeLike = {
    /**
     * 节点id
     */
    id?: string;

    /**
     * 节点类型串
     */
    type?: unknown;

    /**
     * 节点名称
     */
    name?: unknown;

    /**
     * 节点配置，宽松值内部收窄
     */
    config?: unknown;

    /**
     * 停用标记
     */
    disabled?: unknown;
};

/**
 * 按运行时类型串取节点元数据
 * @param type 节点类型
 * @returns 元数据条目，未注册类型返回 undefined
 */
export function getNodeMeta(type: unknown): WfNodeMeta | undefined {
  return typeof type === 'string' ? NODE_META_BY_TYPE[type] : undefined
}

/**
 * 收敛配置里的声明键值行，非对象元素与空键跳过
 * @param raw 配置原始值
 * @returns 带键名的声明行列表
 */
function readDeclRows(raw: unknown): Array<{ key: string; name?: string }> {
  const list = Array.isArray(raw) ? raw : []
  const rows: Array<{ key: string; name?: string }> = []
  list.forEach(item => {
    if (item === null || typeof item !== 'object') return
    // 数组成员收窄为对象后按未知值字典读取
    const row = item as Record<string, unknown>
    const key = typeof row.key === 'string' ? row.key : ''
    if (!key) return
    rows.push({ key, name: typeof row.name === 'string' ? row.name : undefined })
  })
  return rows
}

/**
 * 节点可供下游引用的输出变量
 * codeExecute 与 endEvent 由 config.outputs 声明动态决定，llmTask 在固定 text 外叠加声明的响应键，其余类型查注册表
 * 配置默认值或失败分支策略时追加默认输出键与错误变量
 * @param node 节点数据
 * @returns value 形如 #{node:节点id键名}#
 */
export function getNodeOutputs(node: WfNodeLike | null | undefined): WfNodeOutput[] {
  if (!node) return []
  const config = getNodeConfig(node)
  const declared: Array<{ key: string; label: string }> = readDeclRows(config.outputs)
    .map(item => ({ key: item.key, label: item.name || item.key }))
  let entries: Array<{ key: string; label: string }>
  if (node.type === 'codeExecute' || node.type === 'endEvent') {
    entries = declared
  } else if (node.type === 'llmTask') {
    entries = [...NODE_OUTPUTS.llmTask, ...declared]
  } else {
    const nodeType = typeof node.type === 'string' ? node.type : ''
    entries = [...(NODE_OUTPUTS_BY_TYPE[nodeType] || [])]
  }
  const strategy = config.errorStrategy
  if (strategy === 'defaultValue') {
    const defaults = readDeclRows(config.defaultOutputs)
      .map(item => ({ key: item.key, label: item.key }))
    entries = [...entries, ...defaults]
  }
  if (strategy === 'defaultValue' || strategy === 'failBranch') {
    entries = [...entries, { key: 'error_type', label: '错误类型' }, { key: 'error_message', label: '错误信息' }]
  }
  const seen = new Set<string>()
  const unique: Array<{ key: string; label: string }> = []
  entries.forEach(item => {
    if (seen.has(item.key)) return
    seen.add(item.key)
    unique.push(item)
  })
  return unique.map(item => ({
    key: item.key,
    label: item.label,
    value: `#{node:${node.id}${item.key}}#`
  }))
}

/**
 * 读取节点配置对象
 * @param node 节点数据
 * @returns 配置字典，非对象值返回空对象
 */
function getNodeConfig(node: WfNodeLike): Record<string, unknown> {
  const raw = node.config
  // 宽松配置值收窄为字典后读取
  return raw !== null && typeof raw === 'object' ? raw as Record<string, unknown> : {}
}

/**
 * 各类型节点卡第二行摘要文案
 */
const SUMMARY_BUILDERS: Record<string, (node: WfNodeLike) => string> = {
  startEvent: () => '表单输入入口',
  endEvent: (node) => {
    const outputs = readDeclRows(getNodeConfig(node).outputs)
    return outputs.length ? `输出 ${outputs.length} 项结果` : '流程结果输出'
  },
  exclusiveGateway: () => '条件分支',
  iteration: (node) => (getNodeConfig(node).templateId ? '子工作流已绑定' : '待选择子工作流'),
  parallelGateway: () => '并行分支',
  placeholder: () => '点击选择节点',
  userTask: () => '用户任务节点',
  llmTask: (node) => {
    const config = getNodeConfig(node)
    if (!config.modelId) return '待配置模型'
    return config.prompt ? '模型与提示词已配置' : '已选模型 · 待配置提示词'
  },
  agentTask: (node) => (getNodeConfig(node).agentId ? '智能体已绑定' : '待绑定智能体'),
  kbSearch: (node) => {
    const config = getNodeConfig(node)
    return config.kbIds ? `Top ${config.topK || 5} 片段召回` : '待选择知识库'
  },
  kgSearch: (node) => (getNodeConfig(node).graphId ? '图谱已绑定' : '待选择知识图谱'),
  docParse: (node) => (getNodeConfig(node).fileCode ? '已绑定文件字段' : '待绑定文件'),
  kbArchive: (node) => (getNodeConfig(node).knowledgeId ? '归档目标已配置' : '待配置归档目标'),
  notify: (node) => (getNodeConfig(node).userCode ? '通知对象已配置' : '待配置通知对象'),
  codeExecute: (node) => (getNodeConfig(node).code ? 'Python 脚本已编写' : '待编写脚本'),
  humanReview: (node) => (getNodeConfig(node).reviewerIds ? '审核人已配置' : '待配置审核人')
}

/**
 * 生成节点卡第二行摘要文案
 * @param node 节点数据
 * @returns 摘要文案
 */
export function getNodeSummary(node: WfNodeLike): string {
  const nodeType = typeof node.type === 'string' ? node.type : ''
  const builder = SUMMARY_BUILDERS[nodeType]
  if (builder) return builder(node)
  return getNodeMeta(node.type)?.desc || ''
}
