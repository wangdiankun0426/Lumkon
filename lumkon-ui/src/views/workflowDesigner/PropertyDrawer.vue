<template>
  <div
      class="property-drawer"
      @mousedown.stop
  >
    <!--分支条件配置-->
    <template v-if="edge">
      <div class="drawer-header">
        <span class="drawer-head">
          <span class="drawer-ico drawer-ico--edge">
            <el-icon :size="14"><Share /></el-icon>
          </span>
          <span class="drawer-title">分支配置</span>
        </span>
        <span class="drawer-actions">
          <span
              class="header-btn"
              @click="$emit('close')"
          ><el-icon><Close /></el-icon></span>
        </span>
      </div>
      <div class="drawer-body">
        <div class="sec-card">
          <div class="sec-title">分支信息</div>
          <el-form label-position="top">
            <div class="info-row">
              <el-form-item
                  label="所属分支"
                  class="info-col"
              >
                <div
                    class="readonly-field"
                    :title="getNodeName(edge.source)"
                >{{ getNodeName(edge.source) }}</div>
              </el-form-item>
              <el-form-item
                  label="汇合到"
                  class="info-col"
              >
                <div
                    class="readonly-field"
                    :title="joinName"
                >{{ joinName }}</div>
              </el-form-item>
            </div>
            <el-form-item label="分支名称">
              <el-input
                  v-model="edge.name"
                  placeholder="选填，用于在画布上标注该分支"
                  maxlength="20"
              />
            </el-form-item>
            <el-form-item
                v-if="canFailBranch"
                label="失败分支"
            >
              <el-switch
                  :model-value="isFailEdge"
                  @change="handleFailSwitch"
              />
            </el-form-item>
          </el-form>
        </div>
        <div
            v-if="!isFailEdge"
            class="sec-card"
        >
          <div class="sec-title">分支条件</div>
          <div class="condition-builder">
            <div
                v-for="(cond, idx) in conditions"
                :key="idx"
                class="condition-row"
            >
              <div class="condition-row-header">
                <el-select
                    size="small"
                    v-if="idx > 0"
                    v-model="cond.logic"
                    class="logic-select"
                    @change="syncCondition"
                >
                  <el-option
                      label="且"
                      value="&&"
                  />
                  <el-option
                      label="或"
                      value="||"
                  />
                </el-select>
                <span
                    v-else
                    class="logic-label"
                >当</span>
                <el-button
                    v-if="conditions.length > 1"
                    link
                    type="danger"
                    @click="removeCondition(idx)"
                >删除</el-button>
              </div>
              <el-select
                  v-model="cond.source"
                  placeholder="选择来源"
                  @change="syncCondition">
                <el-option
                    label="表单值"
                    value="form"
                />
                <el-option
                    label="节点数据"
                    value="node"
                />
              </el-select>
              <el-select
                  v-if="cond.source !== 'node'"
                  v-model="cond.field"
                  placeholder="选择表单字段"
                  @change="syncCondition">
                <el-option
                    v-for="f in fieldOptions"
                    :key="f.value"
                    :label="f.label"
                    :value="f.value"
                />
              </el-select>
              <el-select
                  v-else
                  v-model="cond.field"
                  placeholder="选择节点输出"
                  filterable
                  @change="syncCondition"
              >
                <el-option-group
                    v-for="g in nodeFieldOptions"
                    :key="g.nodeId"
                    :label="g.name"
                >
                  <el-option
                      v-for="opt in g.options"
                      :key="opt.value"
                      :label="opt.label"
                      :value="opt.value"
                  />
                </el-option-group>
              </el-select>
              <el-select
                  v-model="cond.relation"
                  placeholder="选择关系"
                  @change="syncCondition"
              >
                <el-option
                    label="等于"
                    value="=="
                />
                <el-option
                    label="不等于"
                    value="!="
                />
                <el-option
                    label="包含"
                    value="contains"
                />
                <el-option
                    label="大于"
                    value=">"
                />
                <el-option
                    label="大于等于"
                    value=">="
                />
                <el-option
                    label="小于"
                    value="<"
                />
                <el-option
                    label="小于等于"
                    value="<="
                />
              </el-select>
              <el-input
                  v-model="cond.value"
                  placeholder="条件值"
                  @input="syncCondition"
              />
            </div>
            <el-button
                type="primary"
                @click="addCondition">
              <el-icon><Plus /></el-icon>添加条件
            </el-button>
            <div
                v-if="parseFailed"
                class="condition-warning"
            >
              当前表达式为高级写法，无法可视化解析；修改条件后将覆盖原表达式
            </div>
            <div
                v-if="edge.conditionExpression"
                class="condition-preview"
            >{{ edge.conditionExpression }}</div>
            <div
                v-if="!edge.conditionExpression"
                class="condition-tip"
            >
              未设置条件时该分支按默认路径流转；多条件用「且 / 或」组合。
            </div>
          </div>
        </div>
      </div>
      <div class="drawer-footer">
        <el-button
            type="danger"
            size="small"
            style="width:100%"
            @click="$emit('delete-edge')">
          <el-icon><Delete /></el-icon>删除连线
        </el-button>
      </div>
    </template>

    <!--节点配置-->
    <template v-else-if="node">
      <div class="drawer-header">
        <span class="drawer-head">
          <span
              class="drawer-ico"
              :style="{ background: nodeMeta.bgColor, color: nodeMeta.color }"
          >
            <el-icon :size="14"><component :is="nodeMeta.icon" /></el-icon>
          </span>
          <span class="drawer-title">{{ nodeMeta.name || '节点配置' }}</span>
        </span>
        <span class="drawer-actions">
          <span
              class="header-btn"
              @click="$emit('close')"
          ><el-icon><Close /></el-icon></span>
        </span>
      </div>
      <div class="drawer-body">
        <div class="sec-card">
          <div class="sec-title">基础信息</div>
          <el-form label-position="top">
            <el-form-item label="节点名称">
              <el-input
                  v-model="form.name"
                  @input="handleNameInput"
              />
            </el-form-item>
            <el-form-item label="节点 ID">
              <div
                  class="readonly-field readonly-field--code"
                  :title="node.id"
              >{{ node.id }}</div>
            </el-form-item>
          </el-form>
        </div>

        <div
            v-if="needConfig(node.type)"
            class="sec-card"
        >
          <div class="sec-title">节点配置</div>
          <el-form label-position="top">
            <doc-parse-config
                v-if="node.type === 'docParse'"
                :form="form"
                @update="emitUpdate"
            />
            <notify-config
                v-if="node.type === 'notify'"
                :form="form"
                @update="emitUpdate"
            />
            <kb-archive-config
                v-if="node.type === 'kbArchive'"
                :form="form"
                @update="emitUpdate"
            />
            <llm-task-config
                v-if="node.type === 'llmTask'"
                :form="form"
                @update="emitUpdate"
            />
            <agent-task-config
                v-if="node.type === 'agentTask'"
                :form="form"
                @update="emitUpdate"
            />
            <kb-search-config
                v-if="node.type === 'kbSearch'"
                :form="form"
                @update="emitUpdate"
            />
            <kg-search-config
                v-if="node.type === 'kgSearch'"
                :form="form"
                @update="emitUpdate"
            />
            <code-execute-config
                v-if="node.type === 'codeExecute'"
                :form="form"
                @update="emitUpdate"
            />
            <human-review-config
                v-if="node.type === 'humanReview'"
                :form="form"
                @update="emitUpdate"
            />
            <iteration-config
                v-if="node.type === 'iteration'"
                :form="form"
                :workflow-id="workflowId"
                @update="emitUpdate"
            />
            <end-event-config
                v-if="node.type === 'endEvent'"
                :form="form"
                @update="emitUpdate"
            />
            <el-empty
                v-if="!hasConfigComponent(node.type)"
                description="该节点无需配置"
                :image-size="40"
            />
          </el-form>
        </div>

        <div
            v-if="needRetryTimeout(node.type)"
            class="sec-card"
        >
          <div class="sec-title">执行策略</div>
          <el-form label-position="top">
            <el-form-item label="超时时间">
              <el-input-number
                  v-model="form.config.timeoutMs"
                  :min="1000"
                  :max="3600000"
                  :step="1000"
                  :step-strictly="true"
                  placeholder="毫秒"
                  @change="emitUpdate"
              />
            </el-form-item>
            <el-form-item label="重试次数">
              <el-input-number
                  v-model="form.config.maxRetries"
                  :min="0"
                  :max="10"
                  :step="1"
                  placeholder="次"
                  @change="emitUpdate"
              />
            </el-form-item>
            <el-form-item label="重试间隔">
              <el-input-number
                  v-model="form.config.retryInitialInterval"
                  :min="100"
                  :max="60000"
                  :step="100"
                  :step-strictly="true"
                  placeholder="毫秒"
                  @change="emitUpdate"
              />
            </el-form-item>
            <el-form-item label="间隔倍数">
              <el-input-number
                  v-model="form.config.retryMultiplier"
                  :min="1"
                  :max="10"
                  :step="0.1"
                  :precision="1"
                  placeholder="倍"
                  @change="emitUpdate"
              />
            </el-form-item>
            <el-form-item label="最大间隔">
              <el-input-number
                  v-model="form.config.retryMaxInterval"
                  :min="1000"
                  :max="300000"
                  :step="1000"
                  :step-strictly="true"
                  placeholder="毫秒"
                  @change="emitUpdate"
              />
            </el-form-item>
          </el-form>
        </div>

        <div
            v-if="needRetryTimeout(node.type)"
            class="sec-card"
        >
          <div class="sec-title">异常处理</div>
          <el-form label-position="top">
            <el-form-item label="失败时">
              <el-radio-group
                  v-model="form.config.errorStrategy"
                  @change="handleStrategyChange"
              >
                <el-radio value="none">终止</el-radio>
                <el-radio value="defaultValue">默认值</el-radio>
                <el-radio value="failBranch">失败分支</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item
                v-if="form.config.errorStrategy === 'defaultValue'"
                label="默认输出"
            >
              <div class="default-outputs">
                <div
                    v-for="(row, idx) in form.config.defaultOutputs"
                    :key="idx"
                    class="default-output-row"
                >
                  <el-input
                      v-model="row.key"
                      placeholder="键名"
                      @input="emitUpdate"
                  />
                  <el-input
                      v-model="row.value"
                      placeholder="默认值"
                      @input="emitUpdate"
                  />
                  <el-button
                      link
                      type="danger"
                      @click="removeDefaultOutput(idx)"
                  >
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </div>
                <el-button
                    type="primary"
                    @click="addDefaultOutput"
                >
                  <el-icon><Plus /></el-icon>添加输出
                </el-button>
              </div>
            </el-form-item>
          </el-form>
        </div>

        <form-tip :tips="configTips"/>
      </div>
      <!-- 开始/结束节点不可删除，连入口都不显示 -->
      <div
          class="drawer-footer"
          v-if="!isEndpoint"
      >
        <el-button
            type="danger"
            size="small"
            style="width:100%"
            @click="$emit('delete-node', node.id)">
          <el-icon><Delete /></el-icon>删除节点
        </el-button>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, provide } from 'vue'
