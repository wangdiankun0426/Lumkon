<template>
  <div
      class="dashboard"
      v-loading="loading"
  >
    <!-- 顶部渐变横幅（通铺到顶、左右不留白） -->
    <div class="dash-hero">
      <div class="dash-hero__left">
        <div class="dash-hero__date">
          <el-icon><Calendar/></el-icon>
          <span>{{ todayText }}</span>
        </div>
        <div class="dash-hero__title">{{ greetingText }}，<em>{{ userName || '朋友' }}</em></div>
        <div class="dash-hero__sub">
          欢迎使用Lumkon，聚微光成智，燃无限可能！
          <template v-if="todoCount > 0"> 今天有 <b>{{ todoCount }}</b> 件待办 等待处理。</template>
        </div>
      </div>
      <div class="dash-hero__right">
        <el-button
            class="dash-hero__ai"
            @click="goModel"
        >
          <el-icon><ChatDotRound/></el-icon>
          开始 AI 对话
        </el-button>
      </div>
    </div>

    <div class="dash-body">
      <!-- 数据概览 -->
      <div class="dash-kpi">
        <StatCard label="模型调用总次数" :value="formatNumber(overview?.callCount)" unit="次"
                  sub="累计">
          <template #icon><el-icon><Promotion/></el-icon></template>
        </StatCard>
        <StatCard label="Token 总消耗" :value="formatNumber(overview?.totalTokens)" unit=""
                  :sub="`输入 ${formatNumber(overview?.inputTokens)} · 输出 ${formatNumber(overview?.outputTokens)}`">
          <template #icon><el-icon><Coin/></el-icon></template>
        </StatCard>
        <StatCard label="模型" :value="overview?.modelCount ?? 0" unit="个" sub="点击使用"
                  class="kpi-clickable" @click="goModel">
          <template #icon><el-icon><Cpu/></el-icon></template>
        </StatCard>
        <StatCard label="智能体" :value="overview?.agentCount ?? 0" unit="个" sub="点击使用"
                  class="kpi-clickable" @click="goAgent">
          <template #icon><el-icon><MagicStick/></el-icon></template>
        </StatCard>
        <StatCard label="工作流" :value="overview?.workflowCount ?? 0" unit="个" sub="点击使用"
                  class="kpi-clickable" @click="goWorkflow">
          <template #icon><el-icon><Share/></el-icon></template>
        </StatCard>
        <StatCard label="我的待办" :value="todoCount" unit="件"
                  sub="点击查看处理" class="kpi-clickable" @click="goTodo">
          <template #icon><el-icon><Bell/></el-icon></template>
        </StatCard>
        <StatCard label="我的文档" :value="overview?.documentCount ?? 0" unit="份" sub="点击查看"
                  class="kpi-clickable" @click="goDms">
          <template #icon><el-icon><Document/></el-icon></template>
        </StatCard>
      </div>

      <!-- 趋势 + 智能推荐 -->
      <div class="dash-row dash-row--chart">
        <div class="panel trend-panel">
          <div class="panel__head">
            <div class="panel__title">
              <span class="panel__icon panel__icon--blue"><el-icon><Histogram/></el-icon></span>
              <span>用量趋势</span>
              <span class="trend-legend">
                <button
                    type="button"
                    class="trend-legend__item"
                    :class="{ 'is-active': trendMetric !== 'token' }"
                    @click="toggleTrendMetric('call')"
                >
                  <i
                      class="trend-legend__dot"
                      :style="{ background: chartPalette.blue }"
                  ></i>调用次数
                </button>
                <button
                    type="button"
                    class="trend-legend__item"
                    :class="{ 'is-active': trendMetric !== 'call' }"
                    @click="toggleTrendMetric('token')"
                >
                  <i
                      class="trend-legend__line"
                      :style="{ borderColor: chartPalette.cyan }"
                  ></i>Token 消耗
                </button>
              </span>
            </div>
            <el-select
                v-model="trendDays"
                size="small"
                class="range-select"
                @change="loadTrend"
            >
              <el-option
                  :value="7"
                  label="近一周"
              />
              <el-option
                  :value="30"
                  label="近一月"
              />
              <el-option
                  :value="90"
                  label="近三月"
              />
            </el-select>
          </div>
          <div
              ref="trendChartRef"
              class="trend-chart"
          />
        </div>
        <RankCard
            title="智能推荐"
            :list="hotRecommend"
            unit="次"
            show-type-tag
        >
          <template #icon><StarFilled/></template>
        </RankCard>
      </div>

      <!-- 文档上传趋势 -->
      <div class="dash-row dash-row--upload">
        <div class="panel upload-trend-panel">
          <div class="panel__head">
            <div class="panel__title">
              <span class="panel__icon panel__icon--blue"><el-icon><UploadFilled/></el-icon></span>
              <span>文档上传趋势</span>
            </div>
            <el-select
                v-model="docTrendDays"
                size="small"
                class="range-select"
                @change="loadDocTrend"
            >
              <el-option
                  :value="7"
                  label="近一周"
              />
              <el-option
                  :value="30"
                  label="近一月"
              />
              <el-option
                  :value="90"
                  label="近三月"
              />
            </el-select>
          </div>
          <div
              ref="docTrendChartRef"
              class="doc-trend-chart"
          />
        </div>
        <div class="panel follow-doc-panel">
          <div class="panel__head">
            <div class="panel__title">
              <span class="panel__icon panel__icon--blue"><el-icon><StarFilled/></el-icon></span>
              <span>我关注的文档</span>
            </div>
            <el-button
                text
                type="primary"
                @click="goFollowDocuments"
            >全部</el-button>
          </div>
          <div
              v-if="followDocuments.length"
              class="follow-doc-list"
          >
            <div
                v-for="item in followDocuments"
                :key="item.docId"
                class="follow-doc-item"
                @click="handlePreviewFollowDocument(item)"
            >
              <span
                  class="follow-doc-item__name"
                  :title="item.name"
              >{{ item.name }}</span>
              <el-tag
                  size="small"
                  type="info"
                  class="follow-doc-item__version"
              >V{{ item.versionNo }}</el-tag>
              <el-button
                  type="warning"
                  link
                  class="follow-doc-item__cancel"
                  title="取消关注"
                  aria-label="取消关注"
                  @click.stop="handleUnfollowDocument(item)"
              >
                <el-icon><StarFilled/></el-icon>
              </el-button>
              <span class="follow-doc-item__time">{{ formatFollowTime(item.followDt) }}</span>
            </div>
          </div>
          <el-empty
              v-else
              :image-size="80"
              description="暂无关注文档"
              class="panel__empty"
          />
        </div>
      </div>

      <!-- 底部三块 -->
      <div class="dash-row dash-row--bottom">
        <div class="panel">
          <div class="panel__head">
            <div class="panel__title">
              <span class="panel__icon panel__icon--blue"><el-icon><BellFilled/></el-icon></span>
              <span>与我相关</span>
            </div>
            <el-button
                text
                type="primary"
                @click="goApply"
            >全部</el-button>
          </div>
          <div class="flow-wrap">
            <div
                ref="todoChartRef"
                class="todo-chart"
            />
            <div class="flow-legend">
              <button
                  v-for="item in flowLegend"
                  :key="item.name"
                  type="button"
                  class="flow-legend__row"
                  :class="{ 'is-active': selectedFlow === null || selectedFlow === item.name }"
                  @click="toggleFlowItem(item.name)"
              >
                <i :style="{ background: item.color }"></i>
                <span class="flow-legend__name">{{ item.name }}</span>
                <b>{{ item.value }}</b>
              </button>
            </div>
          </div>
        </div>

        <div class="panel apply-panel">
          <div class="panel__head">
            <div class="panel__title">
              <span class="panel__icon panel__icon--blue"><el-icon><StarFilled/></el-icon></span>
              <span>收藏的流程</span>
            </div>
            <el-button
                text
                type="primary"
                @click="goApply"
            >全部</el-button>
          </div>
          <div
              v-if="favoriteTemplates.length"
              class="favorite-grid"
          >
            <button
                v-for="item in favoriteTemplates"
                :key="item.id"
                type="button"
                class="favorite-card"
                @click="handleOpenFavorite(item)"
            >
              <span class="favorite-card__icon"><el-icon><FlowApplication/></el-icon></span>
              <span class="favorite-card__main">
                <span class="favorite-card__name-row">
                  <span
                      class="favorite-card__name"
                      :title="item.name"
                  >{{ item.name }}</span>
                  <span
                      v-if="item.typeName"
                      class="favorite-card__type"
                  >{{ item.typeName }}</span>
                </span>
                <span
                    class="favorite-card__desc"
                    :title="item.remark"
                >{{ item.remark || '暂无描述' }}</span>
              </span>
            </button>
          </div>
          <el-empty
              v-else
              :image-size="80"
              description="暂无收藏流程"
              class="panel__empty"
          />
        </div>

        <div class="panel todo-panel">
          <div class="panel__head">
            <div class="panel__title">
              <span class="panel__icon panel__icon--blue"><el-icon><BellFilled/></el-icon></span>
              <span>我的待办</span>
            </div>
            <el-button
                text
                type="primary"
                @click="goTodo"
            >全部</el-button>
          </div>
          <div
              v-if="todoList.length"
              class="todo-list"
          >
            <div
                v-for="item in todoList"
                :key="item.id"
                class="todo-item"
                @click="goTodo"
            >
              <span class="todo-item__icon"><el-icon><Tickets/></el-icon></span>
              <span
                  class="todo-item__name"
                  :title="item.name"
              >{{ item.name }}</span>
              <el-tag
                  v-if="item.typeName"
                  size="small"
                  round
                  :type="typeTagType(item.typeName)"
                  class="todo-item__tag"
              >{{ item.typeName }}</el-tag>
              <el-tag
                  size="small"
                  :type="levelTagType(item.level)"
                  effect="light"
                  class="todo-item__tag"
              >{{ item.levelName || '一般' }}</el-tag>
              <span
                  v-if="todoTime(item)"
                  class="todo-item__time"
              >{{ todoTime(item) }}</span>
            </div>
          </div>
          <el-empty
              v-else
              :image-size="80"
              description="暂无待办"
              class="panel__empty"
          />
        </div>
      </div>
    </div>
    <flow-apply-drawer
        v-model="applyVisible"
        :template-id="applyTemplateId"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, nextTick, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Bell, BellFilled, Calendar, ChatDotRound, Coin, Cpu, Document,
  Histogram, MagicStick, Promotion, Share, StarFilled, Tickets, UploadFilled
} from '@element-plus/icons-vue'
import {
  queryUsageTrendAPI, queryFlowCountAPI, queryRecommendAPI, queryOverviewAPI, queryDocumentUploadTrendAPI,
  queryFollowDocumentListAPI,
  type DashboardOverviewResult, type ModelUsageTrendResult, type FlowCountResult, type DashboardHotResult,
  type DocumentUploadTrendResult, type FollowDocumentResult
} from '@/api/home/home'
import { unfollowDocumentAPI } from '@/api/dms/document'
import {pageMyTodoListAPI, type FlowInstanceResult} from '@/api/flow/instance'
import {queryFavoriteTemplateListAPI, type FlowTemplateResult} from '@/api/flow/template'
import { isOk } from '@/types/api'
import { useChart } from '@/utils/useChart'
import { chartTokens } from '@/utils/chartTheme'
import { useGetter } from '@/store/typed'
import StatCard from '@/components/Dashboard/StatCard.vue'
import RankCard from '@/components/Dashboard/RankCard.vue'
import FlowApplyDrawer from '@/components/FlowApplyDrawer/index.vue'
import FlowApplication from '@/assets/icons/flowApplication.vue'
import { typeTagType } from '@/utils/flowUtil'

