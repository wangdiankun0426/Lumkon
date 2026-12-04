<template>
  <div class="app-container trace-page">
    <div class="trace-panel">
      <div class="trace-toolbar">
        <el-input
            v-model="traceIdFilter"
            placeholder="链路追踪id"
            clearable
            style="width: 280px"
        />
        <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD HH:mm:ss"
            :shortcuts="dateShortcuts"
        />
        <el-select
            v-model="sceneFilter"
            placeholder="调用场景"
            clearable
            filterable
            style="width: 220px"
        >
          <el-option
              v-for="item in sceneOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
        <el-select
            v-model="statusFilter"
            placeholder="链路状态"
            clearable
            style="width: 160px"
        >
          <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
      </div>

      <div class="trace-table-card">
        <div class="panel__head">
          <div class="panel__title"><el-icon><Connection/></el-icon><span>链路列表</span></div>
        </div>
        <div class="trace-table-fill">
          <el-table
              :data="tableList"
              v-loading="tableLoading"
              size="small"
              height="100%"
          >
            <el-table-column
                prop="startDt"
                label="时间"
                min-width="170"
                align="center"
            />
            <el-table-column
                prop="traceId"
                label="链路追踪id"
                min-width="240"
                align="left"
                show-overflow-tooltip
            />
            <el-table-column
                prop="userName"
                label="使用人"
                min-width="100"
                align="center"
                show-overflow-tooltip
            />
            <el-table-column
                prop="sceneName"
                label="场景"
                min-width="140"
                align="center"
                show-overflow-tooltip
            />
            <el-table-column
                prop="spanCount"
                label="span数"
                min-width="80"
                align="center"
            />
            <el-table-column
                prop="modelCount"
                label="模型"
                min-width="70"
                align="center"
            />
            <el-table-column
                prop="toolCount"
                label="工具"
                min-width="70"
                align="center"
            />
            <el-table-column
                prop="retrieveCount"
                label="检索"
                min-width="70"
                align="center"
            />
            <el-table-column
                label="失败"
                min-width="70"
                align="center"
            >
              <template #default="scope">
                <span :class="{ 'trace-error-count': scope.row.errorCount > 0 }">{{ scope.row.errorCount }}</span>
              </template>
            </el-table-column>
            <el-table-column
                label="总耗时"
                min-width="100"
                align="center"
            >
              <template #default="scope">
                {{ scope.row.totalLatencyMs }} ms
              </template>
            </el-table-column>
            <el-table-column
                prop="inputTokens"
                label="输入Token"
                min-width="95"
                align="center"
            />
            <el-table-column
                prop="outputTokens"
                label="输出Token"
                min-width="95"
                align="center"
            />
            <el-table-column
                fixed="right"
                label="操作"
                width="90"
                align="center"
            >
              <template #default="scope">
                <el-button
                    v-hasPermi="['llm:trace:query']"
                    type="primary"
                    text
                    @click="openDetail(scope.row)"
                >详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
            class="trace-pagination"
            :current-page="query.pageNo"
            :page-size="query.pageSize"
            :page-sizes="[15, 30, 50]"
            :background="true"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <trace-detail-drawer
        v-model="detailVisible"
        :trace-id="activeTraceId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { pageTraceListAPI, type LlmTraceRow, type TracePageQuery } from '@/api/llm/trace'
import { isOk } from '@/types/api'
import TraceDetailDrawer from '@/components/Trace/TraceDetailDrawer.vue'
import { Connection } from '@element-plus/icons-vue'

interface SceneOption {
  /**
   * 场景编码
   */
  value: string;

  /**
   * 场景名称
   */
  label: string;
}

interface StatusOption {
  /**
   * 状态值，1全成功 -1有失败
   */
  value: number;

  /**
   * 状态名称
   */
  label: string;
}

const sceneOptions: SceneOption[] = [
  { value: 'CHAT', label: '模型对话' },
  { value: 'AGENT_CHAT', label: '智能体对话' },
  { value: 'WORKFLOW_LLM', label: '工作流模型节点' },
  { value: 'WORKFLOW_AGENT', label: '工作流智能体节点' },
  { value: 'KG_REASON', label: '图谱推理' },
  { value: 'KG_EXTRACT', label: '图谱抽取' },
  { value: 'KG_ENTITY_EXTRACT', label: '提问实体抽取' },
  { value: 'QA_GENERATE', label: '问答对生成' },
  { value: 'DOCUMENT_VECTOR', label: '文档向量化' },
  { value: 'RETRIEVE_VECTOR', label: '检索向量化' },
  { value: 'RETRIEVE_RERANK', label: '检索重排' },
  { value: 'KG_ENTITY_VECTOR', label: '图谱实体向量化' },
  { value: 'WORKFLOW_ITERATION', label: '工作流迭代节点' },
  { value: 'WORKFLOW_TOOL', label: '工作流工具调用' },
  { value: 'IMAGE_DESCRIBE', label: '图片描述' },
  { value: 'KG_COMMUNITY_REPORT', label: '社区报告生成' },
  { value: 'OTHER', label: '其他' }
]

