<template>
  <el-form-item
      :label="props.widget.config.label"
      :required="props.widget.config.required"
      v-if="!props.widget.config.hidden"
      @focusin="emitEvent('focus')"
      @focusout="emitEvent('blur')"
      @click="emitEvent('click')"
  >
    <el-select
        v-model="graphId"
        :multiple="props.widget.config.multiple"
        :disabled="props.widget.config.disabled || props.widget.config.readonly"
        :placeholder="props.widget.config.placeholder"
        clearable
        filterable
        style="width: 100%"
        @change="handleChange"
    >
      <el-option
          v-for="item in graphList"
          :key="item.id"
          :label="item.name"
          :value="item.id"
      />
    </el-select>
  </el-form-item>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { pageGraphListAPI } from '@/api/kg/graph'
import type { WidgetConfig } from '../../formSchema'
import type { WidgetEventPayload } from '@/components/FormView/formEvent'
import { useWidgetEventBridge } from '@/components/FormView/formEvent'
import { isOk } from '@/types/api'

defineOptions({
  name: "customSelectGraph"
})

/**
 * 画布消费配置：值按多选逗号串/单选ID约定为字符串或数字
 */
interface SelectGraphWidgetConfig extends WidgetConfig {
  /**
   * 业务值
   */
  value?: string | number | null;

  /**
   * 展示值，多选为名称逗号串
   */
  showValue?: string | null;
}

/**
 * 画布消费的组件对象
 */
interface SelectGraphWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: SelectGraphWidgetConfig;
}

/**
 * 知识图谱选项行：接口行 id 可选，el-option 值必存在，加载时过滤补齐
 */
interface GraphOption {
  /**
   * 图谱id
   */
  id: number;

  /**
   * 图谱名称
   */
  name?: string;
}

const props = defineProps<{
  widget: SelectGraphWidget;
}>()
const emit = defineEmits<{ 'widget-event': [payload: WidgetEventPayload] }>()
// 事件桥接回调按 string 事件名声明，本组件仅抛 widget-event，包装对齐签名
const { emitEvent, emitChange } = useWidgetEventBridge(props.widget, (_event, payload) => emit('widget-event', payload))

// 知识图谱选项列表
const graphList = ref<GraphOption[]>([])

/**
 * 加载知识图谱选项列表
 */
const loadGraphList = (): void => {
  pageGraphListAPI({ page: false }).then(res => {
    if (!isOk(res) || !res.data) {
      return
    }
    graphList.value = (res.data.rows || [])
        .filter(row => row.id != null)
        .map(row => ({ id: Number(row.id), name: row.name }))
  }).catch(() => {})
}
loadGraphList()

// widget.config.value 约定：
//   多选：逗号串 "1,2,3"，转成 ID 数组与 v-model 双向同步
//   单选：单个 ID（Number）
const graphId = computed<number[] | number | null>({
  get() {
    const raw = props.widget.config.value
    if (props.widget.config.multiple) {
      if (!raw) return []
      return String(raw)
          .split(',')
          .map(id => Number(id))
          .filter(Boolean)
    }
    return raw == null || raw === '' ? null : Number(raw)
  },
  set(val) {
    if (props.widget.config.multiple) {
      props.widget.config.value = Array.isArray(val) ? val.join(',') : (val == null ? '' : val)
    } else {
      props.widget.config.value = val == null || Array.isArray(val) ? null : val
    }
  }
})

/**
 * 选中变化时同步 showValue（选中知识图谱名称）
 * @param val 选中的知识图谱id（多选为数组）
 */
function handleChange(val: number | number[] | null): void {
  if (props.widget.config.multiple) {
    const ids = Array.isArray(val) ? val : []
    props.widget.config.showValue = ids.map(id => findGraphName(id)).join(',')
  } else {
    props.widget.config.showValue = val == null || Array.isArray(val) ? '' : findGraphName(val)
  }
  emitChange()
}

/**
 * 根据知识图谱id查询名称
 * @param id 知识图谱id
 * @returns 知识图谱名称
 */
function findGraphName(id: number): string {
  const item = graphList.value.find(el => el.id === id)
  return item?.name ?? ''
}
</script>

<style lang="scss" scoped>
.el-form-item {
  margin-bottom: 10px;
}
</style>
