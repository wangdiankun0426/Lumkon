<template>
  <el-drawer v-model="drawerVisible" direction="ltr" title="审计事件详情" size="50%">
    <div v-loading="loading">
      <template v-if="eventData">
        <section class="detail-section">
          <h3>基础信息</h3>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="事件">{{ eventData.actionName }}</el-descriptions-item>
            <el-descriptions-item label="结果">
              <el-tag :type="resultTagType">{{ eventData.resultName }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="操作者">{{ actorText }}</el-descriptions-item>
            <el-descriptions-item label="发生时间">{{ formatDate(eventData.eventTime) }}</el-descriptions-item>
            <el-descriptions-item label="资源">{{ resourceText }}</el-descriptions-item>
            <el-descriptions-item label="耗时">{{ eventData.durationMs == null ? '未记录' : `${eventData.durationMs}毫秒` }}</el-descriptions-item>
            <el-descriptions-item label="来源IP">{{ eventData.sourceIp || '未记录' }}</el-descriptions-item>
            <el-descriptions-item label="链路标识">{{ eventData.traceId || '未记录' }}</el-descriptions-item>
            <el-descriptions-item label="失败原因" :span="2">{{ eventData.failReason || '无' }}</el-descriptions-item>
            <el-descriptions-item label="事件标识" :span="2">{{ eventData.eventId }}</el-descriptions-item>
          </el-descriptions>
        </section>
        <section class="detail-section">
          <h3>字段差异</h3>
          <el-table v-if="diffRows.length" :data="diffRows" border>
            <el-table-column prop="field" label="字段" width="180" />
            <el-table-column label="变更前" min-width="220">
              <template #default="scope"><pre>{{ scope.row.before }}</pre></template>
            </el-table-column>
            <el-table-column label="变更后" min-width="220">
              <template #default="scope"><pre>{{ scope.row.after }}</pre></template>
            </el-table-column>
          </el-table>
          <el-empty v-else description="该事件未记录字段差异" :image-size="80" />
        </section>
      </template>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import {computed} from 'vue'
import {formatDate as formatDateBase} from '@/utils/dateUtil'
import type { AuditEventRow } from '@/api/manage/audit/auditEvent'

/**
 * 模板直调入口，事件时间等字段可空，透传保持原运行时行为
 * @param value 时间值
 * @param args 格式参数
 * @returns 格式化文本
 */
function formatDate(value?: string | null, args?: string): string {
  return formatDateBase(value as string | number | Date, args)
}

/**
 * 事件详情抽屉参数
 */
interface AuditEventDetailProps {
  /**
   * 抽屉显隐
   */
  modelValue?: boolean;

  /**
   * 事件详情数据，加载中为 null
   */
  eventData?: AuditEventRow | null;

  /**
   * 加载态
   */
  loading?: boolean;
}

const props = withDefaults(defineProps<AuditEventDetailProps>(), {
  modelValue: false,
  eventData: null,
  loading: false
})
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
const drawerVisible = computed<boolean>({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const actorText = computed<string>(() => {
  if (!props.eventData) return ''
  return props.eventData.actorName || props.eventData.attemptAccount || '未认证主体'
})
const resourceText = computed<string>(() => {
  if (!props.eventData) return ''
  return props.eventData.resourceName || props.eventData.resourceId || '无'
})
const resultTagType = computed<'success' | 'warning' | 'danger'>(() => {
  if (props.eventData?.result === 'SUCCESS') return 'success'
  if (props.eventData?.result === 'DENIED') return 'warning'
  return 'danger'
})
const diffRows = computed(() => {
  const before = props.eventData?.beforeValue || {}
  const after = props.eventData?.afterValue || {}
  const keys = [...new Set([...Object.keys(before), ...Object.keys(after)])]
  return keys.map(field => ({field, before: formatValue(before[field]), after: formatValue(after[field])}))
})

/**
 * 展示差异值并保留对象结构
 * @param value 字段值
 * @returns 展示文本
 */
function formatValue(value: unknown): string {
  if (value === undefined || value === null) return '未记录'
  return typeof value === 'object' ? JSON.stringify(value) : String(value)
}
</script>

<style scoped lang="scss">
.detail-section {
  margin-bottom: $spacing-md;

  h3 {
    margin: 0 0 $spacing-sm;
  }
}

pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
  font-family: inherit;
}
</style>