import type { InjectionKey, ComputedRef } from 'vue'
import { getNodeMeta } from './nodes/index'
import type { WfDagNode, WfDagEdge, WfFormModel, WfNodeMeta } from './nodes/index'
import { WF_VARS_KEY, buildVarGroups, buildNodeFieldOptions } from './var/flowVariables'
import type { VarGroup, NodeFieldOption } from './var/flowVariables'
import type { FormFieldResult } from '@/api/form/formField'
import FormTip from '@/components/FormTip/index.vue'
import DocParseConfig from './propertyPanel/DocParseConfig.vue'
import NotifyConfig from './propertyPanel/NotifyConfig.vue'
import KbArchiveConfig from './propertyPanel/KbArchiveConfig.vue'
import LlmTaskConfig from './propertyPanel/LlmTaskConfig.vue'
import AgentTaskConfig from './propertyPanel/AgentTaskConfig.vue'
import KbSearchConfig from './propertyPanel/KbSearchConfig.vue'
import KgSearchConfig from './propertyPanel/KgSearchConfig.vue'
import CodeExecuteConfig from './propertyPanel/CodeExecuteConfig.vue'
import HumanReviewConfig from './propertyPanel/HumanReviewConfig.vue'
import IterationConfig from './propertyPanel/IterationConfig.vue'
import EndEventConfig from './propertyPanel/EndEventConfig.vue'

