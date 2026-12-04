<template>
  <div class="app-container monitor-page">
    <MonitorToolbar
      v-model:node-key="nodeKey"
      v-model:range="range"
      :node-list="nodeList"
    />

    <div class="monitor-stat-row degrade-stat-row">
      <StatCard
          label="降级总次数"
          :value="totalDegrade"
          unit="次"
      />
      <StatCard
          label="样本总数"
          :value="totalSample"
          unit="次"
      />
      <StatCard
          label="整体触发率"
          :value="overallRate"
          unit="%"
      />
    </div>

    <el-row
        :gutter="16"
        class="monitor-chart-row"
    >
      <el-col :span="24">
        <el-card
            shadow="never"
            class="monitor-card"
        >
          <template #header><div class="monitor-card__title"><el-icon><TrendCharts /></el-icon>降级次数 / 触发率</div></template>
          <div
              ref="trendElRef"
              class="monitor-chart"
          ></div>
        </el-card>
      </el-col>
    </el-row>

    <div class="monitor-stack degrade-stack">
      <el-card
          shadow="never"
          class="monitor-card"
      >
        <template #header>
          <div class="monitor-card__header">
            <span class="monitor-card__title"><el-icon><Histogram /></el-icon>降级点位统计</span>
          </div>
        </template>
        <div class="table-fill">
          <el-table
              :data="pagedPointStats"
              size="small"
              height="calc(100vh - 800px)"
          >
            <el-table-column
                prop="pointName"
                label="降级点"
                min-width="220"
                show-overflow-tooltip
            >
              <template #default="scope">{{ scope.row.pointName || scope.row.point }}</template>
            </el-table-column>
            <el-table-column
                prop="point"
                label="点位编码"
                min-width="180"
                show-overflow-tooltip
            />
            <el-table-column
                prop="totalCount"
                label="样本数"
                width="110"
                align="center"
                sortable
            />
            <el-table-column
                prop="degradeCount"
                label="降级次数"
                width="110"
                align="center"
                sortable
            />
            <el-table-column
                label="触发率"
                min-width="180"
            >
              <template #default="scope">
                <el-progress
                  :percentage="Number(scope.row.degradeRate) || 0"
                  :status="rateStatus(scope.row)"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
          class="degrade-pagination"
          :current-page="query.pageNo"
          :page-size="query.pageSize"
          :page-sizes="[10, 20, 50]"
          :background="true"
          layout="total, sizes, prev, pager, next"
          :total="pointStats.length"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { Histogram, TrendCharts } from '@element-plus/icons-vue'
import StatCard from '@/components/Dashboard/StatCard.vue'
import MonitorToolbar from '@/components/MonitorToolbar/index.vue'
import { useChart } from '@/utils/useChart'
import { chartTokens } from '@/utils/chartTheme'
import { buildTimeRange } from '@/utils/monitorUtil'
import { queryNodeListAPI, queryDegradePointStatsAPI, queryDegradeTrendAPI, type MonitorNodeResult, type MonitorDegradeStatResult, type MonitorDegradeTrendResult } from '@/api/monitor/monitor'
import { isOk } from '@/types/api'

const REFRESH_INTERVAL = 30000

const nodeList = ref<MonitorNodeResult[]>([])
const nodeKey = ref<string>('')
const range = ref<string>('1h')
const pointStats = ref<MonitorDegradeStatResult[]>([])
const trend = ref<MonitorDegradeTrendResult[]>([])
const query = reactive({ pageNo: 1, pageSize: 10 })

const pagedPointStats = computed(() => {
  const start = (query.pageNo - 1) * query.pageSize
  return pointStats.value.slice(start, start + query.pageSize)
})

const totalDegrade = computed<number>(() => pointStats.value.reduce((sum, item) => sum + (item.degradeCount || 0), 0))
const totalSample = computed<number>(() => pointStats.value.reduce((sum, item) => sum + (item.totalCount || 0), 0))
const overallRate = computed<string>(() => {
  if (!totalSample.value) return '0.00'
  return ((totalDegrade.value / totalSample.value) * 100).toFixed(2)
})