/**
 * 趋势按日聚合点
 */
interface TrendPoint {
  /**
   * 调用次数
   */
  callCount: number;

  /**
   * token 合计
   */
  totalTokens: number;
}

const router = useRouter()
const loading = ref<boolean>(false)
// 用量趋势独立时间范围，默认近一周
const trendDays = ref<number>(7)
// 用量趋势展示维度，both 双线，call 仅调用次数，token 仅 Token 消耗
const trendMetric = ref<'both' | 'call' | 'token'>('both')
// 文档上传趋势独立时间范围，默认近一周
const docTrendDays = ref<number>(7)

const userInfoGetter = useGetter('user/getUserInfo');
const userName = computed<string>(() => userInfoGetter.value?.name || '')

const greetingText = computed<string>(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '凌晨好'
  if (hour < 9) return '早上好'
  if (hour < 12) return '上午好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todayText = computed<string>(() => {
  const week = ['日', '一', '二', '三', '四', '五', '六']
  const now = new Date()
  return `${now.getMonth() + 1}月${now.getDate()}日 星期${week[now.getDay()]}`
})

const overview = ref<DashboardOverviewResult | null>(null)
const usageTrend = ref<ModelUsageTrendResult[]>([])
const docTrend = ref<DocumentUploadTrendResult[]>([])
const followDocuments = ref<FollowDocumentResult[]>([])
const todoList = ref<FlowInstanceResult[]>([])
const flowCount = ref<FlowCountResult>({ todoCount: 0, doneCount: 0, applicationCount: 0, copyCount: 0 })
// 待办数取流程四项统计的 todoCount，全页单一数据源
const todoCount = computed<number>(() => flowCount.value.todoCount || 0)
// 与我相关选中类型，空表示展示全部
const selectedFlow = ref<string | null>(null)
const favoriteTemplates = ref<FlowTemplateResult[]>([])
// 收藏流程申请抽屉
const applyVisible = ref<boolean>(false)
const applyTemplateId = ref<number | undefined>(undefined)
const hotRecommend = ref<DashboardHotResult[]>([])