/** 分支条件构建器单行 */
interface ConditionRow {
    /** 来源：form 表单值 / node 节点数据 */
    source: string;
    /** 字段编码或扁平直拼键 */
    field: string;
    /** 关系符 */
    relation: string;
    /** 条件值 */
    value: string;
    /** 与上一行的连接符 */
    logic: string;
}

/** 拆分结果 */
interface SplitResult {
    /** 片段列表 */
    parts: string[];
    /** 各片段前的连接符 */
    logics: string[];
}

const props = withDefaults(defineProps<{
  /** 选中节点 */
  node?: WfDagNode | null;
  /** 选中连线 */
  edge?: WfDagEdge | null;
  /** 全部节点 */
  nodes?: WfDagNode[];
  /** 全部连线 */
  sequences?: WfDagEdge[];
  /** 绑定表单字段 */
  formFields?: FormFieldResult[];
  /** 当前工作流id */
  workflowId?: string | number | null;
}>(), {
  node: null,
  edge: null,
  nodes: () => [],
  sequences: () => [],
  formFields: () => [],
  workflowId: null,
})
const emit = defineEmits<{
  /** 节点更新回传 */
  update: [node: WfFormModel];
  /** 关闭面板 */
  close: [];
  /** 删除节点 */
  'delete-node': [nodeId: string];
  /** 删除连线 */
  'delete-edge': [];
}>()

