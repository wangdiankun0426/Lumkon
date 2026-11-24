<template>
  <div class="app-container">
    <el-card class="audit-filter">
      <el-form :model="filters" label-width="auto">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="8">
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
          <el-col :xs="24" :sm="12" :md="4">
            <el-form-item label="事件动作">
              <el-select v-model="filters.action" clearable filterable placeholder="全部动作">
                <el-option v-for="item in actionOptions" :key="item.action" :label="item.actionName" :value="item.action" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="4">
            <el-form-item label="结果">
              <el-select v-model="filters.result" clearable placeholder="全部结果">
                <el-option label="成功" value="SUCCESS" />
                <el-option label="失败" value="FAILURE" />
                <el-option label="已拒绝" value="DENIED" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="isAuth" :xs="24" :sm="12" :md="4">
            <el-form-item label="尝试账号">
              <el-input v-model="filters.attemptAccount" clearable placeholder="输入脱敏账号" />
            </el-form-item>
          </el-col>
          <el-col v-else :xs="24" :sm="12" :md="4">
            <el-form-item label="操作者">
              <select-user v-model="filters.actorId" placeholder="选择操作者" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="4">
            <el-form-item label="来源IP">
              <el-input v-model="filters.sourceIp" clearable placeholder="输入来源IP" />
            </el-form-item>
          </el-col>
          <el-col v-if="!isAuth" :xs="24" :sm="12" :md="4">
            <el-form-item label="资源">
              <el-input v-model="filters.resourceName" clearable placeholder="输入资源名称" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="4">
            <el-form-item label="链路标识">
              <el-input v-model="filters.traceId" clearable placeholder="输入traceId" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
    <!--操作按钮-->
    <div class="audit-actions">
      <el-button v-if="isAuth" @click="onlineVisible = true"><el-icon><User /></el-icon>在线会话</el-button>
      <el-button v-hasPermi="[exportPermission]" @click="openExport"><el-icon><Download /></el-icon>导出</el-button>
      <el-button type="warning" class="audit-actions-right" @click="resetFilters"><el-icon><Refresh /></el-icon>重置</el-button>
      <el-button type="info" class="audit-actions-right" @click="search"><el-icon><Search /></el-icon>查询</el-button>
    </div>
    <el-table v-loading="loading" :data="records" row-key="eventId" highlight-current-row height="calc(100vh - 294px)">
      <el-table-column label="发生时间" width="180" fixed="left">
        <template #default="scope">{{ formatDate(scope.row.eventTime) }}</template>
      </el-table-column>
      <el-table-column label="操作者" min-width="150">
        <template #default="scope">{{ scope.row.actorName || scope.row.attemptAccount || '未认证主体' }}</template>
      </el-table-column>
      <el-table-column prop="actionName" label="事件" min-width="180" />
      <el-table-column v-if="!isAuth" label="资源" min-width="150">
        <template #default="scope">{{ scope.row.resourceName || scope.row.resourceId || '无' }}</template>
      </el-table-column>
      <el-table-column v-if="!isAuth" prop="durationMs" label="耗时毫秒" width="110" align="right" />
      <el-table-column label="结果" width="100" align="center">
        <template #default="scope">
          <el-tag :type="resultTagType(scope.row.result)">{{ scope.row.resultName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sourceIp" label="来源IP" width="140" />
      <el-table-column fixed="right" label="操作" width="90" align="center">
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
    <audit-event-detail v-model="detailVisible" :event-data="detailData" :loading="detailLoading" />
    <online-session-drawer v-if="isAuth" v-model="onlineVisible" />
    <audit-export-drawer v-model="exportVisible" :scope="scope" :filter-query="exportFilterQuery" />
  </div>
</template>

<script setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {pageAuditEventListAPI, queryAuditActionListAPI, queryAuditEventDetailAPI} from '@/api/manage/audit/auditEvent.js'
import {formatDate} from '@/utils/dateUtil.js'
import AuditEventDetail from '@/pages/orgMange/log/components/AuditEventDetail.vue'
import OnlineSessionDrawer from '@/pages/orgMange/log/components/OnlineSessionDrawer.vue'
import AuditExportDrawer from '@/pages/orgMange/log/components/AuditExportDrawer.vue'
import SelectUser from '@/components/SelectUser/index.vue'

const props = defineProps({
  scope: {type: String, required: true}
})
const isAuth = computed(() => props.scope === 'AUTH')
const exportPermission = computed(() => isAuth.value ? 'audit:auth:export' : 'audit:operate:export')
const loading = ref(false)
const records = ref([])
const total = ref(0)
const actionOptions = ref([])
const query = reactive({pageNo: 1, pageSize: 30})
const timeRange = ref(createTimeRange())
const filters = reactive(createEmptyFilters())
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailData = ref(null)
const onlineVisible = ref(false)
const exportVisible = ref(false)
const exportFilterQuery = ref({})

onMounted(() => {
  loadActions()
  loadEvents()
})

/**
 * 创建默认筛选项
 * @returns {object} 筛选项
 */
function createEmptyFilters() {
  return {action: undefined, result: undefined, attemptAccount: undefined, actorId: undefined, sourceIp: undefined, resourceName: undefined, traceId: undefined}
}

/**
 * 创建默认七天时间范围
 * @returns {Date[]} 时间范围
 */
function createTimeRange() {
  const end = new Date()
  const start = new Date(end.getTime() - 7 * 24 * 60 * 60 * 1000)
  return [start, end]
}

/**
 * 查询事件动作目录
 */
async function loadActions() {
  const res = await queryAuditActionListAPI(props.scope)
  if (res.code === 200) actionOptions.value = res.data
}

/**
 * 分页查询审计事件
 */
async function loadEvents() {
  loading.value = true
  try {
    const res = await pageAuditEventListAPI(props.scope, buildEventQuery())
    if (res.code === 200) {
      records.value = res.data.rows
      total.value = res.data.total
    }
  } finally {
    loading.value = false
  }
}

/**
 * 构造列表与导出共用的查询条件
 * @returns {object} 查询条件
 */
function buildEventQuery() {
  const eventQuery = {
    pageNo: query.pageNo,
    pageSize: query.pageSize,
    startTime: timeRange.value[0].toISOString(),
    endTime: timeRange.value[1].toISOString(),
    action: filters.action,
    result: filters.result,
    sourceIp: filters.sourceIp,
    resourceName: filters.resourceName,
    traceId: filters.traceId
  }
  if (isAuth.value) {
    eventQuery.attemptAccount = filters.attemptAccount
  } else {
    eventQuery.actorId = filters.actorId
  }
  return eventQuery
}

/**
 * 回到第一页执行筛选
 */
function search() {
  query.pageNo = 1
  loadEvents()
}

/**
 * 恢复默认筛选
 */
function resetFilters() {
  Object.assign(filters, createEmptyFilters())
  timeRange.value = createTimeRange()
  query.pageSize = 30
  search()
}

/**
 * 修改每页数量并回到第一页
 */
function changeSize() {
  query.pageNo = 1
  loadEvents()
}

/**
 * 查询事件详情
 * @param row 事件行
 */
async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  detailData.value = null
  try {
    const res = await queryAuditEventDetailAPI(props.scope, row.eventId)
    if (res.code === 200) detailData.value = res.data
  } finally {
    detailLoading.value = false
  }
}

/**
 * 使用当前筛选条件打开导出任务
 */
function openExport() {
  exportFilterQuery.value = buildEventQuery()
  exportVisible.value = true
}

/**
 * 转换结果标签类型
 * @param result 结果编码
 * @returns {string} 标签类型
 */
function resultTagType(result) {
  if (result === 'SUCCESS') return 'success'
  if (result === 'DENIED') return 'warning'
  return 'danger'
}
</script>

<style scoped lang="scss">
.audit-filter {
  margin-bottom: $spacing-sm;
}

.audit-actions {
  margin-bottom: $spacing-sm;
}

.audit-actions-right {
  float: right;
}

:deep(.el-date-editor.el-input__wrapper) {
  width: 100%;
}
</style>
