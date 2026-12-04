<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="agent-header">
      <div class="agent-header-left">
        <div class="agent-header-title">
          智能体
        </div>
        <div class="agent-header-subtitle">管理自定义的智能体，根据不同业务产生面向不同用户的智能体</div>
      </div>
      <div class="agent-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索 Agent 名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['llm:agent:create']"
            type="primary"
            @click="handleOpenCreateForm"
        ><el-icon><Plus /></el-icon>新增Agent
        </el-button>
      </div>
    </div>

    <!-- Agent卡片网格 -->
    <div
        class="agent-grid info-card-grid"
        v-if="agents.length"
    >
      <info-card
          v-for="agent in agents"
          :key="agent.id"
          :icon="Agent"
          :title="agent.name"
          :description="agent.description"
          :disabled="agent.status !== 1"
          :actions="cardActions(agent)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的 Agent' : '暂无 Agent'"
        :image-size="120"
    />
    <!-- 分页 -->
    <el-pagination
        :current-page="query.pageNo"
        :page-size="query.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
    />

    <!-- 新增 / 修改 Agent 表单抽屉 -->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="40%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="form"
          label-width="auto"
          :rules="formRules"
          ref="formRef"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="form.name"
              placeholder="请输入智能体名称，如：客服助手、知识问答专家"
              maxlength="50"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="语言模型"
            prop="chatModelId"
        >
          <el-select
              v-model="form.chatModelId"
              placeholder="请选择语言模型"
              style="width: 100%"
          >
            <el-option
                v-for="item in modelOptions"
                :key="item.id"
                :label="item.providerName + ' - ' + item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="系统提示词"
            prop="sysPrompt"
        >
          <el-input
              v-model="form.sysPrompt"
              placeholder="请输入系统提示词，用于定义智能体的角色、行为与回答风格，如：你是一位专业的客服助手，请耐心解答用户问题"
              type="textarea"
              :rows="20"
              maxlength="2048"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="对话记忆大小"
            prop="maxMessages"
        >
          <el-input-number
              v-model="form.maxMessages"
              :min="1" :max="100"
          />
        </el-form-item>
        <el-form-item
            label="工具调用上限"
            prop="maxToolCalls"
        >
          <el-input-number
              v-model="form.maxToolCalls"
              :min="1" :max="100"
          />
        </el-form-item>
        <el-form-item
            label="工具"
            prop="tools"
        >
          <el-select
              v-model="form.tools"
              placeholder="请选择工具，可多选"
              style="width: 100%"
              multiple
              collapse-tags
              collapse-tags-tooltip
          >
            <el-option
                v-for="item in toolOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="知识库"
            prop="kbIds"
            v-if="form.tools.includes('search_kb')"
        >
          <el-select
              v-model="form.kbIds"
              placeholder="请选择知识库，可多选"
              style="width: 100%"
              multiple
              collapse-tags
              collapse-tags-tooltip
          >
            <el-option
                v-for="item in kbOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="知识图谱"
            prop="graphIds"
            v-if="form.tools.includes('search_kg') || form.tools.includes('search_community')"
        >
          <el-select
              v-model="form.graphIds"
              placeholder="请选择知识图谱，可多选"
              style="width: 100%"
              multiple
              collapse-tags
              collapse-tags-tooltip
          >
            <el-option
                v-for="item in graphOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="MCP服务"
            prop="mcpIds"
        >
          <el-select
              v-model="form.mcpIds"
              placeholder="请选择 MCP 服务，可多选"
              style="width: 100%"
              multiple
              collapse-tags
              collapse-tags-tooltip
          >
            <el-option
                v-for="item in mcpOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="工作流"
            prop="workflowIds"
        >
          <el-select
              v-model="form.workflowIds"
              placeholder="请选择工作流，可多选"
              style="width: 100%"
              multiple
              collapse-tags
              collapse-tags-tooltip
          >
            <el-option
                v-for="item in workflowOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="技能"
            prop="skills"
        >
          <el-select
              v-model="form.skills"
              placeholder="请选择技能，可多选"
              style="width: 100%"
              multiple
              collapse-tags
              collapse-tags-tooltip
          >
            <el-option
                v-for="item in skillOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="form.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item
            label="描述"
            prop="description"
        >
          <el-input
              v-model="form.description"
              placeholder="请输入描述，简要说明智能体的用途与适用场景，最多 200 字"
              type="textarea"
              :rows="5"
              maxlength="256"
              show-word-limit
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '名称为必填项，建议简明体现智能体用途；',
            '语言模型为必填项，决定智能体对话时所使用的语言模型；',
            '系统提示词为必填项，用于约束智能体的角色与回答风格；',
            '对话记忆大小决定上下文轮数，值过大会增加 token 消耗，建议 10-20；',
            '选择「检索知识库」工具后可配置关联知识库；选择「检索知识图谱」或「检索社区报告」工具后可配置关联知识图谱；',
            '「检索社区报告」用于综述、总览类全局性问题，需先在图谱详情中生成社区报告；',
            'MCP 服务与技能均可多选，技能需先在技能库中维护；',
            '工作流作为工具供智能体按需调用，仅已发布且启用的工作流可选；',
            '长任务返回运行中实例；',
            '人工审核节点会挂起并返回待审核实例，可在工作流实例中继续处理。'
          ]"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmitForm"
          >保存</el-button>
          <el-button @click="handleCloseForm">取消</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  pageAgentListAPI,
  createAgentAPI,
  updateAgentAPI,
  queryAgentDetailAPI,
  deleteAgentAPI,
  type AgentQuery,
  type AgentRow,
  type AgentSaveParams
} from '@/api/llm/agent'
import { pageModelListAPI, type ModelRow } from '@/api/llm/model'
import { pageKnowledgeListAPI, type KnowledgeRow } from '@/api/kb/knowledge'
import { pageGraphListAPI, type KgGraphRow } from '@/api/kg/graph'
import { pageMcpListAPI, type McpRow } from '@/api/llm/mcp'
import { pageSkillListAPI, type SkillRow } from '@/api/llm/skill'
import { pageWorkflowListAPI, type WfTemplateQuery, type WfTemplateResult } from '@/api/workflow/template'
import { isOk } from '@/types/api'
import { Search, Plus } from '@element-plus/icons-vue'
import InfoCard from '@/components/InfoCard/index.vue'
import FormTip from '@/components/FormTip/index.vue'
import Agent from "@/assets/icons/agent.vue";

