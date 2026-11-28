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
        v-model="props.widget.config.value"
        :disabled="props.widget.config.disabled"
        :placeholder="props.widget.config.placeholder"
        clearable
        @change="handleChangeShowValue"
    >
      <el-option
          v-for="option in props.widget.config.options"
          :key="option.value"
          :value="option.value"
          :label="option.label"
      />
    </el-select>
  </el-form-item>
</template>

<script setup lang="ts">
import type { WidgetConfig } from '../../formSchema';
import type { WidgetEventPayload } from '@/components/FormView/formEvent';
import { useWidgetEventBridge } from '@/components/FormView/formEvent';

defineOptions({
  name: "customSelect"
});

/**
 * 画布消费的选项行：值与文案收窄为 el-option 可用形状，编码经校验必存在
 */
interface SelectWidgetOption {
  /**
   * 选项值
   */
  value: string | number;

  /**
   * 展示文案
   */
  label?: string | number;

  /**
   * 其他扩展字段
   */
  [key: string]: unknown;
}

/**
 * 画布消费配置
 */
interface SelectWidgetConfig extends WidgetConfig {
  /**
   * 业务值，null 表示未选，判空统一用宽松相等
   */
  value?: string | number | boolean;

  /**
   * 选项列表
   */
  options: SelectWidgetOption[];
}

/**
 * 画布消费的组件对象
 */
interface SelectWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: SelectWidgetConfig;
}

const props = defineProps<{
  widget: SelectWidget;
}>();
const emit = defineEmits<{ 'widget-event': [payload: WidgetEventPayload] }>();
// 事件桥接回调按 string 事件名声明，本组件仅抛 widget-event，包装对齐签名
const { emitEvent, emitChange } = useWidgetEventBridge(props.widget, (_event, payload) => emit('widget-event', payload));

/**
 * 获取type值
 * @param value 选项值
 * @returns 选项文案
 */
function getTypeLabelByKey(value: string | number | boolean): string | number {
  for (const item of props.widget.config.options) {
    if (item.value === value) {
      return item.label ?? "未知";
    }
  }
  return "未知";
}

/**
 * 补充showValue并抛值改变事件
 */
function handleChangeShowValue(): void {
  const value = props.widget.config.value;
  if (value == null || value === '') {
    props.widget.config.showValue = null;
    emitChange();
    return;
  }
  props.widget.config.showValue = getTypeLabelByKey(value);
  emitChange();
}
</script>

<style lang="scss" scoped>
.el-form-item {
  margin-bottom: 10px;
}
</style>