const { elRef: trendChartRef, setOption: setTrendOption } = useChart()
const { elRef: todoChartRef, setOption: setTodoOption } = useChart()
const { elRef: docTrendChartRef, setOption: setDocTrendOption } = useChart()

// 趋势图色板，canvas 不识别 CSS 变量故集中管理
const chartPalette = {
  blue: '#2f7bff',
  cyan: '#22c8d8',
  purple: '#9a7bf7',
  white: '#ffffff',
  blueAreaTop: 'rgba(47,123,255,0.18)',
  blueAreaBottom: 'rgba(47,123,255,0)',
  cyanAreaTop: 'rgba(34,200,216,0.14)',
  cyanAreaBottom: 'rgba(34,200,216,0)',
  purpleAreaTop: 'rgba(154,123,247,0.18)',
  purpleAreaBottom: 'rgba(154,123,247,0)'
}

// 与我相关环形图柔和配色，低饱和避免撞色生硬
const flowPalette = {
  todo: '#F6BD16',
  done: '#5AD8A6',
  application: '#5B8FF9',
  copy: '#9270CA'
}

// 图例与环形图同源共用色板
const flowLegend = computed(() => {
  const c = flowCount.value
  return [
    { name: '我的待办', value: c.todoCount || 0, color: flowPalette.todo },
    { name: '我的已办', value: c.doneCount || 0, color: flowPalette.done },
    { name: '我的申请', value: c.applicationCount || 0, color: flowPalette.application },
    { name: '抄送给我', value: c.copyCount || 0, color: flowPalette.copy }
  ]
})

