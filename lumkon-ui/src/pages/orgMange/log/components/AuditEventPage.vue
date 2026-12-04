<template>
  <div class="app-container">
    <el-card class="query-filter">
      <el-form
          :model="filters"
          label-width="auto"
      >
        <el-row :gutter="16">
          <el-col
              :xs="24"
              :sm="12"
              :md="8"
          >
            <el-form-item label="时间范围">
              <el-date-picker
                v-model="timeRange"
                type="datetimerange"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                range-separator="至"
              />
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="事件动作">
              <el-select
                  v-model="filters.action"
                  clearable
                  filterable
                  placeholder="全部动作"
              >
                <el-option
                    v-for="item in actionOptions"
                    :key="item.action"
                    :label="item.actionName"
                    :value="item.action"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="结果">
              <el-select
                  v-model="filters.result"
                  clearable
                  placeholder="全部结果"
              >
                <el-option
                    label="成功"
                    :value="1"
                />
                <el-option
                    label="失败"
                    :value="2"
                />
                <el-option
                    label="已拒绝"
                    :value="3"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="操作者">
              <select-user
                  v-model="filters.actorId"
                  placeholder="选择操作者"
                  style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="使用平台">
              <el-select
                  v-model="filters.loginPlatform"
                  clearable
                  placeholder="全部平台"
              >
                <el-option
                    v-for="item in platformOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="来源IP">
              <el-input
                  v-model="filters.sourceIp"
                  clearable
                  placeholder="输入来源IP"
              />
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="来源地区">
              <el-input
                  v-model="filters.ipRegion"
                  clearable
                  placeholder="输入地区关键词"
              />
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="4"
          >
            <el-form-item label="链路标识">
              <el-input
                  v-model="filters.traceId"
                  clearable
                  placeholder="输入traceId"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
    <!--操作按钮-->
    <div class="query-actions">
      <el-button
          v-if="isAuth"
          @click="onlineVisible = true">
        <el-icon><User /></el-icon>在线会话
      </el-button>
      <div class="query-actions-right">
        <el-button
            type="warning"
            @click="resetFilters"
        >
          <el-icon><Refresh /></el-icon>重置
        </el-button>
        <el-button
            type="info"
            @click="search"
        >
          <el-icon><Search /></el-icon>查询
        </el-button>
      </div>
    </div>
    <el-table
        v-loading="loading"
        :data="records"
        row-key="eventId"
        highlight-current-row
        height="calc(100vh - 294px)"
    >
      <el-table-column
          label="发生时间"
          width="180"
          align="center"
          fixed="left"
      >
        <template #default="scope">{{ formatDate(scope.row.eventTime) }}</template>
      </el-table-column>
      <el-table-column
          label="操作者"
          min-width="150"
          align="center"
      >
        <template #default="scope">{{ scope.row.actorName || '系统' }}</template>
      </el-table-column>
      <el-table-column
          label="使用平台"
          width="130"
          align="center"
      >
        <template #default="scope">{{ scope.row.loginPlatformName || '未记录' }}</template>
      </el-table-column>
      <el-table-column
          prop="actionName"
          label="事件"
          min-width="180"
          align="center"
      />
      <el-table-column
          v-if="!isAuth"
          label="资源"
          min-width="150"
          align="center"
      >
        <template #default="scope">{{ formatObject(scope.row) }}</template>
      </el-table-column>
      <el-table-column
          v-if="!isAuth"
          prop="durationMs"
          label="耗时毫秒"
          width="110"
          align="center"
      />
      <el-table-column
          label="结果"
          width="100"
          align="center"
      >
        <template #default="scope">
          <el-tag :type="resultTagType(scope.row.result)">{{ scope.row.resultName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column
          prop="sourceIp"
          label="来源IP"
          width="140"
          align="center"
      />
      <el-table-column
          label="来源地区"
          min-width="160"
          align="center"
          show-overflow-tooltip
      >
        <template #default="scope">{{ scope.row.ipRegion || '未记录' }}</template>
      </el-table-column>
      <el-table-column
          label="链路标识"
          min-width="180"
          align="center"
          show-overflow-tooltip
      >
        <template #default="scope">{{ scope.row.traceId || '无' }}</template>
      </el-table-column>
      <el-table-column
          fixed="right"
          label="操作"
          width="90"
          align="center"
      >
        <template #default="scope"><el-button text type="primary" @click="openDetail(scope.row)">详情</el-button></template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="query.pageNo"
      v-model:page-size="query.pageSize"
      :total="total"
      :page-sizes="[30, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="loadEvents"
      @size-change="changeSize"
    />
    <audit-event-detail
        v-model="detailVisible"
        :event-data="detailData"
        :loading="detailLoading"
    />
    <online-session-drawer
        v-if="isAuth"
        v-model="onlineVisible"
    />
  </div>
</template>

<script setup lang="ts">
import {computed, onMounted, reactive, ref} from 'vue'
import {
  pageAuditEventListAPI, queryAuditActionListAPI, queryAuditEventDetailAPI,
  type AuditScope, type AuditEventRow, type AuditEventQuery, type AuditActionRow
} from '@/api/manage/audit/auditEvent'
import {formatDate} from '@/utils/dateUtil'
import { isOk } from '@/types/api'
import AuditEventDetail from '@/pages/orgMange/log/components/AuditEventDetail.vue'
import OnlineSessionDrawer from '@/pages/orgMange/log/components/OnlineSessionDrawer.vue'
import SelectUser from '@/components/SelectUser/index.vue'

/**
 * 动作候选行，action 编码恒有值供下拉取值
 */
interface AuditActionOption extends AuditActionRow {
  /**
   * 动作编码
   */
  action: string;
}

/**
 * 审计事件筛选条件，与查询参数子集对应
 */
interface AuditFilters {
  /**
   * 动作编码
   */
  action?: string;

  /**
   * 结果编码，1 成功，2 失败，3 已拒绝
   */
  result?: number;

  /**
   * 操作人id，操作视图专用
   */
  actorId?: number;

  /**
   * 使用平台编码
   */
  loginPlatform?: number;

  /**
   * 来源地区
   */
  ipRegion?: string;

  /**
   * 来源IP
   */
  sourceIp?: string;

  /**
   * 链路追踪id
   */
  traceId?: string;
}

const props = defineProps<{
  scope: AuditScope;
}>()
/**
 * 使用平台筛选项，与后端 LoginPlatformEnum 编码一致
 */
const platformOptions: { value: number; label: string }[] = [
  {value: 0, label: '未知终端'},
  {value: 1, label: 'PC浏览器端'},
  {value: 2, label: 'H5移动端'},
  {value: 3, label: 'PC客户端'},
  {value: 4, label: '企微PC端'},
  {value: 5, label: '企微移动端'},
  {value: 6, label: '微信小程序端'}
]
const isAuth = computed<boolean>(() => props.scope === 'AUTH')
const loading = ref<boolean>(false)
const records = ref<AuditEventRow[]>([])
const total = ref<number>(0)
const actionOptions = ref<AuditActionOption[]>([])
const query = reactive({pageNo: 1, pageSize: 30})
const timeRange = ref<[Date, Date]>(createTimeRange())
const filters = reactive(createEmptyFilters())
const detailVisible = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detailData = ref<AuditEventRow | null>(null)
const onlineVisible = ref<boolean>(false)

onMounted(() => {
  loadActions()
  loadEvents()
})

/**
 * 创建默认筛选项
 * @returns 筛选项
 */
function createEmptyFilters(): AuditFilters {
  return {action: undefined, result: undefined, actorId: undefined, loginPlatform: undefined, ipRegion: undefined, sourceIp: undefined, traceId: undefined}
}

/**
 * 创建默认七天时间范围
 * @returns 起止时间
 */
function createTimeRange(): [Date, Date] {
  const end = new Date()
  const start = new Date(end.getTime() - 7 * 24 * 60 * 60 * 1000)
  return [start, end]
}

/**
 * 查询事件动作目录
 */
async function loadActions(): Promise<void> {
  const res = await queryAuditActionListAPI(props.scope)
  // 动作目录编码由后端种子保证非空，断言收窄供下拉取值
  if (isOk(res)) actionOptions.value = res.data as AuditActionOption[]
}

/**
 * 分页查询审计事件
 */
async function loadEvents(): Promise<void> {
  loading.value = true
  try {
    const res = await pageAuditEventListAPI(props.scope, buildEventQuery())
    if (isOk(res)) {
      records.value = res.data.rows || []
      total.value = res.data.total
    }
  } finally {
    loading.value = false
  }
}

/**
 * 构造列表与导出共用的查询条件
 * @returns 查询条件
 */
function buildEventQuery(): AuditEventQuery {
  const eventQuery: AuditEventQuery = {
    pageNo: query.pageNo,
    pageSize: query.pageSize,
    startTime: timeRange.value[0].toISOString(),
    endTime: timeRange.value[1].toISOString(),
    action: filters.action,
    result: filters.result,
    loginPlatform: filters.loginPlatform,
    ipRegion: filters.ipRegion,
    sourceIp: filters.sourceIp,
    traceId: filters.traceId
  }
  if (isAuth.value) {
  } else {
    eventQuery.actorId = filters.actorId
  }
  return eventQuery
}

/**
 * 回到第一页执行筛选
 */
function search(): void {
  query.pageNo = 1
  loadEvents()
}

/**
 * 恢复默认筛选
 */
function resetFilters(): void {
  Object.assign(filters, createEmptyFilters())
  timeRange.value = createTimeRange()
  query.pageSize = 30
  search()
}

/**
 * 修改每页数量并回到第一页
 */
function changeSize(): void {
  query.pageNo = 1
  loadEvents()
}

/**
 * 查询事件详情
 * @param row 事件行
 */
async function openDetail(row: Partial<AuditEventRow>): Promise<void> {
  if (!row.eventId) {
    return
  }
  const eventId = row.eventId
  detailVisible.value = true
  detailLoading.value = true
  detailData.value = null
  try {
    const res = await queryAuditEventDetailAPI(props.scope, eventId)
    if (isOk(res)) detailData.value = res.data
  } finally {
    detailLoading.value = false
  }
}

/**
 * 转换结果标签类型
 * @param result 结果编码
 * @returns 标签类型
 */
function resultTagType(result?: number): 'success' | 'warning' | 'danger' {
  if (result === 1) return 'success'
  if (result === 3) return 'warning'
  return 'danger'
}

/**
 * 格式化资源展示，类型名称与对象id逗号分隔，均缺失时展示无
 * @param row 事件行
 * @returns 资源文本
 */
function formatObject(row: Partial<AuditEventRow>): string {
  const typeName = row.objectTypeName
  const objectId = row.objectId
  if (typeName && objectId != null) return `${typeName}（${objectId}）`
  if (typeName) return typeName
  if (objectId != null) return String(objectId)
  return '无'
}
</script>

<style scoped lang="scss">
.query-filter {
  margin-bottom: $spacing-sm;
}

.query-actions {
  display: flex;
  align-items: center;
  margin-bottom: $spacing-sm;
}

.query-actions-right {
  margin-left: auto;
}

:deep(.el-date-editor.el-input__wrapper) {
  width: 100%;
}
</style>
