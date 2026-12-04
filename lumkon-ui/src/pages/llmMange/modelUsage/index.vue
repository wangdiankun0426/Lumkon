<template>
  <div class="app-container usage-page">
    <div class="usage-panel">
      <div class="usage-toolbar">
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
            v-model="typeFilter"
            placeholder="模型类型"
            clearable
            style="width: 300px"
        >
          <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
        <el-select
            v-model="sceneFilter"
            placeholder="调用场景"
            clearable
            filterable
            style="width: 300px"
        >
          <el-option
              v-for="item in sceneOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
        <el-select
            v-model="fallbackFilter"
            placeholder="是否降级"
            clearable
            style="width: 180px"
        >
          <el-option
              v-for="item in fallbackOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
        <el-select
            v-model="rateLimitFilter"
            placeholder="是否限流"
            clearable
            style="width: 180px"
        >
          <el-option
              v-for="item in rateLimitOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
      </div>

      <div class="usage-overview">
        <div class="usage-chart-card">
          <div class="panel__head">
            <div class="panel__title"><el-icon><Histogram/></el-icon><span>用量趋势</span></div>
          </div>
          <div
              ref="chartRef"
              class="usage-chart"
          ></div>
        </div>
        <div class="usage-stat-aside">
          <stat-card
              class="usage-stat-item"
              label="调用次数"
              :value="formatNumber(stat.callCount)"
              unit="次"
              type="primary"
          >
            <template #icon><el-icon><TrendCharts/></el-icon></template>
          </stat-card>
          <stat-card
              class="usage-stat-item"
              label="总 Token"
              :value="formatNumber(stat.totalTokens)"
              unit="tokens"
          >
            <template #icon><el-icon><Coin/></el-icon></template>
          </stat-card>
          <stat-card
              class="usage-stat-item"
              label="输入 Token"
              :value="formatNumber(stat.inputTokens)"
              unit="tokens"
              type="success"
          >
            <template #icon><el-icon><Download/></el-icon></template>
          </stat-card>
          <stat-card
              class="usage-stat-item"
              label="输出 Token"
              :value="formatNumber(stat.outputTokens)"
              unit="tokens"
              type="warning"
          >
            <template #icon><el-icon><Upload/></el-icon></template>
          </stat-card>
          <stat-card
              class="usage-stat-item"
              label="降级次数"
              :value="formatNumber(stat.fallbackCount)"
              unit="次"
              type="danger"
          >
            <template #icon><el-icon><Warning/></el-icon></template>
          </stat-card>
          <stat-card
              class="usage-stat-item"
              label="降级率"
              :value="formatPercent(stat.fallbackRate)"
              unit="%"
              type="danger"
          >
            <template #icon><el-icon><DataAnalysis/></el-icon></template>
          </stat-card>
          <stat-card
              class="usage-stat-item"
              label="限流次数"
              :value="formatNumber(stat.rateLimitCount)"
              unit="次"
              type="danger"
          >
            <template #icon><el-icon><CircleClose/></el-icon></template>
          </stat-card>
        </div>
      </div>

      <div class="usage-table-card">
        <div class="panel__head">
          <div class="panel__title"><el-icon><Document/></el-icon><span>调用明细</span></div>
        </div>
        <div class="usage-table-fill">
          <el-table
              :data="tableList"
              v-loading="tableLoading"
              size="small"
              height="100%"
          >
            <el-table-column
                prop="createdDt"
                label="时间"
                min-width="150"
                align="center"
            />
            <el-table-column
                prop="modelName"
                label="模型"
                min-width="160"
                align="center"
                show-overflow-tooltip
            />
            <el-table-column
                label="类型"
                min-width="90"
                align="center"
            >
              <template #default="scope">
                <el-tag
                    :type="tagType(scope.row.type)"
                    size="small"
                >{{ scope.row.typeName }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column
                prop="sceneName"
                label="场景"
                min-width="120"
                align="center"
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
                prop="inputTokens"
                label="输入Token"
                min-width="100"
                align="center"
            />
            <el-table-column
                prop="outputTokens"
                label="输出Token"
                min-width="100"
                align="center"
            />
            <el-table-column
                prop="totalTokens"
                label="总Token"
                min-width="100"
                align="center"
            />
            <el-table-column
                prop="retryCount"
                label="重试次数"
                min-width="90"
                align="center"
            />
            <el-table-column
                label="是否降级"
                min-width="100"
                align="center"
            >
              <template #default="scope">
                <el-tag
                    :type="scope.row.fallbackFlag === 1 ? 'danger' : 'info'"
                    size="small"
                >
                  {{ scope.row.fallbackFlag === 1 ? '已降级' : '未降级' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column
                label="是否限流"
                min-width="100"
                align="center"
            >
              <template #default="scope">
                <el-tag
                    :type="scope.row.rateLimitFlag === 1 ? 'danger' : 'info'"
                    size="small"
                >
                  {{ scope.row.rateLimitFlag === 1 ? '已限流' : '未限流' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
            class="usage-pagination"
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
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onBeforeUnmount, watch } from 'vue'
import {
  pageModelUsageListAPI,
  queryModelUsageSummaryAPI,
  queryModelUsageTrendAPI,
  type ModelUsageQuery,
  type ModelUsageRow,
  type ModelUsageSummaryRow
} from '@/api/llm/modelUsage'
import { isOk } from '@/types/api'
import StatCard from '@/components/Dashboard/StatCard.vue'
import { useChart } from '@/utils/useChart'
import { chartTokens } from '@/utils/chartTheme'
import type { EChartsCoreOption } from 'echarts'
import { TrendCharts, Coin, Download, Upload, Histogram, Document, Warning, DataAnalysis, CircleClose } from '@element-plus/icons-vue'

interface TypeOption {
  /**
   * 模型类型值
   */
  value: number;

  /**
   * 模型类型名称
   */
  label: string;
}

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

interface TrendSeries {
  /**
   * 系列名称
   */
  name: string;

  /**
   * 系列颜色
   */
  color?: string;

  /**
   * 系列数据
   */
  data: number[];
}

const TYPE_LANGUAGE = 1
const TYPE_VECTOR = 2
const TYPE_RERANK = 3

const typeOptions: TypeOption[] = [
  { value: TYPE_LANGUAGE, label: '语言模型' },
  { value: TYPE_VECTOR, label: '向量模型' },
  { value: TYPE_RERANK, label: '排序模型' }
]

const fallbackOptions: TypeOption[] = [
  { value: 1, label: '已降级' },
  { value: 0, label: '未降级' }
]

const rateLimitOptions: TypeOption[] = [
  { value: 1, label: '已限流' },
  { value: 0, label: '未限流' }
]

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

const dateShortcuts = [
  { text: '近7天', value: () => shortcutRange(6) },
  { text: '近30天', value: () => shortcutRange(29) },
  { text: '近90天', value: () => shortcutRange(89) }
]

const dateRange = ref<[string, string] | null>(rangeByDays(6))
const typeFilter = ref<number | null>(null)
const sceneFilter = ref<string | null>(null)
const fallbackFilter = ref<number | null>(null)
const rateLimitFilter = ref<number | null>(null)

const tableLoading = ref<boolean>(false)
const tableList = ref<ModelUsageRow[]>([])
const total = ref<number>(0)
const query = reactive({ pageNo: 1, pageSize: 15 })

const stat = reactive({
  callCount: 0,
  inputTokens: 0,
  outputTokens: 0,
  totalTokens: 0,
  fallbackCount: 0,
  fallbackRate: 0,
  rateLimitCount: 0
})

const { elRef: chartRef, setOption } = useChart()

let reloadTimer: ReturnType<typeof setTimeout> | null = null

// 主题切换后重建 option，图表色取自构建期 CSS 变量计算值
function handleThemeChange(): void {
  loadTrend()
}

onMounted(() => {
  loadSummary()
  loadTrend()
  loadTable()
  window.addEventListener('app-theme-change', handleThemeChange)
})

onBeforeUnmount(() => {
  window.removeEventListener('app-theme-change', handleThemeChange)
})

watch([dateRange, typeFilter, sceneFilter, fallbackFilter, rateLimitFilter], () => {
  if (reloadTimer) clearTimeout(reloadTimer)
  reloadTimer = setTimeout(() => {
    query.pageNo = 1
    loadSummary()
    loadTrend()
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
 * 组装用量查询参数
 */
function buildParams(): ModelUsageQuery {
  return {
    startTime: dateRange.value ? dateRange.value[0] : undefined,
    endTime: dateRange.value ? dateRange.value[1] : undefined,
    type: typeFilter.value || undefined,
    scene: sceneFilter.value || undefined,
    fallbackFlag: fallbackFilter.value ?? undefined,
    rateLimitFlag: rateLimitFilter.value ?? undefined
  }
}

/**
 * 加载类型汇总并累加概览卡片
 */
function loadSummary(): void {
  queryModelUsageSummaryAPI(buildParams()).then(res => {
    if (!isOk(res)) return
    const list: ModelUsageSummaryRow[] = res.data || []
    stat.callCount = list.reduce((sum, item) => sum + (item.callCount || 0), 0)
    stat.inputTokens = list.reduce((sum, item) => sum + (item.inputTokens || 0), 0)
    stat.outputTokens = list.reduce((sum, item) => sum + (item.outputTokens || 0), 0)
    stat.totalTokens = list.reduce((sum, item) => sum + (item.totalTokens || 0), 0)
    stat.fallbackCount = list.reduce((sum, item) => sum + (item.fallbackCount || 0), 0)
    stat.fallbackRate = stat.callCount > 0 ? stat.fallbackCount * 100 / stat.callCount : 0
    stat.rateLimitCount = list.reduce((sum, item) => sum + (item.rateLimitCount || 0), 0)
  })
}

/**
 * 加载每日趋势并按类型拼装三条折线
 */
function loadTrend(): void {
  queryModelUsageTrendAPI(buildParams()).then(res => {
    if (!isOk(res)) return
    const labels = buildDateLabels()
    const valueMap = new Map<string, number>()
    ;(res.data || []).forEach(item => {
      valueMap.set(`${item.dt}_${item.type}`, item.totalTokens || 0)
    })
    const trendColors = [chartTokens().primary, '#34c759', '#ff9500']
    const seriesList: TrendSeries[] = typeOptions.map((item, index) => ({
      name: item.label,
      color: trendColors[index],
      data: labels.map(dt => valueMap.get(`${dt}_${item.value}`) || 0)
    }))
    setOption(buildLineOption(labels, seriesList))
  })
}

/**
 * 按当前筛选日期范围生成连续日期轴
 */
function buildDateLabels(): string[] {
  if (!dateRange.value) return []
  const start = new Date(dateRange.value[0].replace(/-/g, '/'))
  const end = new Date(dateRange.value[1].replace(/-/g, '/'))
  const labels: string[] = []
  const cursor = new Date(start)
  while (cursor <= end && labels.length < 92) {
    labels.push(formatDate(cursor))
    cursor.setDate(cursor.getDate() + 1)
  }
  return labels
}

/**
 * 拼装趋势折线 option
 * @param labels 日期轴
 * @param seriesList 系列数据
 */
function buildLineOption(labels: string[], seriesList: TrendSeries[]): EChartsCoreOption {
  return {
    tooltip: { trigger: 'axis', valueFormatter: (value: number | string) => `${value} tokens` },
    legend: { top: 0, right: 0, itemWidth: 12, textStyle: { fontSize: 12 } },
    grid: { left: 56, right: 16, top: 36, bottom: 24 },
    xAxis: { type: 'category', data: labels, axisLabel: { fontSize: 10 } },
    yAxis: { type: 'value', scale: true },
    series: seriesList.map(item => ({
      name: item.name,
      type: 'line',
      smooth: true,
      showSymbol: false,
      data: item.data,
      itemStyle: { color: item.color },
      areaStyle: { opacity: 0.08 }
    }))
  }
}

/**
 * 加载明细分页
 */
function loadTable(): void {
  tableLoading.value = true
  pageModelUsageListAPI({ ...buildParams(), pageNo: query.pageNo, pageSize: query.pageSize }).then(res => {
    if (isOk(res)) {
      tableList.value = res.data.rows || []
      total.value = res.data.total || 0
    }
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
 * el-tag 可取的颜色类型
 */
type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

/**
 * 模型类型标签色
 * @param type 模型类型
 */
function tagType(type: number | undefined): TagType {
  if (type === TYPE_LANGUAGE) return 'primary'
  if (type === TYPE_VECTOR) return 'success'
  if (type === TYPE_RERANK) return 'warning'
  return 'info'
}

/**
 * 千分位数值文本
 * @param value 数值
 */
function formatNumber(value: number | undefined): string {
  return (value || 0).toLocaleString()
}

/**
 * 百分比文本，保留2位小数
 * @param value 比率
 */
function formatPercent(value: number | undefined): string {
  return Number(value || 0).toFixed(2)
}
</script>

<style scoped lang="scss">
.usage-page {
  height: 100%;
}

.usage-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
  overflow: hidden;
}

.usage-toolbar {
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

.usage-overview {
  flex: 0 1 320px;
  min-height: 0;
  display: flex;
  align-items: stretch;
  gap: $spacing-md;
}

.usage-stat-aside {
  flex: none;
  width: 40%;
  min-width: 440px;
  max-width: 540px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: $spacing-sm;
}

.usage-stat-item {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: $spacing-sm $spacing-md;

  :deep(.stat-card__label) {
    font-size: 12px;
  }

  :deep(.stat-card__value) {
    margin-top: $spacing-xs;
    font-size: 22px;
  }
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

.usage-chart-card {
  flex: 1;
  min-width: 0;
  min-height: 0;
  height: 100%;
  padding: $spacing-md $spacing-lg;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.usage-chart {
  flex: 1;
  min-height: 0;
  width: 100%;
}

.usage-table-card {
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

.usage-table-fill {
  flex: 1 1 0;
  min-height: 0;
  overflow: hidden;
}

.usage-pagination {
  flex: none;
  margin-top: $spacing-sm;
  justify-content: flex-end;
}
</style>