/**
 * 加载用量趋势，时间范围由趋势卡选择器控制
 */
function loadTrend(): Promise<void> {
  return queryUsageTrendAPI({ rangeDays: trendDays.value }).then(res => {
    if (!isOk(res)) {
      return
    }
    usageTrend.value = res.data || []
    nextTick(() => renderTrend())
  })
}

/**
 * 加载文档上传趋势，时间范围由上传趋势卡选择器控制
 */
function loadDocTrend(): Promise<void> {
  return queryDocumentUploadTrendAPI({ rangeDays: docTrendDays.value }).then(res => {
    if (!isOk(res)) {
      return
    }
    docTrend.value = res.data || []
    nextTick(() => renderDocTrend())
  })
}

/**
 * 加载我关注的文档
 */
function loadFollowDocuments(): Promise<void> {
  return queryFollowDocumentListAPI().then(res => {
    if (!isOk(res)) {
      return
    }
    followDocuments.value = res.data || []
  })
}

function formatNumber(value: unknown): string {
  const num = Number(value || 0)
  if (num >= 100000000) return `${(num / 100000000).toFixed(1)}亿`
  if (num >= 10000) return `${(num / 10000).toFixed(1)}万`
  return num.toLocaleString()
}

/**
 * 加载工作台全部卡片，统计与推荐不限时间范围，趋势时间窗由 loadTrend 独立控制
 */
function loadFixed(): Promise<PromiseSettledResult<void>[]> {
  const tasks: Promise<void>[] = [
    queryOverviewAPI().then(res => {
      if (isOk(res)) {
        overview.value = res.data
      }
    }),
    loadTrend(),
    loadDocTrend(),
    loadFollowDocuments(),
    pageMyTodoListAPI({pageNo: 1, pageSize: 8}).then(res => {
      if (isOk(res)) {
        todoList.value = res.data?.rows || []
      }
    }),
    queryFlowCountAPI().then(res => {
      if (isOk(res)) {
        flowCount.value = res.data || flowCount.value
      }
      nextTick(() => renderTodoChart())
    }),
    queryFavoriteTemplateListAPI().then(res => {
      if (isOk(res)) {
        favoriteTemplates.value = res.data || []
      }
    }),
    queryRecommendAPI().then(res => {
      if (isOk(res)) {
        hotRecommend.value = res.data || []
      }
    })
  ]
  return Promise.allSettled(tasks)
}