interface ToolOption {
  /**
   * 工具名称
   */
  label: string;

  /**
   * 工具编码
   */
  value: string;
}

interface CardAction {
  /**
   * 动作键
   */
  key: string;

  /**
   * 动作名称
   */
  label: string;

  /**
   * 图标名
   */
  icon: string;

  /**
   * 所需权限
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick: () => void;
}

/**
 * 表单本地类型：多选字段按控件形状定义为数组，提交时 join(',') 还原后端逗号分隔契约，与 tools/skills 现有写法一致
 */
interface AgentForm {
  /**
   * 智能体id，修改时有值
   */
  id?: number;

  /**
   * 名称
   */
  name?: string;

  /**
   * 语言模型id
   */
  chatModelId?: number;

  /**
   * 系统提示词
   */
  sysPrompt?: string;

  /**
   * 对话记忆大小
   */
  maxMessages?: number;

  /**
   * 单次提问工具调用上限
   */
  maxToolCalls?: number;

  /**
   * 工具编码列表
   */
  tools: string[];

  /**
   * 知识库id列表
   */
  kbIds: number[];

  /**
   * 知识图谱id列表
   */
  graphIds: number[];

  /**
   * MCP id列表
   */
  mcpIds: number[];

  /**
   * 技能id列表
   */
  skills: number[];

  /**
   * 工作流id列表
   */
  workflowIds: number[];

  /**
   * 描述
   */
  description?: string;

  /**
   * 状态，1启用 -1停用
   */
  status: number;
}

const agents = ref<AgentRow[]>([])
const total = ref<number>(0)
const pageSizes = [15, 30, 50]
const keyword = ref<string>('')
// 分页查询条件
const query = ref<AgentQuery>({
  pageNo: 1,
  pageSize: 15,
})

// 新增 / 修改 表单
const formVisible = ref<boolean>(false)
const formTitle = ref<string>('')
const formRef = ref<FormInstance | null>(null)
const form = ref<AgentForm>(createEmptyForm())
const formRules: FormRules<AgentForm> = {
  name: [{ required: true, trigger: 'blur', message: '请输入名称' }],
  chatModelId: [{ required: true, trigger: 'change', message: '请选择语言模型' }],
  sysPrompt: [{ required: true, trigger: 'blur', message: '请输入系统提示词' }],
  maxMessages: [{ required: true, trigger: 'blur', message: '请输入对话记忆大小' }],
  maxToolCalls: [{ required: true, trigger: 'blur', message: '请输入工具调用上限' }],
}

// 工具选项
const toolOptions: ToolOption[] = [
  { label: '检索知识库', value: 'search_kb' },
  { label: '检索知识图谱', value: 'search_kg' },
  { label: '检索社区报告', value: 'search_community' },
]

// 选项行 id 由后端列表接口必返，收窄为必填以对齐 el-option value 约束
type WithId<T> = T & { id: number }

// 语言模型 / 知识库 / 知识图谱 / MCP / 技能 / 工作流 选项
const modelOptions = ref<WithId<ModelRow>[]>([])
const kbOptions = ref<WithId<KnowledgeRow>[]>([])
const graphOptions = ref<WithId<KgGraphRow>[]>([])
const mcpOptions = ref<WithId<McpRow>[]>([])
const skillOptions = ref<WithId<SkillRow>[]>([])
const workflowOptions = ref<WithId<WfTemplateResult>[]>([])

let searchTimer: ReturnType<typeof setTimeout> | null = null

onMounted(() => {
  loadAgents()
  loadModelOptions()
  loadKbOptions()
  loadGraphOptions()
  loadMcpOptions()
  loadSkillOptions()
  loadWorkflowOptions()
})

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
})

