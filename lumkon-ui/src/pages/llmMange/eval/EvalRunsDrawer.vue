<template>
  <el-drawer
      v-model="visible"
      :title="drawerTitle"
      direction="ltr"
      size="70%"
      :close-on-click-modal="false"
      destroy-on-close
      @closed="handleClosed"
  >
    <div class="runs-body">
      <div class="runs-toolbar">
        <el-button
            v-hasPermi="['kb:eval:run']"
            type="primary"
            size="small"
            :loading="runLoading"
            @click="handleRunEval"
        >
          <el-icon><VideoPlay /></el-icon>发起评估
        </el-button>
        <el-button
            size="small"
            :disabled="selectedRuns.length !== 2"
            @click="handleCompare"
        >
          <el-icon><Switch /></el-icon>对比所选运行
        </el-button>
      </div>
      <div class="runs-table-wrap">
        <el-table
            ref="runTableRef"
            :data="runList"
            size="small"
            height="100%"
            v-loading="loading"
            @selection-change="handleSelectionChange"
        >
          <el-table-column
              type="selection"
              width="40"
              :selectable="canSelectRun"
          />
          <el-table-column
              label="状态"
              width="90"
              align="center"
          >
            <template #default="{ row }">
              <el-tag
                  :type="statusTagType(row.status)"
                  size="small"
              >{{ row.statusName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column
              label="命中率"
              width="90"
              align="center"
          >
            <template #default="{ row }">{{ formatPercent(row.hitRate) }}</template>
          </el-table-column>
          <el-table-column
              label="MRR"
              width="90"
              align="center"
          >
            <template #default="{ row }">{{ formatMrr(row.mrr) }}</template>
          </el-table-column>
          <el-table-column
              label="命中/题数"
              width="90"
              align="center"
          >
            <template #default="{ row }">{{ row.hitCount }}/{{ row.totalCount }}</template>
          </el-table-column>
          <el-table-column
              label="配置快照"
              min-width="150"
              show-overflow-tooltip
          >
            <template #default="{ row }">TopK {{ row.topK }} · 相似度 {{ row.minSimilarity }}</template>
          </el-table-column>
          <el-table-column
              prop="createdByName"
              label="触发人"
              width="110"
              show-overflow-tooltip
          />
          <el-table-column
              label="耗时"
              width="90"
              align="center"
          >
            <template #default="{ row }">{{ formatDuration(row.durationMs) }}</template>
          </el-table-column>
          <el-table-column
              prop="createdDt"
              label="运行时间"
              width="170"
          />
          <el-table-column
              label="操作"
              width="70"
              fixed="right"
          >
            <template #default="{ row }">
              <el-button
                  v-hasPermi="['kb:eval:query']"
                  link
                  type="primary"
                  size="small"
                  :disabled="row.status === 1"
                  @click="handleOpenDetail(row)"
              >详情</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <el-empty
                description="暂无运行记录"
                :image-size="100"
            />
          </template>
        </el-table>
      </div>
      <div class="runs-pagination">
        <el-pagination
            :current-page="query.pageNo"
            :page-size="query.pageSize"
            :background="true"
            layout="total, prev, pager, next"
            :total="total"
            @current-change="handleCurrentChange"
        />
      </div>
    </div>
    <!-- 运行详情对话框 -->
    <el-dialog
        v-model="detailVisible"
        :title="detailTitle"
        width="75%"
        top="6vh"
        destroy-on-close
    >
      <div v-loading="detailLoading">
        <el-descriptions
            :column="3"
            border
            size="small"
        >
          <el-descriptions-item label="状态">{{ detailRun.statusName }}</el-descriptions-item>
          <el-descriptions-item label="命中率">{{ formatPercent(detailRun.hitRate) }}</el-descriptions-item>
          <el-descriptions-item label="MRR">{{ formatMrr(detailRun.mrr) }}</el-descriptions-item>
          <el-descriptions-item label="命中/题数">{{ detailRun.hitCount }}/{{ detailRun.totalCount }}</el-descriptions-item>
          <el-descriptions-item label="耗时">{{ formatDuration(detailRun.durationMs) }}</el-descriptions-item>
          <el-descriptions-item label="触发人">{{ detailRun.createdByName }}</el-descriptions-item>
          <el-descriptions-item label="TopK">{{ detailRun.topK }}</el-descriptions-item>
          <el-descriptions-item label="最小相似度">{{ detailRun.minSimilarity }}</el-descriptions-item>
          <el-descriptions-item label="运行时间">{{ detailRun.createdDt }}</el-descriptions-item>
          <el-descriptions-item label="向量模型">{{ detailRun.vectorModelName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="排序模型">{{ detailRun.rerankModelName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="知识库">{{ detailRun.kbId }}</el-descriptions-item>
          <el-descriptions-item
              v-if="detailRun.errorMsg"
              label="错误信息"
              :span="3"
          >{{ detailRun.errorMsg }}</el-descriptions-item>
        </el-descriptions>
        <div class="detail-toolbar">
          <el-button
              type="primary"
              size="small"
              @click="handleExportCsv"
          >
            <el-icon><Download /></el-icon>导出报告
          </el-button>
        </div>
        <el-table
            :data="detailRun.items || []"
            size="small"
            max-height="420"
        >
          <el-table-column
              prop="question"
              label="问题"
              min-width="180"
              show-overflow-tooltip
          />
          <el-table-column
              label="期望文档"
              min-width="150"
              show-overflow-tooltip
          >
            <template #default="{ row }">{{ joinNames(row.expectDocNames) }}</template>
          </el-table-column>
          <el-table-column
              label="召回文档排名"
              min-width="180"
              show-overflow-tooltip
          >
            <template #default="{ row }">{{ joinNames(row.retrievedDocNames) }}</template>
          </el-table-column>
          <el-table-column
              label="首命中排名"
              width="90"
              align="center"
          >
            <template #default="{ row }">{{ row.firstHitRank ?? '-' }}</template>
          </el-table-column>
          <el-table-column
              label="命中"
              width="70"
              align="center"
          >
            <template #default="{ row }">
              <el-tag
                  :type="row.hit === 1 ? 'success' : 'info'"
                  size="small"
              >{{ row.hit === 1 ? '命中' : '未中' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column
              label="RR"
              width="80"
              align="center"
          >
            <template #default="{ row }">{{ formatMrr(row.rr) }}</template>
          </el-table-column>
          <el-table-column
              prop="errorMsg"
              label="错误信息"
              min-width="120"
              show-overflow-tooltip
          />
        </el-table>
      </div>
    </el-dialog>
    <!-- 运行对比对话框 -->
    <el-dialog
        v-model="compareVisible"
        :title="compareTitle"
        width="75%"
        top="6vh"
        destroy-on-close
    >
      <div v-loading="compareLoading">
        <el-table
            :data="compareMetricRows"
            size="small"
        >
          <el-table-column
              prop="name"
              label="指标"
              width="120"
          />
          <el-table-column
              prop="base"
              label="基准运行"
              min-width="120"
          />
          <el-table-column
              prop="current"
              label="当前运行"
              min-width="120"
          />
          <el-table-column
              prop="delta"
              label="变化"
              min-width="120"
          />
        </el-table>
        <div class="compare-subtitle">逐题变化</div>
        <el-table
            :data="compareItemRows"
            size="small"
            max-height="380"
        >
          <el-table-column
              prop="question"
              label="问题"
              min-width="200"
              show-overflow-tooltip
          />
          <el-table-column
              prop="baseHit"
              label="基准命中"
              width="90"
              align="center"
          />
          <el-table-column
              prop="currentHit"
              label="当前命中"
              width="90"
              align="center"
          />
          <el-table-column
              prop="baseRank"
              label="基准排名"
              width="90"
              align="center"
          />
          <el-table-column
              prop="currentRank"
              label="当前排名"
              width="90"
              align="center"
          />
          <el-table-column
              prop="change"
              label="变化"
              min-width="130"
          />
        </el-table>
      </div>
    </el-dialog>
  </el-drawer>
</template>

<script setup lang="ts">
import { ref, computed, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import type { TableInstance } from 'element-plus'
import { VideoPlay, Switch, Download } from '@element-plus/icons-vue'
import {
  pageEvalRunListAPI,
  queryEvalRunDetailAPI,
  runEvalAPI,
  type EvalRunQuery,
  type KbEvalRunItemRow,
  type KbEvalRunRow,
  type KbEvalSetRow
} from '@/api/kb/eval'
import { isOk } from '@/types/api'

interface CompareMetricRow {
  /**
   * 指标名称
   */
  name: string;

  /**
   * 基准运行值
   */
  base: string | number;

  /**
   * 当前运行值
   */
  current: string | number;

  /**
   * 差值文本
   */
  delta: string;
}

interface CompareItemRow {
  /**
   * 问题文本
   */
  question: string;

  /**
   * 基准命中情况
   */
  baseHit: string;

  /**
   * 当前命中情况
   */
  currentHit: string;

  /**
   * 基准首命中排名
   */
  baseRank: number | string;

  /**
   * 当前首命中排名
   */
  currentRank: number | string;

  /**
   * 变化说明
   */
  change: string;
}

const visible = ref<boolean>(false)
const loading = ref<boolean>(false)
const runLoading = ref<boolean>(false)
const setId = ref<number | null>(null)
const setName = ref<string>('')
const runList = ref<KbEvalRunRow[]>([])
const total = ref<number>(0)
const query = ref<EvalRunQuery>({
  pageNo: 1,
  pageSize: 15,
})
const runTableRef = ref<TableInstance | null>(null)
const selectedRuns = ref<KbEvalRunRow[]>([])

const detailVisible = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detailRun = ref<KbEvalRunRow>({})

const compareVisible = ref<boolean>(false)
const compareLoading = ref<boolean>(false)
const compareBaseId = ref<number | undefined>(undefined)
const compareCurId = ref<number | undefined>(undefined)
const compareMetricRows = ref<CompareMetricRow[]>([])
const compareItemRows = ref<CompareItemRow[]>([])

let pollTimer: ReturnType<typeof setTimeout> | null = null

const drawerTitle = computed<string>(() => `运行记录 - ${setName.value}`)
const detailTitle = computed<string>(() => `运行详情 - ${detailRun.value.id || ''}`)
const compareTitle = computed<string>(() => `运行对比 - 基准 ${compareBaseId.value} → 当前 ${compareCurId.value}`)

/**
 * 打开运行记录抽屉
 * @param setRow 评测集行数据
 */
function open(setRow: KbEvalSetRow): void {
  setId.value = setRow.id ?? null
  setName.value = setRow.name ?? ''
  query.value.pageNo = 1
  selectedRuns.value = []
  visible.value = true
  loadRunList()
}

/**
 * 分页查询运行列表，存在运行中记录时 3 秒后自动刷新
 */
function loadRunList(): void {
  loading.value = true
  pageEvalRunListAPI({
    setId: setId.value ?? undefined,
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
  }).then(res => {
    if (!isOk(res)) return
    runList.value = res.data.rows || []
    total.value = res.data.total || 0
  }).finally(() => {
    loading.value = false
    schedulePoll()
  })
}

/**
 * 存在运行中记录时安排下一轮轮询
 */
function schedulePoll(): void {
  clearPoll()
  if (!visible.value) return
  const hasRunning = runList.value.some(row => row.status === 1)
  if (hasRunning) {
    pollTimer = setTimeout(() => {
      loadRunList()
    }, 3000)
  }
}

/**
 * 停止轮询
 */
function clearPoll(): void {
  if (pollTimer) {
    clearTimeout(pollTimer)
    pollTimer = null
  }
}

/**
 * 抽屉关闭后停表并清空勾选
 */
function handleClosed(): void {
  clearPoll()
  selectedRuns.value = []
}

onBeforeUnmount(() => {
  clearPoll()
})

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  loadRunList()
}

/**
 * 发起评估并回到第一页观察进度
 */
function handleRunEval(): void {
  runLoading.value = true
  runEvalAPI({ setId: setId.value ?? undefined }).then(res => {
    if (!isOk(res)) return
    ElMessage.success('评估已发起')
    query.value.pageNo = 1
    loadRunList()
  }).finally(() => {
    runLoading.value = false
  })
}

/**
 * 仅成功的运行可参与对比
 * @param row 运行行数据
 * @returns 是否可选
 */
function canSelectRun(row: KbEvalRunRow): boolean {
  return row.status === 2
}

/**
 * 勾选变化，超过两条时移除最早勾选的一条
 * @param rows 已勾选行
 */
function handleSelectionChange(rows: KbEvalRunRow[]): void {
  if (rows.length > 2) {
    const removed = rows[0]
    if (removed) {
      runTableRef.value?.toggleRowSelection(removed, false)
    }
    return
  }
  selectedRuns.value = rows
}

/**
 * 打开运行详情
 * @param row 运行行数据
 */
function handleOpenDetail(row: KbEvalRunRow): void {
  detailRun.value = {}
  detailVisible.value = true
  detailLoading.value = true
  queryEvalRunDetailAPI({ id: row.id }).then(res => {
    if (!isOk(res) || !res.data) return
    detailRun.value = res.data
  }).finally(() => {
    detailLoading.value = false
  })
}

/**
 * 对比两次运行，以创建较早的为基准
 */
function handleCompare(): void {
  const sorted = [...selectedRuns.value].sort((a, b) => (a.id || 0) - (b.id || 0))
  const baseRun = sorted[0]
  const curRun = sorted[1]
  if (!baseRun || !curRun) return
  compareBaseId.value = baseRun.id
  compareCurId.value = curRun.id
  compareMetricRows.value = []
  compareItemRows.value = []
  compareVisible.value = true
  compareLoading.value = true
  const basePromise = queryEvalRunDetailAPI({ id: baseRun.id })
  const curPromise = queryEvalRunDetailAPI({ id: curRun.id })
  Promise.all([basePromise, curPromise]).then(([baseRes, curRes]) => {
    if (!baseRes || baseRes.code !== 200 || !curRes || curRes.code !== 200) return
    const baseDetail: KbEvalRunRow = baseRes.data || {}
    const curDetail: KbEvalRunRow = curRes.data || {}
    compareMetricRows.value = buildMetricRows(baseDetail, curDetail)
    compareItemRows.value = buildItemRows(baseDetail.items || [], curDetail.items || [])
  }).finally(() => {
    compareLoading.value = false
  })
}

/**
 * 构造指标对比行
 * @param baseDetail 基准运行详情
 * @param curDetail 当前运行详情
 * @returns 指标对比行
 */
function buildMetricRows(baseDetail: KbEvalRunRow, curDetail: KbEvalRunRow): CompareMetricRow[] {
  const rows: CompareMetricRow[] = []
  rows.push({
    name: '命中率',
    base: formatPercent(baseDetail.hitRate),
    current: formatPercent(curDetail.hitRate),
    delta: formatRateDelta(baseDetail.hitRate, curDetail.hitRate),
  })
  rows.push({
    name: 'MRR',
    base: formatMrr(baseDetail.mrr),
    current: formatMrr(curDetail.mrr),
    delta: formatMrrDelta(baseDetail.mrr, curDetail.mrr),
  })
  rows.push({
    name: '命中题数',
    base: baseDetail.hitCount ?? '-',
    current: curDetail.hitCount ?? '-',
    delta: formatCountDelta(baseDetail.hitCount, curDetail.hitCount),
  })
  return rows
}

/**
 * 构造逐题对比行，按问题文本对齐两次运行
 * @param baseItems 基准运行明细
 * @param curItems 当前运行明细
 * @returns 逐题对比行
 */
function buildItemRows(baseItems: KbEvalRunItemRow[], curItems: KbEvalRunItemRow[]): CompareItemRow[] {
  const baseMap = new Map<string, KbEvalRunItemRow>()
  baseItems.forEach(item => {
    baseMap.set(item.question ?? '', item)
  })
  const rows: CompareItemRow[] = []
  const curQuestions = new Set<string>()
  curItems.forEach(item => {
    curQuestions.add(item.question ?? '')
    const baseItem = baseMap.get(item.question ?? '')
    rows.push(buildItemRow(item.question ?? '', baseItem ?? null, item))
  })
  baseItems.forEach(item => {
    if (!curQuestions.has(item.question ?? '')) {
      rows.push(buildItemRow(item.question ?? '', item, null))
    }
  })
  return rows
}

/**
 * 构造单题对比行
 * @param question 问题
 * @param baseItem 基准明细
 * @param curItem 当前明细
 * @returns 单题对比行
 */
function buildItemRow(question: string, baseItem: KbEvalRunItemRow | null, curItem: KbEvalRunItemRow | null): CompareItemRow {
  const baseHit = baseItem ? (baseItem.hit === 1 ? '命中' : '未中') : '不存在'
  const currentHit = curItem ? (curItem.hit === 1 ? '命中' : '未中') : '不存在'
  const baseRank = baseItem && baseItem.firstHitRank != null ? baseItem.firstHitRank : '-'
  const currentRank = curItem && curItem.firstHitRank != null ? curItem.firstHitRank : '-'
  let change = '持平'
  if (!baseItem) {
    change = '新增题目'
  } else if (!curItem) {
    change = '题目已删除'
  } else if (baseItem.hit !== 1 && curItem.hit === 1) {
    change = '新命中'
  } else if (baseItem.hit === 1 && curItem.hit !== 1) {
    change = '丢失命中'
  } else if (baseItem.hit === 1 && curItem.hit === 1) {
    const diff = (baseItem.firstHitRank ?? 0) - (curItem.firstHitRank ?? 0)
    if (diff > 0) {
      change = `排名上升 ${diff} 位`
    } else if (diff < 0) {
      change = `排名下降 ${-diff} 位`
    }
  } else {
    change = '均未命中'
  }
  return { question, baseHit, currentHit, baseRank, currentRank, change }
}

/**
 * 导出运行报告 CSV
 */
function handleExportCsv(): void {
  const run = detailRun.value
  const lines: (string | number | undefined | null)[][] = []
  lines.push(['评测集', setName.value])
  lines.push(['运行id', run.id])
  lines.push(['状态', run.statusName])
  lines.push(['命中率', formatPercent(run.hitRate)])
  lines.push(['MRR', formatMrr(run.mrr)])
  lines.push(['命中题数', `${run.hitCount}/${run.totalCount}`])
  lines.push(['TopK', run.topK])
  lines.push(['最小相似度', run.minSimilarity])
  lines.push(['向量模型', run.vectorModelName || '-'])
  lines.push(['排序模型', run.rerankModelName || '-'])
  lines.push([])
  lines.push(['问题', '期望文档', '召回文档排名', '首命中排名', '命中', 'RR', '错误信息'])
  const items = run.items || []
  items.forEach(item => {
    lines.push([
      item.question,
      joinNames(item.expectDocNames),
      joinNames(item.retrievedDocNames),
      item.firstHitRank ?? '-',
      item.hit === 1 ? '命中' : '未中',
      formatMrr(item.rr),
      item.errorMsg || '',
    ])
  })
  const csvRows = lines.map(line => line.map(field => escapeCsvField(field)).join(','))
  // BOM 头保证 Excel 打开中文不乱码
  const content = String.fromCharCode(0xFEFF) + csvRows.join('\r\n')
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `检索评估报告_${run.id}.csv`
  link.click()
  URL.revokeObjectURL(url)
}

/**
 * CSV 字段转义，含逗号引号换行时双引号包裹
 * @param field 字段值
 * @returns 转义文本
 */
function escapeCsvField(field: string | number | undefined | null): string {
  const text = field == null ? '' : String(field)
  if (text.includes(',') || text.includes('"') || text.includes('\n')) {
    return '"' + text.replace(/"/g, '""') + '"'
  }
  return text
}

/**
 * 命中率百分比展示
 * @param value 命中率
 * @returns 百分比文本
 */
function formatPercent(value: number | undefined): string {
  if (value == null) return '-'
  return (value * 100).toFixed(2) + '%'
}

/**
 * MRR 与 RR 展示，保留四位小数
 * @param value 数值
 * @returns 数值文本
 */
function formatMrr(value: number | undefined): string {
  if (value == null) return '-'
  return value.toFixed(4)
}

/**
 * 耗时展示
 * @param ms 毫秒
 * @returns 耗时文本
 */
function formatDuration(ms: number | undefined): string {
  if (ms == null) return '-'
  if (ms < 1000) return ms + 'ms'
  return (ms / 1000).toFixed(1) + 's'
}

/**
 * 命中率差值，百分点展示
 * @param base 基准命中率
 * @param current 当前命中率
 * @returns 差值文本
 */
function formatRateDelta(base: number | undefined, current: number | undefined): string {
  if (base == null || current == null) return '-'
  const delta = ((current - base) * 100).toFixed(2)
  return formatSigned(delta, ' pp')
}

/**
 * MRR 差值
 * @param base 基准 MRR
 * @param current 当前 MRR
 * @returns 差值文本
 */
function formatMrrDelta(base: number | undefined, current: number | undefined): string {
  if (base == null || current == null) return '-'
  const delta = (current - base).toFixed(4)
  return formatSigned(delta, '')
}

/**
 * 命中题数差值
 * @param base 基准命中题数
 * @param current 当前命中题数
 * @returns 差值文本
 */
function formatCountDelta(base: number | undefined, current: number | undefined): string {
  if (base == null || current == null) return '-'
  return formatSigned(current - base, ' 题')
}

/**
 * 带符号差值展示
 * @param value 差值
 * @param suffix 单位后缀
 * @returns 差值文本
 */
function formatSigned(value: number | string, suffix: string): string {
  const num = Number(value)
  if (num > 0) return '+' + value + suffix
  return String(value) + suffix
}

/**
 * el-tag 可取的颜色类型
 */
type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

/**
 * 状态标签颜色
 * @param status 状态值
 * @returns 标签类型
 */
function statusTagType(status: number | undefined): TagType {
  if (status === 1) return 'warning'
  if (status === 2) return 'success'
  if (status === 3) return 'danger'
  return 'info'
}

/**
 * 文档名列表拼接展示
 * @param names 名称列表
 * @returns 拼接文本
 */
function joinNames(names: string[] | undefined): string {
  if (!names || !names.length) return '-'
  return names.join('、')
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.runs-body {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.runs-toolbar {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  margin-bottom: $spacing-md;
  flex-shrink: 0;
}

.runs-table-wrap {
  flex: 1;
  min-height: 0;
}

.runs-pagination {
  margin-top: $spacing-md;
  flex-shrink: 0;
}

.detail-toolbar {
  display: flex;
  justify-content: flex-end;
  margin: $spacing-md 0;
}

.compare-subtitle {
  margin: $spacing-md 0 $spacing-sm;
  font-size: 14px;
  font-weight: 600;
  color: $color-text-primary;
}
</style>