/**
 * 构造按天日期标签与完整日期
 * @param days 统计天数
 * @returns 短标签与完整日期
 */
function buildDateLabels(days: number): { labels: string[]; fullLabels: string[] } {
  const labels: string[] = []
  const fullLabels: string[] = []
  const now = new Date()
  for (let i = days - 1; i >= 0; i--) {
    const d = new Date(now.getTime() - i * 24 * 3600 * 1000)
    const full = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    fullLabels.push(full)
    labels.push(full.slice(5))
  }
  return { labels, fullLabels }
}

/**
 * 切换用量趋势展示维度，再次点击当前维度恢复双线
 * @param metric 维度
 */
function toggleTrendMetric(metric: 'call' | 'token'): void {
  trendMetric.value = trendMetric.value === metric ? 'both' : metric
  renderTrend()
}

function renderTrend(): void {
  // 无数据时仍按日期区间渲染坐标轴与零值曲线，避免图表区域空白
  const { labels, fullLabels } = buildDateLabels(trendDays.value)
  const map: Record<string, TrendPoint> = {}
  fullLabels.forEach(full => {
    map[full] = { callCount: 0, totalTokens: 0 }
  })
  usageTrend.value.forEach(item => {
    const point = item.dt ? map[item.dt] : undefined
    if (point) {
      point.callCount += Number(item.callCount || 0)
      point.totalTokens += Number(item.totalTokens || 0)
    }
  })
  const calls = fullLabels.map(full => map[full]?.callCount ?? 0)
  const tokensData = fullLabels.map(full => map[full]?.totalTokens ?? 0)
  const showCall = trendMetric.value !== 'token'
  const showToken = trendMetric.value !== 'call'
  const tokens = chartTokens()
  const yAxis: Record<string, unknown>[] = [
    {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: tokens.split } },
      axisLabel: { color: tokens.text }
    }
  ]
  if (showCall && showToken) {
    yAxis.push({
      type: 'value',
      minInterval: 1,
      splitLine: { show: false },
      axisLabel: { show: false }
    })
  }
  const series: Record<string, unknown>[] = []
  if (showCall) {
    series.push({
      name: '调用次数',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 7,
      lineStyle: { color: chartPalette.blue, width: 2.5 },
      itemStyle: { color: chartPalette.blue, borderColor: chartPalette.white, borderWidth: 1.5 },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: chartPalette.blueAreaTop },
            { offset: 1, color: chartPalette.blueAreaBottom }
          ]
        }
      },
      data: calls
    })
  }
  if (showToken) {
    series.push({
      name: 'Token消耗',
      type: 'line',
      yAxisIndex: showCall ? 1 : 0,
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { color: chartPalette.cyan, width: 2, type: 'dashed' },
      itemStyle: { color: chartPalette.cyan, borderColor: chartPalette.white, borderWidth: 1.5 },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: chartPalette.cyanAreaTop },
            { offset: 1, color: chartPalette.cyanAreaBottom }
          ]
        }
      },
      data: tokensData
    })
  }
  setTrendOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 52, right: 20, top: 24, bottom: 30 },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: tokens.split } },
      axisTick: { show: false },
      axisLabel: { color: tokens.text }
    },
    yAxis: yAxis,
    series: series
  })
}

function renderDocTrend(): void {
  // 无数据时仍按日期区间渲染坐标轴与零值曲线，避免图表区域空白
  const { labels, fullLabels } = buildDateLabels(docTrendDays.value)
  const map: Record<string, number> = {}
  fullLabels.forEach(full => {
    map[full] = 0
  })
  docTrend.value.forEach(item => {
    const dt = item.dt
    if (dt && map[dt] != null) {
      map[dt] = (map[dt] ?? 0) + Number(item.uploadCount || 0)
    }
  })
  const uploads = fullLabels.map(full => map[full] ?? 0)
  const tokens = chartTokens()
  setDocTrendOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 52, right: 20, top: 24, bottom: 30 },
    xAxis: {
      type: 'category',
      data: labels,
      axisLine: { lineStyle: { color: tokens.split } },
      axisTick: { show: false },
      axisLabel: { color: tokens.text }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: tokens.split } },
      axisLabel: { color: tokens.text }
    },
    series: [
      {
        name: '上传文档',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        lineStyle: { color: chartPalette.purple, width: 2.5 },
        itemStyle: { color: chartPalette.purple, borderColor: chartPalette.white, borderWidth: 1.5 },
        areaStyle: {
          color: {
            type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: chartPalette.purpleAreaTop },
              { offset: 1, color: chartPalette.purpleAreaBottom }
            ]
          }
        },
        data: uploads
      }
    ]
  })
}