const form = ref<WfFormModel>({ config: {} })

/** 未注册类型的空元数据 */
const EMPTY_META: Partial<WfNodeMeta> = {}

const nodeMeta = computed<Partial<WfNodeMeta>>(() => (props.node ? getNodeMeta(props.node.type) || EMPTY_META : EMPTY_META))

const isEndpoint = computed<boolean>(() =>
  !!props.node && ['startEvent', 'endEvent'].includes(props.node.type)
)

/** 无配置组件的网关与端点类型不渲染配置分节 */
const NO_CONFIG_TYPES = ['startEvent', 'exclusiveGateway', 'parallelGateway', 'placeholder', 'userTask']

const CONFIG_COMPONENT_TYPES = [
  'docParse', 'notify', 'kbArchive', 'llmTask', 'agentTask', 'kbSearch', 'kgSearch',
  'codeExecute', 'humanReview', 'iteration', 'endEvent'
]

function needConfig(type?: string): boolean {
  return !NO_CONFIG_TYPES.includes(type ?? '')
}

function hasConfigComponent(type?: string): boolean {
  return CONFIG_COMPONENT_TYPES.includes(type ?? '')
}

const retryTimeoutDefaults: Record<string, number> = {
  timeoutMs: 300000,
  maxRetries: 3,
  retryInitialInterval: 1000,
  retryMultiplier: 2.0,
  retryMaxInterval: 30000
}

// 结束节点仅做输出解析瞬时完成，不提供执行策略与异常处理
const needRetryTimeout = (type?: string): boolean => {
  return !NO_CONFIG_TYPES.includes(type ?? '') && type !== 'userTask' && type !== 'endEvent'
}

