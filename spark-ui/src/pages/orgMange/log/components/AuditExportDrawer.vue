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

<script setup>
import {computed, onBeforeUnmount, reactive, ref, watch} from 'vue'
import {ElMessage} from 'element-plus'
import {createAuditExportAPI, downloadAuditExportAPI, pageAuditExportTaskListAPI} from '@/api/manage/audit/auditEvent.js'
import {formatDate} from '@/utils/dateUtil.js'
import {saveBlob} from '@/utils/download.js'
import FormTip from '@/components/FormTip/index.vue'

const props = defineProps({
  modelValue: {type: Boolean, default: false},
  scope: {type: String, required: true},
  filterQuery: {type: Object, required: true}
})
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const submitting = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({pageNo: 1, pageSize: 30})
let pollTimer = null
const drawerVisible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const hasActiveTasks = computed(() => records.value.some(item => item.status === 'PENDING' || item.status === 'RUNNING'))

watch([drawerVisible, hasActiveTasks], ([visible, active]) => {
  clearPoll()
  if (!visible) return
  loadTasks()
  if (active) startPoll()
})

/**
 * 查询当前申请人的导出任务
 */
async function loadTasks() {
  loading.value = true
  try {
    const res = await pageAuditExportTaskListAPI(props.scope, query)
    if (res.code === 200) {
      records.value = res.data.rows
      total.value = res.data.total
    }
  } finally {
    loading.value = false
  }
}

/**
 * 使用当前筛选条件创建异步任务
 */
async function submitExport() {
  submitting.value = true
  try {
    const res = await createAuditExportAPI(props.scope, props.filterQuery)
    if (res.code !== 200) return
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
async function downloadFile(row) {
  const blob = await downloadAuditExportAPI(props.scope, row.exportId)
  await saveBlob(blob, row.fileName)
}

/**
 * 修改每页数量并回到第一页
 */
function changeSize() {
  query.pageNo = 1
  loadTasks()
}

/**
 * 仅在有待处理任务时轮询
 */
function startPoll() {
  clearPoll()
  if (!drawerVisible.value || !hasActiveTasks.value) return
  pollTimer = window.setInterval(loadTasks, 5000)
}

/**
 * 停止任务轮询
 */
function clearPoll() {
  if (!pollTimer) return
  window.clearInterval(pollTimer)
  pollTimer = null
}

/**
 * 转换任务状态名称
 * @param status 状态编码
 * @returns {string} 状态名称
 */
function statusName(status) {
  const names = {PENDING: '待处理', RUNNING: '生成中', SUCCESS: '已完成', FAILED: '失败', EXPIRED: '已过期'}
  return names[status] || status
}

/**
 * 转换任务状态标签
 * @param status 状态编码
 * @returns {string} 标签类型
 */
function statusTagType(status) {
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