/**
 * 名称搜索防抖，300ms 后回到第一页并重新查询
 */
watch(keyword, () => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1
    loadAgents()
  }, 300)
})

/**
 * 构造空表单对象
 */
function createEmptyForm(): AgentForm {
  return {
    id: undefined,
    name: undefined,
    chatModelId: undefined,
    sysPrompt: undefined,
    maxMessages: 10,
    maxToolCalls: 20,
    tools: [],
    kbIds: [],
    graphIds: [],
    mcpIds: [],
    skills: [],
    workflowIds: [],
    description: undefined,
    status: 1,
  }
}

/**
 * 逗号分隔字符串解析为数值id列表
 * @param raw 逗号分隔串
 * @returns 数值id列表
 */
function parseIdList(raw: string | number[] | undefined): number[] {
  if (Array.isArray(raw)) {
    return raw.map(item => Number(item)).filter(id => id)
  }
  if (!raw) {
    return []
  }
  return raw.split(',').map(id => Number(id)).filter(id => id)
}

/**
 * 逗号分隔字符串解析为工具编码列表
 * @param raw 逗号分隔串
 * @returns 工具编码列表
 */
function parseToolList(raw: string | string[] | undefined): string[] {
  if (Array.isArray(raw)) {
    return raw
  }
  return raw ? raw.split(',').filter(t => t) : []
}

/**
 * 分页查询智能体列表，携带名称关键字
 */
function loadAgents(): void {
  const params: AgentQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
  }
  if (keyword.value) {
    params.name = keyword.value
  }
  pageAgentListAPI(params).then(res => {
    if (!isOk(res) || !res.data.rows) return
    agents.value = res.data.rows
    total.value = res.data.total || 0
  })
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size 每页条数
 */
function handleSizeChange(size: number): void {
  query.value.pageSize = size
  query.value.pageNo = 1
  loadAgents()
}

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  loadAgents()
}

/**
 * 卡片底部工具栏按钮
 * @param agent 智能体行数据
 */
function cardActions(agent: AgentRow): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit', perms: ['llm:agent:update'], onClick: () => handleOpenUpdateForm(agent) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['llm:agent:delete'], onClick: () => handleDelete(agent) }
  ]
}

/**
 * 加载语言模型选项列表
 */
function loadModelOptions(): void {
  pageModelListAPI({ page: false, type: 1 }).then(res => {
    if (!isOk(res) || !res.data) return
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    modelOptions.value = (res.data.rows || []) as WithId<ModelRow>[]
  })
}

/**
 * 加载知识库选项列表
 */
function loadKbOptions(): void {
  pageKnowledgeListAPI({ page: false }).then(res => {
    if (!isOk(res) || !res.data) return
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    kbOptions.value = (res.data.rows || []) as WithId<KnowledgeRow>[]
  })
}

/**
 * 加载知识图谱选项列表
 */
function loadGraphOptions(): void {
  pageGraphListAPI({ page: false }).then(res => {
    if (!isOk(res) || !res.data) return
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    graphOptions.value = (res.data.rows || []) as WithId<KgGraphRow>[]
  })
}

/**
 * 加载 MCP 服务选项列表
 */
function loadMcpOptions(): void {
  pageMcpListAPI({ page: false }).then(res => {
    if (!isOk(res) || !res.data) return
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    mcpOptions.value = (res.data.rows || []) as WithId<McpRow>[]
  })
}

/**
 * 加载技能选项列表（仅查询启用技能）
 */