/** 底部解释面板文案，按节点类型聚合，末条统一句号收尾 */
const configTips = computed<string[]>(() => {
  if (!props.node) return [];
  const tips: string[] = [];
  if (props.node.type === 'llmTask') {
    tips.push('提示词中约定模型以 JSON 响应，并在输出声明中声明响应 JSON 的键，即可在下游节点引用对应字段；');
  }
  if (props.node.type === 'agentTask') {
    tips.push('记忆ID不填时默认以节点ID作为记忆ID；');
  }
  if (props.node.type === 'iteration') {
    tips.push('子工作流须已发布且不含人工审核节点，每项以文本输入同步执行；');
    tips.push('迭代数组支持JSON数组变量或换行分隔文本，超出迭代上限的条目截断不执行；');
    tips.push('迭代上限默认10，最大100；');
    tips.push('单项失败时终止迭代按节点异常处理策略流转，跳过继续以空串占位并累计失败条数；');
    tips.push('单项输出键取子工作流结束节点输出声明的键名，不填取子工作流汇总文本；');
  }
  if (props.node.type === 'endEvent') {
    tips.push('输出声明定义工作流最终输出，键名供工具调用与迭代节点取用，值支持变量引用；');
    tips.push('未声明输出时保持上游节点输出透传；');
  }
  if (needRetryTimeout(props.node.type)) {
    tips.push('超时时间为节点执行超时时间，默认5分钟（300000ms）；');
    tips.push('重试次数为执行失败时的重试次数，0表示不重试；');
    tips.push('重试间隔为首次重试等待时间，默认1000ms；');
    tips.push('间隔倍数为每次重试间隔的递增倍数，默认2.0；');
    tips.push('最大间隔为重试间隔上限，默认30000ms；');
  }
  const strategy = props.node.config?.errorStrategy;
  if (strategy === 'defaultValue') {
    tips.push('默认值为节点失败时替代正常输出继续向下执行的键值对，值为纯文本不解析变量；');
    tips.push('失败时下游节点还可引用该节点的错误类型与错误信息变量；');
  }
  if (strategy === 'failBranch') {
    tips.push('失败分支需选中该节点的一条出边，在分支配置中开启失败分支开关，每个节点至多一条；');
    tips.push('节点失败时仅失败分支继续执行，失败分支下游可引用错误类型与错误信息变量；');
  }
  if (tips.length) {
    const last = tips.length - 1;
    const tail = tips[last];
    if (tail) tips[last] = tail.slice(0, -1) + '。';
  }
  return tips;
});

watch(() => props.node, (newNode) => {
  // 名称是实时回写的：父组件换了新节点对象、但除名称外与表单一致时不再回灌表单，避免打断输入
  const f = form.value;
  if (newNode && f.id === newNode.id && f.type === newNode.type && f.x === newNode.x && f.y === newNode.y
      && f.name === newNode.name
      && JSON.stringify(f.config || {}) === JSON.stringify(newNode.config || {})) {
    return;
  }
  if (newNode) {
    const data: WfFormModel = JSON.parse(JSON.stringify(newNode));
    if (!data.config) {
      data.config = {};
    }
    // 为需要的节点类型自动填充执行策略默认值
    if (needRetryTimeout(data.type)) {
      Object.keys(retryTimeoutDefaults).forEach(key => {
        if (data.config[key] === undefined || data.config[key] === null) {
          data.config[key] = retryTimeoutDefaults[key];
        }
      });
      if (!data.config.errorStrategy) {
        data.config.errorStrategy = 'none';
      }
    }
    form.value = data;
  } else {
    form.value = { config: {} };
  }
}, { immediate: true, deep: true });

function emitUpdate(): void {
  emit('update', form.value);
}

/** 节点名称：边输边同步到画布 */
function handleNameInput(val: string): void {
  form.value.name = val;
  emitUpdate();
}

/** 切换异常处理策略，默认值策略首次进入时预置一行text输出 */
function handleStrategyChange(val: string | number | boolean | undefined): void {
  const rows = form.value.config.defaultOutputs || [];
  if (val === 'defaultValue' && !rows.length) {
    form.value.config.defaultOutputs = [{ key: 'text', value: '' }];
  }
  emitUpdate();
}

function addDefaultOutput(): void {
  const rows = form.value.config.defaultOutputs || [];
  rows.push({ key: '', value: '' });
  form.value.config.defaultOutputs = rows;
  emitUpdate();
}

function removeDefaultOutput(idx: number): void {
  form.value.config.defaultOutputs?.splice(idx, 1);
  emitUpdate();
}

/** 表单字段选项，用于条件构建器的字段下拉选择，恒含需求文本裸键 input */
const fieldOptions = computed(() => {
  const options = props.formFields.map(f => ({ label: f.label ?? '', value: f.code ?? '' }));
  return [{ label: '需求文本', value: 'input' }, ...options];
});

