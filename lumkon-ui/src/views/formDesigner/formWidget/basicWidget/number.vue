<template>
  <el-form-item
      :label="props.widget.config.label"
      :required="props.widget.config.required"
      v-if="!props.widget.config.hidden"
      @focusin="emitEvent('focus')"
      @focusout="emitEvent('blur')"
      @click="emitEvent('click')"
  >
    <el-input-number
        v-model="props.widget.config.value"
        :min="props.widget.config.min"
        :max="props.widget.config.max"
        :step="props.widget.config.step"
        :disabled="props.widget.config.disabled"
        style="width:100%"
        @change="handleChangeShowValue"
    />
  </el-form-item>
</template>

<script setup lang="ts">
import type { WidgetConfig } from '../../formSchema';
import type { WidgetEventPayload } from '@/components/FormView/formEvent';
import { useWidgetEventBridge } from '@/components/FormView/formEvent';

defineOptions({
  name: "customNumber"
});

/**
 * 画布消费配置：值与边界收窄为 el-input-number 数值形状
 */
interface NumberWidgetConfig extends WidgetConfig {
  /**
   * 业务值
   */
  value?: number | null;

  /**
   * 数字下限
   */
  min?: number;

  /**
   * 数字上限
   */
  max?: number;

  /**
   * 数字步进
   */
  step?: number;
}

/**
 * 画布消费的组件对象
 */
interface NumberWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: NumberWidgetConfig;
}

const props = defineProps<{
  widget: NumberWidget;
}>();
const emit = defineEmits<{ 'widget-event': [payload: WidgetEventPayload] }>();
// 事件桥接回调按 string 事件名声明，本组件仅抛 widget-event，包装对齐签名
const { emitEvent, emitChange } = useWidgetEventBridge(props.widget, (_event, payload) => emit('widget-event', payload));

/**
 * 补充showValue并抛值改变事件
 */
function handleChangeShowValue(): void {
  props.widget.config.showValue = props.widget.config.value;
  emitChange();
}
</script>

<style lang="scss" scoped>
.el-form-item {
  margin-bottom: 10px;
}
</style>
