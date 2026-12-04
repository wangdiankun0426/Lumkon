<template>
  <el-dialog
      v-model="visible"
      title="任务实例详情"
      width="700px"
      destroy-on-close
  >
    <el-descriptions
        :column="2"
        border
        size="small"
    >
      <el-descriptions-item label="编号">{{ detail.id }}</el-descriptions-item>
      <el-descriptions-item label="任务类型">{{ detail.taskTypeName }}</el-descriptions-item>
      <el-descriptions-item label="任务状态">{{ detail.statusName }}</el-descriptions-item>
      <el-descriptions-item label="业务对象类型">{{ detail.objTypeName }}</el-descriptions-item>
      <el-descriptions-item label="业务对象id">{{ detail.objId }}</el-descriptions-item>
      <el-descriptions-item label="任务组id">{{ detail.setId }}</el-descriptions-item>
      <el-descriptions-item label="执行顺序">{{ detail.sort }}</el-descriptions-item>
      <el-descriptions-item label="下次执行时间">{{ detail.taskTime }}</el-descriptions-item>
      <el-descriptions-item label="重复间隔(小时)">{{ detail.intervalHours }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ detail.createdDt }}</el-descriptions-item>
      <el-descriptions-item
          label="备注"
          :span="2"
      >{{ detail.remark }}</el-descriptions-item>
    </el-descriptions>
    <div class="section-title">任务入参</div>
    <pre class="json-block">{{ formatJson(detail.inputJson) }}</pre>
    <div class="section-title">任务出参</div>
    <pre class="json-block">{{ formatJson(detail.outputJson) }}</pre>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { queryTaskInstanceDetailAPI, type TaskInstanceResult } from '@/api/task/instance'
import { isOk } from '@/types/api'
import { parseAs } from '@/utils/json'

const props = withDefaults(defineProps<{
  /** 任务实例详情弹窗是否可见 */
  modelValue?: boolean;
  /** 运行契约允许 null，等价未传 */
  taskId?: number | string | null;
}>(), {
  modelValue: false,
  taskId: undefined,
})
const emit = defineEmits<{
  'update:modelValue': [value: boolean];
}>()

const visible = computed<boolean>({
  get: () => props.modelValue,
  set: (v: boolean) => emit('update:modelValue', v)
})

const detail = ref<TaskInstanceResult>({})

/**
 * 弹窗打开且 taskId 存在时加载任务实例详情
 */
watch(
  () => [props.modelValue, props.taskId] as const,
  ([isOpen, taskId]) => {
    if (isOpen && taskId) {
      loadDetail(taskId)
    }
    if (!isOpen) {
      detail.value = {}
    }
  }
)

/**
 * 加载任务实例详情
 * @param taskId 任务实例id
 */
function loadDetail(taskId: number | string): void {
  queryTaskInstanceDetailAPI({ id: Number(taskId) }).then(res => {
    if (!isOk(res)) return
    detail.value = res.data || {}
  })
}

/**
 * 格式化JSON字符串
 * @param jsonStr JSON字符串
 * @returns 格式化后的JSON字符串
 */
function formatJson(jsonStr?: string): string {
  if (!jsonStr) return '暂无数据'
  try {
    const obj = parseAs<unknown>(jsonStr)
    return JSON.stringify(obj, null, 2)
  } catch {
    return jsonStr
  }
}
</script>

<style scoped lang="scss">
.section-title {
  margin: $spacing-md 0 $spacing-sm;
  font-weight: bold;
  color: $color-text-primary;
}
.json-block {
  background: $app-bg-sub;
  border: 1px solid $app-border-light;
  border-radius: 4px;
  padding: 12px;
  margin: 0;
  max-height: 300px;
  overflow-y: auto;
  font-size: 13px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