/** 配置面板变量下拉的分组选项，经 provide 下发给各 VarField */
const varGroups = computed<VarGroup[]>(() => {
  // 表单字段行 label/code 可选，补齐为变量分组的必填形状
  const groupFields = props.formFields.map(f => ({ label: f.label ?? '', code: f.code ?? '' }));
  return buildVarGroups(props.node, props.nodes, groupFields);
});
// WF_VARS_KEY 为普通 Symbol，注入处按分组列表类型单点断言
provide(WF_VARS_KEY as InjectionKey<ComputedRef<VarGroup[]>>, varGroups);

/** 分支条件「节点数据」字段下拉，展示全部节点输出，value 为 SpEL 扁平直拼键 */
const nodeFieldOptions = computed<NodeFieldOption[]>(() =>
  props.edge ? buildNodeFieldOptions(props.nodes) : []
);

function getNodeName(nodeId?: string): string {
  const n = props.nodes.find(item => item.id === nodeId);
  return n ? n.name : '未知节点';
}

/** 源节点配置了失败分支策略时，出边可标记为失败分支 */
const canFailBranch = computed<boolean>(() => {
  const edge = props.edge;
  if (!edge) return false;
  const source = props.nodes.find(n => n.id === edge.source);
  return source?.config?.errorStrategy === 'failBranch';
});

const isFailEdge = computed<boolean>(() => props.edge?.branchType === 'fail');

/** 失败分支开关：开启时独占同源失败标记并清空条件，关闭时恢复普通分支 */
function handleFailSwitch(val: string | number | boolean | undefined): void {
  const edge = props.edge;
  if (!edge) return;
  if (val) {
    props.sequences.forEach(e => {
      if (e.source === edge.source && e.id !== edge.id && e.branchType === 'fail') {
        delete e.branchType;
      }
    });
    edge.branchType = 'fail';
    edge.conditionExpression = '';
    conditions.value = [newCondition()];
    parseFailed.value = false;
  } else {
    delete edge.branchType;
  }
}

/**
 * 从某节点出发的广度优先可达节点序列，含起点按层序排列
 * @param startId 起点节点 id
 * @returns 可达节点 id 列表
 */
function reachOrder(startId: string): string[] {
  const order: string[] = [];
  const seen = new Set<string>();
  const queue: string[] = [startId];
  while (queue.length) {
    const id = queue.shift();
    if (!id || seen.has(id)) continue;
    seen.add(id);
    order.push(id);
    props.sequences.forEach(e => {
      if (e.source === id) queue.push(e.target);
    });
  }
  return order;
}

/**
 * 汇合到：本分支与兄弟分支最先走到一起的节点
 * 单出口连线没有兄弟分支，直接显示它的目标节点；分支各自收尾时显示本分支的结束节点
 */
const joinName = computed<string>(() => {
  const edge = props.edge;
  if (!edge) return '';
  const siblings = props.sequences.filter(e => e.source === edge.source && e.id !== edge.id);
  if (!siblings.length) return getNodeName(edge.target);
  const others = new Set<string>();
  siblings.forEach(s => reachOrder(s.target).forEach(id => others.add(id)));
  const mine = reachOrder(edge.target);
  const joinId = mine.find(id => others.has(id));
  if (joinId) return getNodeName(joinId);
  const endNode = mine
    .map(id => props.nodes.find(n => n.id === id))
    .find(n => n && n.type === 'endEvent');
  return endNode ? endNode.name : '流程结束';
});

/**
 * 新建一行条件
 * @returns 空白条件行
 */
function newCondition(): ConditionRow {
  return { source: 'form', field: '', relation: '', value: '', logic: '&&' };
}

const conditions = ref<ConditionRow[]>([newCondition()]);

/** 原表达式无法可视化解析时为 true，此时保留原表达式不被空条件覆盖 */
const parseFailed = ref(false);

/** 选中连线变化时，解析已有条件表达式回填 */
watch(() => props.edge, (edge) => {
  const rows = parseCondition(edge ? edge.conditionExpression : '');
  if (rows) {
    conditions.value = rows;
    parseFailed.value = false;
  } else {
    conditions.value = [newCondition()];
    parseFailed.value = true;
  }
}, { immediate: true });

function addCondition(): void {
  conditions.value.push(newCondition());
}

/** 删除一行条件，至少保留一行 */
function removeCondition(idx: number): void {
  if (conditions.value.length > 1) {
    conditions.value.splice(idx, 1);
    syncCondition();
  }
}

