<template>
  <div class="app-container cost-page">
    <div class="cost-panel">
      <div class="cost-toolbar">
        <el-date-picker
            v-model="month"
            type="month"
            placeholder="统计月份"
            value-format="YYYY-MM"
            :clearable="false"
        />
        <el-select
            v-if="sysAdmin"
            v-model="tenantFilter"
            placeholder="租户"
            clearable
            filterable
            style="width: 300px"
        >
          <el-option
              v-for="item in tenantOptions"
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
      </div>

      <div class="cost-overview">
        <div class="cost-chart-card">
          <div class="panel__head">
            <div class="panel__title"><el-icon><Histogram/></el-icon><span>日成本趋势</span></div>
          </div>
          <div
              ref="chartRef"
              class="cost-chart"
          ></div>
        </div>
        <div class="cost-stat-aside">
          <stat-card
              class="cost-stat-item"
              label="总成本"
              :value="formatMoney(stat.totalCost)"
              unit="元"
              type="primary"
          >
            <template #icon><el-icon><Money/></el-icon></template>
          </stat-card>
          <stat-card
              class="cost-stat-item"
              label="调用次数"
              :value="formatNumber(stat.callCount)"
              unit="次"
          >
            <template #icon><el-icon><TrendCharts/></el-icon></template>
          </stat-card>
          <stat-card
              class="cost-stat-item"
              label="输入成本"
              :value="formatMoney(stat.inputCost)"
              unit="元"
              type="success"
          >
            <template #icon><el-icon><Download/></el-icon></template>
          </stat-card>
          <stat-card
              class="cost-stat-item"
              label="输出成本"
              :value="formatMoney(stat.outputCost)"
              unit="元"
              type="warning"
          >
            <template #icon><el-icon><Upload/></el-icon></template>
          </stat-card>
        </div>
      </div>

      <div class="cost-table-card">
        <div class="panel__head">
          <div class="panel__title"><el-icon><Document/></el-icon><span>维度账单</span></div>
          <div class="cost-table-actions">
            <el-radio-group
                v-model="groupBy"
                @change="loadStats"
            >
              <el-radio-button
                  v-for="item in dimensionOptions"
                  :key="item.value"
                  :value="item.value"
              >{{ item.label }}</el-radio-button>
            </el-radio-group>
            <el-button
                v-hasPermi="['llm:cost:query']"
                type="primary"
                plain
                :disabled="statList.length === 0"
                @click="handleExportCsv"
            >
              <el-icon><Download/></el-icon>导出CSV
            </el-button>
          </div>
        </div>
        <div class="cost-table-fill">
          <el-table
              :data="statList"
              v-loading="tableLoading"
              size="small"
              height="100%"
          >
            <el-table-column
                prop="dimensionName"
                :label="dimensionLabel"
                min-width="160"
                align="center"
                show-overflow-tooltip
            />
            <el-table-column
                prop="callCount"
                label="调用次数"
                min-width="100"
                align="center"
            />
            <el-table-column
                prop="inputTokens"
                label="输入Token"
                min-width="110"
                align="center"
            />
            <el-table-column
                prop="outputTokens"
                label="输出Token"
                min-width="110"
                align="center"
            />
            <el-table-column
                prop="totalTokens"
                label="总Token"
                min-width="110"
                align="center"
            />
            <el-table-column
                prop="cachedTokens"
                label="缓存Token"
                min-width="110"
                align="center"
            />
            <el-table-column
                label="输入成本（元）"
                min-width="120"
                align="center"
            >
              <template #default="scope">{{ formatMoney(scope.row.inputCost) }}</template>
            </el-table-column>
            <el-table-column
                label="输出成本（元）"
                min-width="120"
                align="center"
            >
              <template #default="scope">{{ formatMoney(scope.row.outputCost) }}</template>
            </el-table-column>
            <el-table-column
                label="总成本（元）"
                min-width="120"
                align="center"
            >
              <template #default="scope">{{ formatMoney(scope.row.totalCost) }}</template>
            </el-table-column>
            <el-table-column
                label="缓存节省（元）"
                min-width="120"
                align="center"
            >
              <template #default="scope">{{ formatMoney(scope.row.cacheSavedCost) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { queryCostSummaryAPI, queryCostTrendAPI, queryCostStatsAPI, type ModelCostQuery, type ModelCostStatRow, type ModelCostSummaryRow, type ModelCostTrendRow } from '@/api/llm/cost'
