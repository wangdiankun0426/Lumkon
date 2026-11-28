<template>
  <el-form-item
      :label="props.widget.config.label"
      :required="props.widget.config.required"
      v-if="!props.widget.config.hidden"
      @focusin="emitEvent('focus')"
      @focusout="emitEvent('blur')"
      @click="emitEvent('click')"
  >
    <select-role
        v-model="roleIdArray"
        :multiple="props.widget.config.multiple"
        :disabled="props.widget.config.disabled || props.widget.config.readonly"
        :placeholder="props.widget.config.placeholder"
        @update:showValue="handleShowValueUpdate"
    />
  </el-form-item>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import SelectRole from '@/components/SelectRole/index.vue'
import type { WidgetConfig } from '../../formSchema'
import type { WidgetEventPayload } from '@/components/FormView/formEvent'
import { useWidgetEventBridge } from '@/components/FormView/formEvent'

defineOptions({
  name: "customSelectRole"
})

/**
 * 画布消费配置：值按多选逗号串/单选ID约定为字符串或数字
 */
interface SelectRoleWidgetConfig extends WidgetConfig {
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
interface SelectRoleWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: SelectRoleWidgetConfig;
}

const props = defineProps<{
  widget: SelectRoleWidget;
}>()
const emit = defineEmits<{ 'widget-event': [payload: WidgetEventPayload] }>()
// 事件桥接回调按 string 事件名声明，本组件仅抛 widget-event，包装对齐签名
const { emitEvent, emitChange } = useWidgetEventBridge(props.widget, (_event, payload) => emit('widget-event', payload))

// 单选绑单个ID、多选绑逗号串，v-model 需要 ID 数组形状
const roleIdArray = computed<number[] | number | null>({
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

// 同步 showValue 并抛值改变事件：多选 emit 名称数组，单选 emit 单个名称字符串
function handleShowValueUpdate(names: string | string[]): void {
  props.widget.config.showValue = Array.isArray(names) ? names.join(',') : (names || '')
  emitChange()
}
</script>

<style lang="scss" scoped>
.el-form-item {
  margin-bottom: 10px;
}
</style>