/** 根据构建器状态生成条件表达式，并写回连线 */
function syncCondition(): void {
  const edge = props.edge;
  if (!edge) {
    return;
  }
  const expr = buildCondition(conditions.value);
  // 原表达式为高级写法且用户尚未填好任何条件时，不覆盖原表达式
  if (!expr && parseFailed.value) {
    return;
  }
  edge.conditionExpression = expr;
}

/**
 * 生成 el 表达式，多条件以 且/或 连接
 * @param rows 条件列表
 * @returns 如 ${amount > 80 && status == '1'}，无完整条件时返回空串
 */
function buildCondition(rows: ConditionRow[]): string {
  const fragments: Array<{ logic: string; expr: string }> = [];
  rows.forEach((row) => {
    const fragment = buildFragment(row);
    if (fragment) {
      fragments.push({ logic: row.logic || '&&', expr: fragment });
    }
  });
  const first = fragments[0];
  if (!first) {
    return '';
  }
  return `\${${fragments.slice(1).reduce((acc, f) => `${acc} ${f.logic} ${f.expr}`, first.expr)}}`;
}

/**
 * 生成单个条件片段，不带 ${} 包裹
 * @param c 单行条件
 * @returns 如 amount > 80 / status == '1'，不完整时返回空串
 */
function buildFragment(c: ConditionRow): string {
  if (!c.field || !c.relation || c.value === '') {
    return '';
  }
  const code = c.field;
  if (c.relation === 'contains') {
    return `${code}.contains('${c.value}')`;
  }
  // 纯数字值不加引号按数值比较，否则加单引号按字符串比较
  const isNumeric = /^-?\d+(\.\d+)?$/.test(c.value);
  const val = isNumeric ? c.value : `'${c.value}'`;
  return `${code} ${c.relation} ${val}`;
}

/**
 * 解析条件表达式回填构建器
 * @param expr 条件表达式
 * @returns 条件列表，每行含 logic，无法解析时返回 null
 */
function parseCondition(expr?: string): ConditionRow[] | null {
  if (!expr) {
    return [newCondition()];
  }
  let s = String(expr).trim();
  if (s.startsWith('${') && s.endsWith('}')) {
    s = s.slice(2, -1);
  }
  const { parts, logics } = splitFragments(s);
  const rows: ConditionRow[] = [];
  for (let i = 0; i < parts.length; i++) {
    const part = parts[i];
    if (!part) {
      return null;
    }
    const row = parseFragment(part);
    if (!row) {
      return null;
    }
    row.logic = i === 0 ? '&&' : (logics[i - 1] || '&&');
    rows.push(row);
  }
  return rows.length ? rows : null;
}

/**
 * 在顶层按 && / || 拆分表达式，引号内的连接符不拆分
 * @param s 表达式，不含 ${} 包裹
 * @returns 片段列表与各片段前的连接符
 */
function splitFragments(s: string): SplitResult {
  const parts: string[] = [];
  const logics: string[] = [];
  let cur = '';
  let inQuote = false;
  for (let i = 0; i < s.length; i++) {
    const ch = s[i];
    if (ch === "'") {
      inQuote = !inQuote;
      cur += ch;
    } else if (!inQuote && (s.startsWith('&&', i) || s.startsWith('||', i))) {
      logics.push(s.substr(i, 2));
      parts.push(cur.trim());
      cur = '';
      i++;
    } else {
      cur += ch;
    }
  }
  parts.push(cur.trim());
  return { parts, logics };
}

/**
 * 解析单个条件片段
 * @param frag 片段，如 amount > 80
 * @returns 条件行，无法解析时返回 null
 */
