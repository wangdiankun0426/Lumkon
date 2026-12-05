<template>
  <el-drawer
      v-model="drawerVisible"
      title="调用链路明细"
      direction="ltr"
      size="72%"
  >
    <div class="drawer-fill">
    <div class="trace-id-row">
      <span class="trace-id-label">链路追踪id</span>
      <span class="trace-id-value">{{ traceId }}</span>
    </div>
    <el-table
        :data="spanList"
        v-loading="loading"
        size="small"
        height="100%"
    >
      <el-table-column
          prop="startDt"
          label="开始时间"
          min-width="170"
          align="center"
      />
      <el-table-column
          label="类型"
          min-width="100"
          align="center"
      >
        <template #default="scope">
          <el-tag
              :type="spanTagType(scope.row.spanType)"
              size="small"
          >{{ scope.row.spanTypeName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column
          label="名称"
          min-width="160"
          align="left"
          show-overflow-tooltip
      >
        <template #default="scope">
          {{ scope.row.modelName || scope.row.toolName || scope.row.retrieveSourceName || '-' }}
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
          label="耗时"
          min-width="90"
          align="center"
      >
        <template #default="scope">
          {{ scope.row.latencyMs }} ms
        </template>
      </el-table-column>
      <el-table-column
          label="状态"
          min-width="80"
          align="center"
      >
        <template #default="scope">
          <el-tag
              :type="scope.row.status === 1 ? 'success' : 'danger'"
              size="small"
          >
            {{ scope.row.status === 1 ? '成功' : '失败' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
          prop="retryCount"
          label="重试"
          min-width="70"
          align="center"
      />
      <el-table-column
          label="降级"
          min-width="90"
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
          label="输入Token"
          min-width="95"
          align="center"
      >
        <template #default="scope">
          {{ scope.row.inputTokens ?? '-' }}
        </template>
      </el-table-column>
      <el-table-column
          label="输出Token"
          min-width="95"
          align="center"
      >
        <template #default="scope">
          {{ scope.row.outputTokens ?? '-' }}
        </template>
      </el-table-column>
      <el-table-column
          label="错误分类"
          min-width="100"
          align="center"
      >
        <template #default="scope">
          {{ errorTypeText(scope.row.errorType) }}
        </template>
      </el-table-column>
      <template #empty>
        <el-empty
            description="暂无链路明细"
            :image-size="100"
        />
      </template>
    </el-table>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { queryTraceSpanListAPI, type LlmTraceSpanRow } from '@/api/llm/trace'
import { isOk } from '@/types/api'

/**
 * el-tag 可用的颜色类型
 */
type SpanTagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

const props = withDefaults(defineProps<{
  /** 链路详情抽屉是否可见 */
  modelValue?: boolean;
  /** 要查看的链路 traceId */
  traceId?: string;
}>(), {
  modelValue: false,
  traceId: '',
})

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
}>()

const drawerVisible = computed<boolean>({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
})

const loading = ref<boolean>(false)
const spanList = ref<LlmTraceSpanRow[]>([])

const ERROR_TYPE_NAMES: Record<string, string> = {
  RATE_LIMIT: '限流',
  AUTH: '认证失败',
  TIMEOUT: '超时',
  SERVER: '服务异常',
  NETWORK: '网络异常',
  INVALID: '无效请求',
  UNKNOWN: '未知异常'
}

watch(() => props.modelValue, (visible: boolean) => {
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
function loadSpanList(): void {
  if (!props.traceId) return
  loading.value = true
  queryTraceSpanListAPI({ traceId: props.traceId }).then(res => {
    if (!isOk(res)) return
    spanList.value = res.data || []
  }).finally(() => {
    loading.value = false
  })
}

/**
 * span类型对应标签颜色
 * @param spanType span类型，1模型 2工具 3检索
 * @returns el-tag 类型
 */
function spanTagType(spanType?: number): SpanTagType {
  if (spanType === 1) return 'primary'
  if (spanType === 2) return 'warning'
  if (spanType === 3) return 'success'
  return 'info'
}

/**
 * 错误分类编码转文案
 * @param errorType 错误分类编码
 * @returns 展示文案
 */
function errorTypeText(errorType?: string): string {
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