const statusOptions: StatusOption[] = [
  { value: -1, label: '有失败' },
  { value: 1, label: '全成功' }
]

const dateShortcuts = [
  { text: '近7天', value: () => shortcutRange(6) },
  { text: '近30天', value: () => shortcutRange(29) }
]

const dateRange = ref<[string, string] | null>(rangeByDays(6))
const traceIdFilter = ref<string>('')
const sceneFilter = ref<string | null>(null)
const statusFilter = ref<number | null>(null)

const tableLoading = ref<boolean>(false)
const tableList = ref<LlmTraceRow[]>([])
const total = ref<number>(0)
const query = reactive({ pageNo: 1, pageSize: 15 })

const detailVisible = ref<boolean>(false)
const activeTraceId = ref<string>('')

let reloadTimer: ReturnType<typeof setTimeout> | null = null

onMounted(() => {
  loadTable()
})

watch([dateRange, traceIdFilter, sceneFilter, statusFilter], () => {
  if (reloadTimer) clearTimeout(reloadTimer)
  reloadTimer = setTimeout(() => {
    query.pageNo = 1
    loadTable()
  }, 300)
})

/**
 * 构造最近n天的起止时间字符串
 * @param days 往前推的天数，含今天
 */
function rangeByDays(days: number): [string, string] {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - days)
  return [`${formatDate(start)} 00:00:00`, `${formatDate(end)} 23:59:59`]
}

/**
 * 日期快捷选项，返回Date对象
 * @param days 往前推的天数，含今天
 */
function shortcutRange(days: number): [Date, Date] {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - days)
  return [start, end]
}

/**
 * 格式化为 yyyy-MM-dd
 * @param date 日期对象
 */
function formatDate(date: Date): string {
  const pad = (num: number) => String(num).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

/**
 * 组装列表查询参数
 */
function buildParams(): TracePageQuery {
  return {
    traceId: traceIdFilter.value || undefined,
    startTime: dateRange.value ? dateRange.value[0] : undefined,
    endTime: dateRange.value ? dateRange.value[1] : undefined,
    scene: sceneFilter.value || undefined,
    status: statusFilter.value ?? undefined
  }
}

/**
 * 加载链路聚合分页
 */
function loadTable(): void {
  tableLoading.value = true
  pageTraceListAPI({ ...buildParams(), pageNo: query.pageNo, pageSize: query.pageSize }).then(res => {
    if (!isOk(res)) return
    tableList.value = res.data.rows || []
    total.value = res.data.total || 0
  }).finally(() => {
    tableLoading.value = false
  })
}

/**
 * 切换每页数量
 * @param size 每页数量
 */
function handleSizeChange(size: number): void {
  query.pageSize = size
  query.pageNo = 1
  loadTable()
}

/**
 * 切换页码
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.pageNo = pageNo
  loadTable()
}

/**
 * 打开链路span明细抽屉
 * @param row 链路聚合行
 */
function openDetail(row: LlmTraceRow): void {
  activeTraceId.value = row.traceId ?? ''
  detailVisible.value = true
}
</script>

<style scoped lang="scss">
.trace-page {
  height: 100%;
}

.trace-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
  overflow: hidden;
}

.trace-toolbar {
  flex: none;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: $spacing-md;
  padding: $spacing-md $spacing-lg;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.panel__head {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: $spacing-sm;
  border-bottom: 1px solid $border-color-light;
}

.panel__title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 15px;
  font-weight: 600;
  color: $color-text-primary;

  .el-icon {
    color: $color-primary;
    font-size: 18px;
  }
}

.trace-table-card {
  flex: 1 1 0;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  padding: $spacing-md $spacing-lg;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.trace-table-fill {
  flex: 1 1 0;
  min-height: 0;
  overflow: hidden;
}

.trace-error-count {
  color: $el-color-danger;
  font-weight: 600;
}

.trace-pagination {
  flex: none;
  margin-top: $spacing-sm;
  justify-content: flex-end;
}
</style>