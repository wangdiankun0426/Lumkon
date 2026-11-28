<template>
  <el-drawer v-model="drawerVisible" direction="ltr" title="审计导出" size="68%">
    <div class="export-toolbar">
      <el-button type="primary" :loading="submitting" @click="submitExport">创建CSV导出</el-button>
    </div>
    <el-table v-loading="loading" :data="records" height="calc(100vh - 240px)">
      <el-table-column label="提交时间" width="180">
        <template #default="scope">{{ formatDate(scope.row.createdDt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="scope"><el-tag :type="statusTagType(scope.row.status)">{{ statusName(scope.row.status) }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="rowCount" label="行数" width="100" align="right" />
      <el-table-column label="过期时间" width="180">
        <template #default="scope">{{ scope.row.expireDt ? formatDate(scope.row.expireDt) : '未生成' }}</template>
      </el-table-column>
      <el-table-column label="失败原因" min-width="180">
        <template #default="scope">{{ scope.row.errorMessage || '无' }}</template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" width="100" align="center">
        <template #default="scope">
          <el-button v-if="scope.row.status === 'SUCCESS'" text type="primary" @click="downloadFile(scope.row)">下载</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="query.pageNo"
      v-model:page-size="query.pageSize"
      :total="total"
      :page-sizes="[30, 50, 100]"
      layout="total, sizes, prev, pager, next"
      @current-change="loadTasks"
      @size-change="changeSize"
    />
    <form-tip :tips="['单任务最多导出10000条；', '导出文件保留24小时。']" />
  </el-drawer>
</template>

<script setup lang="ts">
import {computed, onBeforeUnmount, reactive, ref, watch} from 'vue'
import {ElMessage} from 'element-plus'
import {
  createAuditExportAPI, downloadAuditExportAPI, pageAuditExportTaskListAPI,
  type AuditScope, type AuditEventQuery, type AuditExportTaskRow
} from '@/api/manage/audit/auditEvent'
import {formatDate} from '@/utils/dateUtil'
import {saveBlob} from '@/utils/download'
import { isOk } from '@/types/api'
import FormTip from '@/components/FormTip/index.vue'

/**
 * 导出任务抽屉参数
 */
interface AuditExportDrawerProps {
  /**
   * 抽屉显隐
   */
  modelValue?: boolean;

  /**
   * 视图范围
   */
  scope: AuditScope;

  /**
   * 列表页当前筛选条件
   */
  filterQuery: AuditEventQuery;
}

const props = withDefaults(defineProps<AuditExportDrawerProps>(), {
  modelValue: false
})
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
const loading = ref<boolean>(false)
const submitting = ref<boolean>(false)
const records = ref<AuditExportTaskRow[]>([])
const total = ref<number>(0)
const query = reactive({pageNo: 1, pageSize: 30})
let pollTimer: number | null = null
const drawerVisible = computed<boolean>({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const hasActiveTasks = computed<boolean>(() => records.value.some(item => item.status === 'PENDING' || item.status === 'RUNNING'))

watch([drawerVisible, hasActiveTasks], ([visible, active]) => {
  clearPoll()
  if (!visible) return
  loadTasks()
  if (active) startPoll()
})

/**
 * 查询当前申请人的导出任务
 */
async function loadTasks(): Promise<void> {
  loading.value = true
  try {
    const res = await pageAuditExportTaskListAPI(props.scope, query)
    if (isOk(res)) {
      records.value = res.data.rows || []
      total.value = res.data.total
    }
  } finally {
    loading.value = false
  }
}

/**
 * 使用当前筛选条件创建异步任务
 */
async function submitExport(): Promise<void> {
  submitting.value = true
  try {
    const res = await createAuditExportAPI(props.scope, props.filterQuery)
    if (!isOk(res)) return
    ElMessage.success('导出任务已创建')
    query.pageNo = 1
    await loadTasks()
    startPoll()
  } finally {
    submitting.value = false
  }
}

/**
 * 下载已生成文件
 * @param row 导出任务
 */
async function downloadFile(row: Partial<AuditExportTaskRow>): Promise<void> {
  if (!row.exportId) {
    return
  }
  const blob = await downloadAuditExportAPI(props.scope, row.exportId)
  if (!blob || blob.size === 0) {
    return
  }
  // 成功任务后端固定回传文件名，缺省兜底避免保存名为空
  await saveBlob(blob, row.fileName || 'audit-export.csv')
}

/**
 * 修改每页数量并回到第一页
 */
function changeSize(): void {
  query.pageNo = 1
  loadTasks()
}

/**
 * 仅在有待处理任务时轮询
 */
function startPoll(): void {
  clearPoll()
  if (!drawerVisible.value || !hasActiveTasks.value) return
  pollTimer = window.setInterval(loadTasks, 5000)
}

/**
 * 停止任务轮询
 */
function clearPoll(): void {
  if (!pollTimer) return
  window.clearInterval(pollTimer)
  pollTimer = null
}

/**
 * 转换任务状态名称
 * @param status 状态编码
 * @returns 状态名称
 */
function statusName(status?: string): string {
  const names: Record<string, string> = {PENDING: '待处理', RUNNING: '生成中', SUCCESS: '已完成', FAILED: '失败', EXPIRED: '已过期'}
  return (status && names[status]) || status || ''
}

/**
 * 转换任务状态标签
 * @param status 状态编码
 * @returns 标签类型
 */
function statusTagType(status?: string): 'success' | 'danger' | 'warning' {
  if (status === 'SUCCESS') return 'success'
  if (status === 'FAILED' || status === 'EXPIRED') return 'danger'
  return 'warning'
}

onBeforeUnmount(clearPoll)
</script>

<style scoped lang="scss">
.export-toolbar {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  margin-bottom: $spacing-sm;
}
</style>
