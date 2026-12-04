<template>
  <el-drawer
      v-model="drawerVisible"
      direction="ltr"
      title="审计事件详情"
      size="50%"
  >
    <div v-loading="loading">
      <template v-if="eventData">
        <section class="detail-section">
          <h3>基础信息</h3>
          <el-descriptions
              :column="2"
              border
          >
            <el-descriptions-item label="事件">{{ eventData.actionName }}</el-descriptions-item>
            <el-descriptions-item label="结果">
              <el-tag :type="resultTagType">{{ eventData.resultName }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="操作者">{{ actorText }}</el-descriptions-item>
            <el-descriptions-item label="使用平台">{{ eventData.loginPlatformName || '未记录' }}</el-descriptions-item>
            <el-descriptions-item label="发生时间">{{ formatDate(eventData.eventTime) }}</el-descriptions-item>
            <el-descriptions-item label="资源">{{ resourceText }}</el-descriptions-item>
            <el-descriptions-item label="耗时">{{ eventData.durationMs == null ? '未记录' : `${eventData.durationMs}毫秒` }}</el-descriptions-item>
            <el-descriptions-item label="来源IP">{{ eventData.sourceIp || '未记录' }}</el-descriptions-item>
            <el-descriptions-item label="来源地区">{{ eventData.ipRegion || '未记录' }}</el-descriptions-item>
            <el-descriptions-item label="链路标识">{{ eventData.traceId || '未记录' }}</el-descriptions-item>
            <el-descriptions-item
                label="失败原因"
                :span="2"
            >{{ eventData.failReason || '无' }}</el-descriptions-item>
            <el-descriptions-item
                label="事件标识"
                :span="2"
            >{{ eventData.eventId }}</el-descriptions-item>
          </el-descriptions>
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
  return props.eventData.actorName || '系统'
})
const resourceText = computed<string>(() => {
  if (!props.eventData) return ''
  const typeName = props.eventData.objectTypeName
  const objectId = props.eventData.objectId
  if (typeName && objectId != null) return `${typeName}（${objectId}）`
  if (typeName) return typeName
  if (objectId != null) return String(objectId)
  return '无'
})
const resultTagType = computed<'success' | 'warning' | 'danger'>(() => {
  if (props.eventData?.result === 1) return 'success'
  if (props.eventData?.result === 3) return 'warning'
  return 'danger'
})

</script>

<style scoped lang="scss">
.detail-section {
  margin-bottom: $spacing-md;

  h3 {
    margin: 0 0 $spacing-sm;
  }
}
</style>