function loadSkillOptions(): void {
  pageSkillListAPI({ page: false, status: 1 }).then(res => {
    if (!isOk(res) || !res.data) return
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    skillOptions.value = (res.data.rows || []) as WithId<SkillRow>[]
  })
}

/**
 * 加载工作流选项列表，仅已发布且启用的工作流可作为工具
 */
function loadWorkflowOptions(): void {
  // page 为 BaseQuery 分页开关，api 层查询类型未声明，交叉类型补充入参
  const params: WfTemplateQuery & { page?: boolean } = { page: false }
  pageWorkflowListAPI(params).then(res => {
    if (!isOk(res) || !res.data) return
    const rows = res.data.rows || []
    // 列表行后端必返主键，筛出已发布行后主键仍在，断言 WithId 保证取值非空
    workflowOptions.value = rows.filter(w => w.status === 1 && w.revId) as WithId<WfTemplateResult>[]
  })
}

/**
 * 打开新建表单
 */
function handleOpenCreateForm(): void {
  form.value = createEmptyForm()
  formTitle.value = '新增 Agent'
  formVisible.value = true
}

/**
 * 打开修改表单，先拉取详情回填
 * @param agent 智能体行数据
 */
function handleOpenUpdateForm(agent: AgentRow): void {
  queryAgentDetailAPI({ id: agent.id }).then(res => {
    if (!isOk(res) || !res.data) return
    const d = res.data
    form.value = {
      id: d.id,
      name: d.name,
      chatModelId: d.chatModelId,
      sysPrompt: d.sysPrompt,
      maxMessages: d.maxMessages,
      maxToolCalls: d.maxToolCalls ?? 20,
      // 详情返回逗号分隔字符串，回填为多选控件数组
      tools: parseToolList(d.tools),
      kbIds: parseIdList(d.kbIds),
      graphIds: parseIdList(d.graphIds),
      mcpIds: parseIdList(d.mcpIds),
      skills: parseIdList(d.skills),
      workflowIds: parseIdList(d.workflowIds),
      description: d.description,
      status: d.status ?? 1,
    }
    formTitle.value = '修改 Agent'
    formVisible.value = true
  })
}

/**
 * 关闭表单
 */
function handleCloseForm(): void {
  form.value = createEmptyForm()
  if (formRef.value) {
    formRef.value.clearValidate()
  }
  formTitle.value = ''
  formVisible.value = false
}

/**
 * 提交表单（新增 / 修改）
 */
function handleSubmitForm(): void {
  formRef.value?.validate(valid => {
    if (!valid) return
    // 后端契约为逗号分隔字符串，与 tools/skills 一致统一在提交处 join(',')
    const data: AgentSaveParams = {
      id: form.value.id,
      name: form.value.name,
      chatModelId: form.value.chatModelId,
      sysPrompt: form.value.sysPrompt,
      maxMessages: form.value.maxMessages,
      maxToolCalls: form.value.maxToolCalls,
      tools: form.value.tools.join(','),
      kbIds: form.value.kbIds.join(','),
      graphIds: form.value.graphIds.join(','),
      mcpIds: form.value.mcpIds.join(','),
      skills: form.value.skills.join(','),
      workflowIds: form.value.workflowIds.join(','),
      description: form.value.description,
      status: form.value.status,
    }
    if (!data.id) {
      createAgentAPI(data).then(res => {
        if (!isOk(res)) return
        ElMessage.success('智能体创建成功')
        handleCloseForm()
        loadAgents()
      })
    } else {
      updateAgentAPI(data).then(res => {
        if (!isOk(res)) return
        ElMessage.success('智能体修改成功')
        handleCloseForm()
        loadAgents()
      })
    }
  })
}

/**
 * 删除智能体
 * @param agent 智能体行数据
 */
function handleDelete(agent: AgentRow): void {
  ElMessageBox.confirm('是否确定删除此条智能体?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteAgentAPI({ id: agent.id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('删除智能体成功')
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (agents.value.length === 1 && (query.value.pageNo || 1) > 1) {
        query.value.pageNo = (query.value.pageNo || 1) - 1
      }
      loadAgents()
    })
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.agent-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-xl;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.agent-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.agent-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.agent-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.agent-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.agent-grid {
  height: calc(100vh - #{$nav-height} - 175px);
  overflow-y: auto;
  padding-top: 6px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}
.empty-grid {
  height: calc(100vh - #{$nav-height} - 175px);
}

.drawer-footer {
  padding: 0 $spacing-md;
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}

</style>
