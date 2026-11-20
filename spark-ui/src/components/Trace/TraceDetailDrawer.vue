<template>
  <el-drawer
      v-model="drawerVisible"
      title="调用链路明细"
      direction="ltr"
      size="72%"
  >
    <div class="trace-id-row">
      <span class="trace-id-label">链路追踪id</span>
      <span class="trace-id-value">{{ traceId }}</span>
    </div>
    <el-table :data="spanList" v-loading="loading" size="small" height="calc(100vh - 220px)">
      <el-table-column prop="startDt" label="开始时间" min-width="170" align="center"/>
      <el-table-column label="类型" min-width="100" align="center">
        <template #default="scope">
          <el-tag :type="spanTagType(scope.row.spanType)" size="small">{{ scope.row.spanTypeName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="名称" min-width="160" align="left" show-overflow-tooltip>
        <template #default="scope">
          {{ scope.row.modelName || scope.row.toolName || scope.row.retrieveSourceName || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="sceneName" label="场景" min-width="120" align="center" show-overflow-tooltip/>
      <el-table-column label="耗时" min-width="90" align="center">
        <template #default="scope">
          {{ scope.row.latencyMs }} ms
        </template>
      </el-table-column>
      <el-table-column label="状态" min-width="80" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="retryCount" label="重试" min-width="70" align="center"/>
      <el-table-column label="降级" min-width="90" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.fallbackFlag === 1 ? 'danger' : 'info'" size="small">
            {{ scope.row.fallbackFlag === 1 ? '已降级' : '未降级' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="输入Token" min-width="95" align="center">
        <template #default="scope">
          {{ scope.row.inputTokens ?? '-' }}
        </template>
      </el-table-column>
      <el-table-column label="输出Token" min-width="95" align="center">
        <template #default="scope">
          {{ scope.row.outputTokens ?? '-' }}
        </template>
      </el-table-column>
      <el-table-column label="错误分类" min-width="100" align="center">
        <template #default="scope">
          {{ errorTypeText(scope.row.errorType) }}
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无链路明细" :image-size="100"/>
      </template>
    </el-table>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { queryTraceSpanListAPI } from '@/api/llm/trace.js'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  traceId: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue'])

const drawerVisible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const loading = ref(false)
const spanList = ref([])

const ERROR_TYPE_NAMES = {
  RATE_LIMIT: '限流',
  AUTH: '认证失败',
  TIMEOUT: '超时',
  SERVER: '服务异常',
  NETWORK: '网络异常',
  INVALID: '无效请求',
  UNKNOWN: '未知异常'
}

watch(() => props.modelValue, visible => {
  if (visible) {
    loadSpanList()
  }
})

watch(() => props.traceId, () => {
  if (props.modelValue) {
    loadSpanList()
  }
})

/**
 * 加载当前链路的全部span明细
 */
function loadSpanList() {
  if (!props.traceId) return
  loading.value = true
  queryTraceSpanListAPI({ traceId: props.traceId }).then(res => {
    if (res.code !== 200) return
    spanList.value = res.data || []
  }).finally(() => {
    loading.value = false
  })
}

function spanTagType(spanType) {
  if (spanType === 1) return 'primary'
  if (spanType === 2) return 'warning'
  if (spanType === 3) return 'success'
  return 'info'
}

function errorTypeText(errorType) {
  if (!errorType) return '-'
  return ERROR_TYPE_NAMES[errorType] || errorType
}
</script>

<style scoped lang="scss">
.trace-id-row {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding-bottom: $spacing-sm;
}

.trace-id-label {
  flex: none;
  font-size: 13px;
  color: $color-text-secondary;
}

.trace-id-value {
  font-family: Consolas, monospace;
  font-size: 13px;
  color: $color-text-primary;
  word-break: break-all;
}
</style>