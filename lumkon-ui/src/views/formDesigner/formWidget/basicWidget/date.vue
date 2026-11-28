<template>
  <el-form-item
      :label="props.widget.config.label"
      :required="props.widget.config.required"
      v-if="!props.widget.config.hidden"
      @focusin="emitEvent('focus')"
      @focusout="emitEvent('blur')"
      @click="emitEvent('click')"
  >
    <el-date-picker
        v-model="props.widget.config.value"
        :type="props.widget.config.dateType"
        :format="dateFormat"
        :value-format="dateFormat"
        :placeholder="props.widget.config.placeholder"
        :disabled="props.widget.config.disabled || props.widget.config.readonly"
        style="width:100%"
        @change="handleChangeShowValue"
    />
  </el-form-item>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import type { WidgetConfig } from '../../formSchema';
import type { WidgetEventPayload } from '@/components/FormView/formEvent';
import { useWidgetEventBridge } from '@/components/FormView/formEvent';

defineOptions({
  name: "customDate"
});

/**
 * 画布消费配置：日期类型收窄为校验白名单，value 走 value-format 后的字符串
 */
interface DateWidgetConfig extends WidgetConfig {
  /**
   * 业务值
   */
  value?: string | null;

  /**
   * 日期类型
   */
  dateType?: 'date' | 'datetime';
}

/**
 * 画布消费的组件对象
 */
interface DateWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: DateWidgetConfig;
}

const props = defineProps<{
  widget: DateWidget;
}>();
const emit = defineEmits<{ 'widget-event': [payload: WidgetEventPayload] }>();
// 事件桥接回调按 string 事件名声明，本组件仅抛 widget-event，包装对齐签名
const { emitEvent, emitChange } = useWidgetEventBridge(props.widget, (_event, payload) => emit('widget-event', payload));

/** 日期格式：datetime 带时分秒，date 仅日期 */
const dateFormat = computed(() => props.widget.config.dateType === 'datetime' ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD');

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