/**
 * 取消关注文档，成功后从列表移除
 * @param item 关注文档行
 */
function handleUnfollowDocument(item: FollowDocumentResult): void {
  const docId = item.docId
  if (docId == null) {
    return
  }
  unfollowDocumentAPI({ docId }).then(res => {
    if (!isOk(res)) return
    followDocuments.value = followDocuments.value.filter(doc => doc.docId !== docId)
    ElMessage.success('已取消关注')
  })
}

/**
 * 打开资料库与我相关
 */
function goFollowDocuments(): void {
  router.push({ path: '/home/dms', query: { module: 'related', tab: 'follow' } })
}

/**
 * 新标签页预览关注文档
 * @param item 关注文档行
 */
function handlePreviewFollowDocument(item: FollowDocumentResult): void {
  const docId = item.docId
  if (docId == null) {
    return
  }
  const { href } = router.resolve({ path: '/document/preview', query: { id: docId } })
  window.open(href, '_blank')
}

/**
 * 关注时间格式化为 MM-DD HH:mm
 * @param value 关注时间
 * @returns 格式化时间
 */
function formatFollowTime(value?: string): string {
  if (!value) {
    return ''
  }
  return value.length >= 16 ? value.slice(5, 16) : value
}

function levelTagType(level?: number): 'primary' | 'success' | 'info' | 'warning' | 'danger' {
  if (level === 3) return 'danger'
  if (level === 2) return 'primary'
  return 'info'
}

/**
 * 待办时间：今天显示「今天 HH:mm」，其余显示「MM-DD HH:mm」
 */
