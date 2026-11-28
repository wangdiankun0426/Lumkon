<template>
  <el-form-item
      :label="props.widget.config.label"
      :required="props.widget.config.required"
      v-if="!props.widget.config.hidden"
      @focusin="emitEvent('focus')"
      @focusout="emitEvent('blur')"
      @click="emitEvent('click')"
  >
    <el-input
        v-model="props.widget.config.value"
        :placeholder="props.widget.config.placeholder"
        :disabled="props.widget.config.disabled"
        :readonly="props.widget.config.readonly"
        clearable
        type="textarea"
        :rows="2"
        @change="handleChangeShowValue"
    />
  </el-form-item>
</template>

<script setup lang="ts">
import type { WidgetConfig } from '../../formSchema';
import type { WidgetEventPayload } from '@/components/FormView/formEvent';
import { useWidgetEventBridge } from '@/components/FormView/formEvent';

defineOptions({
  name: "customTextarea"
});

/**
 * 画布消费配置：value 收窄为 el-input 值域
 */
interface TextareaWidgetConfig extends WidgetConfig {
  /**
   * 业务值
   */
  value?: string | number | null;
}

/**
 * 画布消费的组件对象
 */
interface TextareaWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: TextareaWidgetConfig;
}

const props = defineProps<{
  widget: TextareaWidget;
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