const { elRef: trendElRef, setOption: setTrendOption } = useChart()

let timer: ReturnType<typeof setInterval> | undefined

// 主题切换后重建 option，图表色取自构建期 CSS 变量计算值
function handleThemeChange(): void {
  renderTrendChart()
}

onMounted(async () => {
  const nodeRes = await queryNodeListAPI()
  if (isOk(nodeRes)) nodeList.value = nodeRes.data || []
  const defaultNode = nodeList.value.find(node => node.online)
  if (defaultNode && !nodeKey.value) {
    // 默认选中第一个在线节点，nodeKey watcher 会触发首次加载
    nodeKey.value = defaultNode.nodeKey ?? ''
  } else {
    loadData()
  }
  window.addEventListener('app-theme-change', handleThemeChange)
  timer = setInterval(() => {
    if (range.value === '1h') loadData()
  }, REFRESH_INTERVAL)
})

onBeforeUnmount(() => {
  window.removeEventListener('app-theme-change', handleThemeChange)
  if (timer) clearInterval(timer)
})

watch([nodeKey, range], () => loadData())

watch(pointStats, () => {
  const maxPage = Math.max(1, Math.ceil(pointStats.value.length / query.pageSize))
  if (query.pageNo > maxPage) query.pageNo = maxPage
})

function handleSizeChange(size: number): void {
  query.pageSize = size
  query.pageNo = 1
}

function handleCurrentChange(pageNo: number): void {
  query.pageNo = pageNo
}

/**
 * 加载点位统计与分钟趋势
 */
function loadData(): void {
  const rangeQuery = { ...buildTimeRange(range.value), nodeKey: nodeKey.value }
  queryDegradePointStatsAPI(rangeQuery).then(res => {
    if (isOk(res)) pointStats.value = res.data || []
  })
  queryDegradeTrendAPI(rangeQuery).then(res => {
    if (!isOk(res)) return
    trend.value = res.data || []
    renderTrendChart()
  })
}

/**
 * QA命中是捷径优化非故障，触发率不做红色判定
 * @param row 点位统计行
 * @returns 状态标识
 */
function rateStatus(row: MonitorDegradeStatResult): '' | 'exception' {
  if (row.point === 'KB_QA_HIT') return ''
  return Number(row.degradeRate) > 5 ? 'exception' : ''
}

/**
 * 渲染降级次数与触发率双轴图
 */
function renderTrendChart(): void {
  const data = trend.value
  const tokens = chartTokens()
  const labels = data.map(item => item.snapshotDt?.substring(11, 16))
  setTrendOption({
    tooltip: { trigger: 'axis' },
    legend: { top: 0, left: 'center', itemWidth: 12, textStyle: { fontSize: 12 } },
    grid: { left: 48, right: 56, top: 40, bottom: 28 },
    xAxis: { type: 'category', data: labels, axisLabel: { fontSize: 10 } },
    yAxis: [
      { type: 'value', name: '次', nameGap: 8, minInterval: 1 },
      { type: 'value', name: '%', nameGap: 8, max: 100 }
    ],
    series: [
      {
        name: '降级次数',
        type: 'bar',
        data: data.map(item => item.degradeCount || 0),
        itemStyle: { color: tokens.primary }
      },
      {
        name: '触发率',
        type: 'line',
        smooth: true,
        showSymbol: false,
        yAxisIndex: 1,
        data: data.map(item => Number(item.degradeRate) || 0),
        itemStyle: { color: '#ff9500' }
      }
    ]
  })
}
</script>

<style scoped lang="scss">
@use "@/pages/siteManage/monitor/monitor.scss";

.degrade-stat-row {
  grid-template-columns: repeat(3, 1fr);
}

.degrade-stack {
  flex: none;
}

.degrade-pagination {
  flex: none;
  margin-top: $spacing-sm;
  justify-content: flex-end;
}
</style>