function todoTime(item: FlowInstanceResult): string {
  const raw = item.createdDt || item.updatedDt
  if (!raw) return ''
  const d = new Date(String(raw).replace(/-/g, '/'))
  if (isNaN(d.getTime())) return ''
  const pad = (n: number): string => String(n).padStart(2, '0')
  const hm = `${pad(d.getHours())}:${pad(d.getMinutes())}`
  const now = new Date()
  if (d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth() && d.getDate() === now.getDate()) {
    return `今天 ${hm}`
  }
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${hm}`
}

/**
 * 切换与我相关选中类型，再次点击当前类型恢复全部
 * @param name 类型名称
 */
function toggleFlowItem(name: string): void {
  selectedFlow.value = selectedFlow.value === name ? null : name
  renderTodoChart()
}

function renderTodoChart(): void {
  const c = flowCount.value
  const total = (c.todoCount || 0) + (c.doneCount || 0) + (c.applicationCount || 0) + (c.copyCount || 0)
  const legend = flowLegend.value
  const selectedName = selectedFlow.value
  const selectedItem = selectedName == null ? undefined : legend.find(item => item.name === selectedName)
  const displayValue = selectedItem ? selectedItem.value : total
  const displayText = selectedItem ? selectedItem.name : '流程总数'
  const pieData = legend
      .filter(item => selectedItem == null || item.name === selectedItem.name)
      .map(item => ({ value: item.value, name: item.name, itemStyle: { color: item.color } }))
  const tokens = chartTokens()
  setTodoOption({
    tooltip: { trigger: 'item' },
    title: {
      text: String(displayValue),
      subtext: displayText,
      left: 'center',
      top: '32%',
      textStyle: { fontSize: 26, fontWeight: 700, color: tokens.primary },
      subtextStyle: { fontSize: 12, color: tokens.text }
    },
    series: [
      {
        name: '与我相关',
        type: 'pie',
        radius: ['56%', '76%'],
        center: ['50%', '46%'],
        avoidLabelOverlap: false,
        label: { show: false },
        itemStyle: { borderColor: tokens.split, borderWidth: 2 },
        data: pieData
      }
    ]
  })
}

function goTodo(): void {
  router.push('/home/flow/myTodo')
}

function goApply(): void {
  router.push('/home/flow/application')
}

/**
 * 打开收藏流程的申请抽屉
 * @param item 流程模板
 */
function handleOpenFavorite(item: FlowTemplateResult): void {
  const templateId = item.id
  if (templateId == null) {
    return
  }
  applyTemplateId.value = templateId
  applyVisible.value = true
}

function goModel(): void {
  router.push('/home/aichat')
}

function goAgent(): void {
  router.push('/home/agent')
}

function goWorkflow(): void {
  router.push('/home/workflow')
}

function goDms(): void {
  router.push('/home/dms')
}

// option 颜色是构建期读取的计算值，主题切换后需重建
function handleThemeChange(): void {
  nextTick(() => {
    renderTrend()
    renderDocTrend()
    renderTodoChart()
  })
}

onMounted(() => {
  loading.value = true
  window.addEventListener('app-theme-change', handleThemeChange)
  loadFixed().finally(() => {
    loading.value = false
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('app-theme-change', handleThemeChange)
})
</script>

<style scoped lang="scss">
.dashboard {
  display: flex;
  flex-direction: column;
  height: calc(100vh - $nav-height);
  overflow: hidden;
}

// 顶部渐变横幅，通铺到顶左右不留白
.dash-hero {
  position: relative;
  flex: none;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding: 22px 24px 24px;
  overflow: hidden;
  background: $app-hero-glow, $app-hero-grad;

  // 右侧装饰圆环
  &::after {
    content: "";
    position: absolute;
    right: -60px;
    top: -90px;
    width: 230px;
    height: 230px;
    border-radius: 50%;
    border: 30px solid $overlay-white-mid;
    pointer-events: none;
  }
}

html.dark .dash-hero {
  &::after {
    border-color: $overlay-white-faint;
  }
}

.dash-hero__left {
  position: relative;
  z-index: 1;
  min-width: 0;
}

.dash-hero__date {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  border-radius: 999px;
  background: $overlay-white-strong;
  font-size: 12.5px;
  font-weight: 600;
  color: $el-text-color-regular;

  .el-icon {
    font-size: 14px;
    color: $ds-brand;
  }
}

html.dark .dash-hero__date {
  background: $overlay-white-weak;
}

.dash-hero__title {
  margin-top: 10px;
  font-size: 24px;
  font-weight: 800;
  color: $el-text-color-primary;

  em {
    font-style: normal;
    background: $ds-grad;
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
  }
}

.dash-hero__sub {
  margin-top: 6px;
  font-size: 13px;
  color: $el-text-color-regular;

  b {
    color: $app-hero-accent;
    font-weight: 800;
    margin: 0 1px;
  }
}

.dash-hero__right {
  position: relative;
  z-index: 1;
  flex: none;
  display: flex;
  align-items: center;
  gap: 12px;
}

.dash-hero__ai {
  height: 36px;
  padding: 0 18px;
  border: none;
  border-radius: 10px;
  font-weight: 700;
  color: $color-text-white;
  background: $ds-grad;
  box-shadow: $ds-glow;
  display: inline-flex;
  align-items: center;
  gap: 6px;

  &:hover {
    color: $color-text-white;
    opacity: 0.92;
  }
}

// 主体
.dash-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
  padding: $spacing-md 16px 16px;
}

.dash-kpi {
  flex: none;
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: $spacing-sm;
}

.kpi-clickable {
  cursor: pointer;
}

.dash-row {
  flex: none;
  display: grid;
  gap: $spacing-md;
  align-items: stretch;
}

.dash-row--chart {
  grid-template-columns: 1.7fr 1fr;
}

.dash-row--upload {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.upload-trend-panel {
  grid-column: span 2;
}

.dash-row--bottom {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

// 面板
.panel {
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: 320px;
  overflow: hidden;
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;

  &__head {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: $spacing-sm;
    border-bottom: 1px solid $border-color-light;
  }

  &__title {
    display: flex;
    align-items: center;
    gap: $spacing-sm;
    font-size: 15px;
    font-weight: 600;
    color: $color-text-primary;
  }

  &__icon {
    flex: none;
    width: 26px;
    height: 26px;
    display: grid;
    place-items: center;
    border-radius: 8px;

    .el-icon {
      font-size: 14px;
    }

    &--blue {
      color: $ds-brand;
      background: $app-primary-light;
    }
  }

  &__empty {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: center;
    min-height: 0;
  }
}

.trend-legend {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: $color-text-secondary;

  &__item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 0;
    border: none;
    background: none;
    font: inherit;
    color: inherit;
    cursor: pointer;
    opacity: 0.45;
    transition: opacity $transition-fast;

    &.is-active {
      opacity: 1;
    }
  }

  .trend-legend__dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
  }

  .trend-legend__line {
    width: 14px;
    height: 0;
    border-top: 2px dashed;
    border-radius: 1px;
  }
}

.range-select {
  width: 104px;
  flex: none;
}

.trend-chart {
  flex: 1;
  min-height: 0;
  width: 100%;
}

.doc-trend-chart {
  flex: 1;
  min-height: 0;
  width: 100%;
}

// 与我相关环形图与自定义图例
.flow-wrap {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.todo-chart {
  flex: 1;
  min-width: 0;
  height: 100%;
}

.flow-legend {
  flex: none;
  width: 150px;
  display: flex;
  flex-direction: column;
  gap: 14px;

  &__row {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 0;
    border: none;
    background: none;
    font: inherit;
    color: inherit;
    text-align: left;
    cursor: pointer;
    opacity: 0.45;
    transition: opacity $transition-fast;

    &.is-active,
    &:hover {
      opacity: 1;
    }

    i {
      flex: none;
      width: 9px;
      height: 9px;
      border-radius: 50%;
    }

    .flow-legend__name {
      flex: none;
      font-size: 12.5px;
      color: $color-text-secondary;
      white-space: nowrap;
    }

    b {
      margin-left: 2px;
      font-size: 14px;
      font-weight: 700;
      color: $el-text-color-primary;
      font-variant-numeric: tabular-nums;
    }
  }
}

// 收藏的流程
.favorite-grid {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-top: $spacing-sm;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  align-content: start;
}

.favorite-card {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  padding: 10px 12px;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-sm;
  background-color: $app-bg-sub;
  text-align: left;
  cursor: pointer;
  transition: $transition-fast;

  &:hover {
    border-color: $ds-brand;
    background-color: $app-primary-soft;
  }

  &__icon {
    flex: none;
    width: 28px;
    height: 28px;
    display: grid;
    place-items: center;
    border-radius: 8px;
    color: $ds-brand;
    background: $app-primary-soft;

    .el-icon {
      font-size: 16px;
    }
  }

  &__main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }

  &__name-row {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  &__name {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 12.5px;
    font-weight: 600;
    color: $color-text-primary;
  }

  &__type {
    flex: none;
    padding: 1px 6px;
    border-radius: 999px;
    font-size: 10.5px;
    font-weight: 500;
    color: $ds-brand;
    background: $app-primary-soft;
    white-space: nowrap;
  }

  &__desc {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 11.5px;
    color: $color-text-placeholder;
  }
}

// 我的待办
.todo-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-top: $spacing-sm;
  display: flex;
  flex-direction: column;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  height: 44px;
  padding: 0 $spacing-sm;
  border-radius: $border-radius-sm;
  cursor: pointer;
  transition: background-color $transition-normal;

  &:hover {
    background-color: $color-primary-light;
  }

  &__icon {
    flex: none;
    width: 26px;
    height: 26px;
    display: grid;
    place-items: center;
    border-radius: 8px;
    color: $ds-brand;
    background: $app-primary-soft;

    .el-icon {
      font-size: 13px;
    }
  }

  &__name {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 13px;
    color: $color-text-primary;
  }

  &__tag {
    flex: none;
    font-size: 11px;
  }

  &__time {
    flex: none;
    font-size: 11.5px;
    color: $color-text-placeholder;
    font-variant-numeric: tabular-nums;
  }
}

// 我关注的文档
.follow-doc-list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: $spacing-xs;
  min-height: 0;
  overflow-y: auto;
  padding-top: $spacing-sm;
}

.follow-doc-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  min-width: 0;
  padding: $spacing-sm;
  cursor: pointer;
  border-radius: $border-radius-sm;
  transition: background-color $transition-normal;

  &:hover {
    background-color: $color-primary-light;
  }

  &__name {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-size: 13px;
    color: $color-text-primary;
  }

  &__cancel {
    flex: none;
    padding: 0;
  }

  &__version {
    flex: none;
  }

  &__time {
    flex: none;
    font-size: 11.5px;
    color: $color-text-placeholder;
    font-variant-numeric: tabular-nums;
  }
}
</style>