function parseFragment(frag: string): ConditionRow | null {
  const c: ConditionRow = { source: 'form', field: '', relation: '', value: '', logic: '&&' };
  // 包含：field.contains('value')，字段支持节点ID前缀
  let m = frag.match(/^([\w.]+)\.contains\(['"](.*)['"]\)$/);
  if (m) {
    c.field = m[1] ?? '';
    c.relation = 'contains';
    c.value = m[2] ?? '';
    return fillSource(c);
  }
  // 带引号：field == 'value'
  m = frag.match(/^([\w.]+)\s*(==|!=|>=|<=|>|<)\s*['"](.*)['"]$/);
  if (m) {
    c.field = m[1] ?? '';
    c.relation = m[2] ?? '';
    c.value = m[3] ?? '';
    return fillSource(c);
  }
  // 无引号：field > 80
  m = frag.match(/^([\w.]+)\s*(==|!=|>=|<=|>|<)\s*(.*)$/);
  if (m) {
    c.field = m[1] ?? '';
    c.relation = m[2] ?? '';
    c.value = m[3] ?? '';
    return fillSource(c);
  }
  return null;
}

/**
 * 回填条件来源：能匹配表单字段编码视为表单值，否则视为节点数据
 * @param c 已解析的条件
 * @returns 条件对象
 */
function fillSource(c: ConditionRow): ConditionRow {
  c.source = fieldOptions.value.some(f => f.value === c.field) ? 'form' : 'node';
  return c;
}
</script>

<style scoped lang="scss">
@use './styles/vars.scss' as *;
.property-drawer {
  position: absolute;
  top: 12px;
  right: 12px;
  bottom: 12px;
  width: $wf-panel-width;
  display: flex;
  flex-direction: column;
  background: $wf-panel-bg;
  border: 1px solid $wf-panel-border;
  border-radius: 14px;
  box-shadow: $wf-panel-shadow;
  overflow: hidden;
  z-index: 70;
}

.drawer-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  border-bottom: 1px solid $wf-panel-border;
}

.drawer-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.drawer-ico {
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
}

/* 连线面板：分支图标固定用告警色，与条件分支节点同色系 */
.drawer-ico--edge {
  background: $el-color-warning-light-9;
  color: $el-color-warning;
}

.drawer-title {
  font-weight: 600;
  font-size: 14px;
  color: $app-text-primary;
}

.drawer-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.header-btn {
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 7px;
  cursor: pointer;
  color: $app-text-secondary;

  &:hover {
    background: $wf-sec-bg;
    color: $wf-line-active;
  }
}

.drawer-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.sec-card {
  background: $wf-sec-bg;
  border: 1px solid $wf-panel-border;
  border-radius: 10px;
  padding: 10px 11px;
}

.sec-card :deep(.el-divider__text) {
  background-color: $wf-sec-bg;
}

.sec-title {
  font-size: 12px;
  font-weight: 600;
  color: $app-text-primary;
  margin-bottom: 9px;
}

/* 分支信息首行两列：所属分支 / 汇合到，省一行竖向空间 */
.info-row {
  display: flex;
  gap: 10px;

  .info-col {
    flex: 1;
    min-width: 0;
  }
}

.readonly-field {
  box-sizing: border-box;
  width: 100%;
  height: 32px;
  padding: 0 11px;
  display: flex;
  align-items: center;
  border: 1px solid $wf-panel-border;
  border-radius: 7px;
  background: $wf-panel-bg;
  color: $app-text-secondary;
  font-size: 13px;
  line-height: 20px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: default;
  user-select: text;
}

.readonly-field--code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  letter-spacing: 0.2px;
}

.drawer-footer {
  flex-shrink: 0;
  padding: 10px 12px;
  border-top: 1px solid $wf-panel-border;
}

.condition-builder {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.condition-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 8px;
  border: 1px solid $wf-panel-border;
  border-radius: 7px;
  background: $wf-panel-bg;
}

.condition-row-header {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .logic-select {
    width: 64px;
  }

  .logic-label {
    font-size: 12px;
    color: $app-text-secondary;
  }
}

.condition-warning {
  font-size: 12px;
  color: $el-color-warning;
  line-height: 1.5;
}

.condition-preview {
  font-size: 11px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  color: $app-text-secondary;
  background: $wf-panel-bg;
  border: 1px solid $wf-panel-border;
  border-radius: 6px;
  padding: 6px 8px;
  word-break: break-all;
}

.condition-tip {
  font-size: 11.5px;
  line-height: 1.6;
  color: $app-text-placeholder;
}

/* 默认输出键值对行编辑 */
.default-outputs {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.default-output-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
</style>