import { pageTenantListAPI } from '@/api/manage/sys/tenant'
import { isOk } from '@/types/api'
import { isSysAdmin } from '@/utils/permissionUtil'
import StatCard from '@/components/Dashboard/StatCard.vue'
import { useChart } from '@/utils/useChart'
import { chartTokens } from '@/utils/chartTheme'
import type { EChartsCoreOption } from 'echarts'
import { Money, TrendCharts, Download, Upload, Histogram, Document } from '@element-plus/icons-vue'

interface LabelOption {
  /**
   * 选项值
   */
  value: string;

  /**
   * 选项名称
   */
  label: string;
}

interface TenantOption {
  /**
   * 租户id，列表接口必返，收窄为必填对齐 el-option value 约束
   */
  value: number;

  /**
   * 租户名称
   */
  label?: string;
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

interface TrendFieldDef {
  /**
   * 系列名称
   */
  name: string;

  /**
   * 趋势行取值字段
   */
  field: 'totalCost' | 'inputCost' | 'outputCost';
}

const sysAdmin = isSysAdmin()

const sceneOptions: LabelOption[] = [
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

const dimensionOptions = computed<LabelOption[]>(() => {
  const options: LabelOption[] = [
    { value: 'model', label: '按模型' },
    { value: 'scene', label: '按场景' }
  ]
  if (sysAdmin) {
    options.splice(1, 0, { value: 'tenant', label: '按租户' })
  }
  return options
})

const month = ref<string>(currentMonth())
const tenantFilter = ref<number | null>(null)
const sceneFilter = ref<string | null>(null)
const tenantOptions = ref<TenantOption[]>([])
const groupBy = ref<string>('model')

const tableLoading = ref<boolean>(false)
const statList = ref<ModelCostStatRow[]>([])

const stat = reactive({
  callCount: 0,
  inputCost: 0,
  outputCost: 0,
  totalCost: 0
})

const dimensionLabel = computed<string>(() => {
  const option = dimensionOptions.value.find(item => item.value === groupBy.value)
  return option ? option.label.replace('按', '') : '名称'
})

const { elRef: chartRef, setOption } = useChart()

let reloadTimer: ReturnType<typeof setTimeout> | null = null

// 主题切换后重建 option，图表色取自构建期 CSS 变量计算值
function handleThemeChange() {
  loadTrend()
}

onMounted(() => {
  if (sysAdmin) {
    loadTenantOptions()
  }
  loadSummary()
  loadTrend()
  loadStats()
  window.addEventListener('app-theme-change', handleThemeChange)
})

onBeforeUnmount(() => {
  window.removeEventListener('app-theme-change', handleThemeChange)
})

watch([month, tenantFilter, sceneFilter], () => {
  if (reloadTimer) clearTimeout(reloadTimer)
  reloadTimer = setTimeout(() => {
    loadSummary()
    loadTrend()
    loadStats()
  }, 300)
})

/**
 * 当前月份字符串
 */
function currentMonth(): string {
  const now = new Date()
  const pad = (num: number) => String(num).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}`
}

/**
 * 月份换算起止时间字符串
 */
function buildMonthRange(): { startTime: string; endTime: string } {
  const parts = month.value.split('-')
  const lastDay = new Date(Number(parts[0]), Number(parts[1]), 0).getDate()
  const pad = (num: number) => String(num).padStart(2, '0')
  return {
    startTime: `${month.value}-01 00:00:00`,
    endTime: `${month.value}-${pad(lastDay)} 23:59:59`
  }
}

/**
 * 组装成本查询参数
 */
function buildParams(): ModelCostQuery {
  const range = buildMonthRange()
  return {
    startTime: range.startTime,
    endTime: range.endTime,
    tenantId: tenantFilter.value || undefined,
    scene: sceneFilter.value || undefined
  }
}

/**
 * 加载租户下拉选项
 */
function loadTenantOptions(): void {
  pageTenantListAPI({ pageNo: 1, pageSize: 500 }).then(res => {
    if (!isOk(res)) return
    const rows = res.data.rows || []
    // 租户 id 后端必返，单点断言对齐选项值类型
    tenantOptions.value = rows.map(item => ({ value: item.id as number, label: item.name }))
  })
}

/**
 * 加载成本总计
 */
function loadSummary(): void {
  queryCostSummaryAPI(buildParams()).then(res => {
    if (!isOk(res)) return
    const data: ModelCostSummaryRow = res.data || {}
    stat.callCount = data.callCount || 0
    stat.inputCost = data.inputCost || 0
    stat.outputCost = data.outputCost || 0
    stat.totalCost = data.totalCost || 0
  })
}

/**
 * 加载每日成本趋势并拼装三条折线
 */
function loadTrend(): void {
  queryCostTrendAPI(buildParams()).then(res => {
    if (!isOk(res)) return
    const labels = buildDateLabels()
    const valueMap = new Map<string | undefined, ModelCostTrendRow>()
    ;(res.data || []).forEach(item => {
      valueMap.set(item.dt, item)
    })
    const trendColors = [chartTokens().primary, '#34c759', '#ff9500']
    const seriesDefs: TrendFieldDef[] = [
      { name: '总成本', field: 'totalCost' },
      { name: '输入成本', field: 'inputCost' },
      { name: '输出成本', field: 'outputCost' }
    ]
    const seriesList: TrendSeries[] = seriesDefs.map((item, index) => ({
      name: item.name,
      color: trendColors[index],
      data: labels.map(dt => {
        const row = valueMap.get(dt)
        return row ? Number(row[item.field] || 0) : 0
      })
    }))
    setOption(buildLineOption(labels, seriesList))
  })
}

/**
 * 按统计月份生成连续日期轴
 */
function buildDateLabels(): string[] {
  const parts = month.value.split('-')
  const lastDay = new Date(Number(parts[0]), Number(parts[1]), 0).getDate()
  const pad = (num: number) => String(num).padStart(2, '0')
  const labels: string[] = []
  for (let day = 1; day <= lastDay; day++) {
    labels.push(`${month.value}-${pad(day)}`)
  }
  return labels
}

/**
 * 拼装成本趋势折线 option
 * @param labels 日期轴
 * @param seriesList 系列数据
 */
function buildLineOption(labels: string[], seriesList: TrendSeries[]): EChartsCoreOption {
  return {
    tooltip: { trigger: 'axis', valueFormatter: (value: number | string) => `${value} 元` },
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
 * 加载当前维度账单
 */
function loadStats(): void {
  tableLoading.value = true
  const params: ModelCostQuery = { ...buildParams(), groupBy: groupBy.value }
  queryCostStatsAPI(params).then(res => {
    if (isOk(res)) {
      statList.value = res.data || []
    }
  }).finally(() => {
    tableLoading.value = false
  })
}

/**
 * 当前维度账单导出CSV，BOM头防Excel中文乱码
 */
function handleExportCsv(): void {
  const header = [dimensionLabel.value, '调用次数', '输入Token', '输出Token', '总Token', '缓存Token', '输入成本（元）', '输出成本（元）', '总成本（元）', '缓存节省（元）']
  const lines = [header.map(escapeCsvField).join(',')]
  statList.value.forEach(row => {
    const fields: (string | number | undefined)[] = [
      row.dimensionName || row.dimensionId,
      row.callCount || 0,
      row.inputTokens || 0,
      row.outputTokens || 0,
      row.totalTokens || 0,
      row.cachedTokens || 0,
      formatMoney(row.inputCost),
      formatMoney(row.outputCost),
      formatMoney(row.totalCost),
      formatMoney(row.cacheSavedCost)
    ]
    lines.push(fields.map(escapeCsvField).join(','))
  })
  const content = '\uFEFF' + lines.join('\r\n')
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `成本统计_${month.value}_${dimensionLabel.value}.csv`
  link.click()
  URL.revokeObjectURL(url)
}

/**
 * CSV字段转义
 * @param value 字段值
 */
function escapeCsvField(value: string | number | undefined): string {
  const text = String(value ?? '')
  if (text.includes(',') || text.includes('"') || text.includes('\n')) {
    return `"${text.replace(/"/g, '""')}"`
  }
  return text
}

/**
 * 千分位数值文本
 * @param value 数值
 */
function formatNumber(value: number | undefined): string {
  return (value || 0).toLocaleString()
}

/**
 * 金额文本，保留4位小数
 * @param value 金额
 */
function formatMoney(value: number | undefined): string {
  return Number(value || 0).toFixed(4)
}
</script>

<style scoped lang="scss">
.cost-page {
  height: 100%;
}

.cost-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
  overflow: hidden;
}

.cost-toolbar {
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

.cost-overview {
  flex: 0 1 320px;
  min-height: 0;
  display: flex;
  align-items: stretch;
  gap: $spacing-md;
}

.cost-stat-aside {
  flex: none;
  width: 40%;
  min-width: 440px;
  max-width: 540px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: $spacing-sm;
}

.cost-stat-item {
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

.cost-table-actions {
  display: flex;
  align-items: center;
  gap: $spacing-md;

  .el-button {
    margin-left: 0;
  }
}

.cost-chart-card {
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

.cost-chart {
  flex: 1;
  min-height: 0;
  width: 100%;
}

.cost-table-card {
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

.cost-table-fill {
  flex: 1 1 0;
  min-height: 0;
  overflow: hidden;
  margin-top: $spacing-sm;
}
</style>
