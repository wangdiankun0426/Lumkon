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
        v-model="knowledgeId"
        :multiple="props.widget.config.multiple"
        :disabled="props.widget.config.disabled || props.widget.config.readonly"
        :placeholder="props.widget.config.placeholder"
        clearable
        filterable
        style="width: 100%"
        @change="handleChange"
    >
      <el-option
          v-for="item in knowledgeList"
          :key="item.id"
          :label="item.name"
          :value="item.id"
      />
    </el-select>
  </el-form-item>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { pageKnowledgeListAPI } from '@/api/kb/knowledge'
import type { WidgetConfig } from '../../formSchema'
import type { WidgetEventPayload } from '@/components/FormView/formEvent'
import { useWidgetEventBridge } from '@/components/FormView/formEvent'
import { isOk } from '@/types/api'

defineOptions({
  name: "customSelectKnowledge"
})

/**
 * 画布消费配置：值按多选逗号串/单选ID约定为字符串或数字
 */
interface SelectKnowledgeWidgetConfig extends WidgetConfig {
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
interface SelectKnowledgeWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: SelectKnowledgeWidgetConfig;
}

/**
 * 知识库选项行：接口行 id 可选，el-option 值必存在，加载时过滤补齐
 */
interface KnowledgeOption {
  /**
   * 知识库id
   */
  id: number;

  /**
   * 知识库名称
   */
  name?: string;
}

const props = defineProps<{
  widget: SelectKnowledgeWidget;
}>()
const emit = defineEmits<{ 'widget-event': [payload: WidgetEventPayload] }>()
// 事件桥接回调按 string 事件名声明，本组件仅抛 widget-event，包装对齐签名
const { emitEvent, emitChange } = useWidgetEventBridge(props.widget, (_event, payload) => emit('widget-event', payload))

// 知识库选项列表
const knowledgeList = ref<KnowledgeOption[]>([])

/**
 * 加载知识库选项列表
 */
const loadKnowledgeList = (): void => {
  pageKnowledgeListAPI({ page: false }).then(res => {
    if (!isOk(res) || !res.data) {
      return
    }
    knowledgeList.value = (res.data.rows || [])
        .filter(row => row.id != null)
        .map(row => ({ id: Number(row.id), name: row.name }))
  }).catch(() => {})
}
loadKnowledgeList()

// widget.config.value 约定：
//   多选：逗号串 "1,2,3"，转成 ID 数组与 v-model 双向同步
//   单选：单个 ID（Number）
const knowledgeId = computed<number[] | number | null>({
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
 * 选中变化时同步 showValue（选中知识库名称）并抛值改变事件
 * @param val 选中的知识库id（多选为数组）
 */
function handleChange(val: number | number[] | null): void {
  if (props.widget.config.multiple) {
    const ids = Array.isArray(val) ? val : []
    props.widget.config.showValue = ids.map(id => findKnowledgeName(id)).join(',')
  } else {
    props.widget.config.showValue = val == null || Array.isArray(val) ? '' : findKnowledgeName(val)
  }
  emitChange()
}

/**
 * 根据知识库id查询名称
 * @param id 知识库id
 * @returns 知识库名称
 */
function findKnowledgeName(id: number): string {
  const item = knowledgeList.value.find(el => el.id === id)
  return item?.name ?? ''
}
</script>

<style lang="scss" scoped>
.el-form-item {
  margin-bottom: 10px;
}
</style>
