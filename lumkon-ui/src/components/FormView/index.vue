<template>
  <el-form
      class="form-inline"
      :label-position="props.form.formConfig.position"
      :size="props.form.formConfig.size"
      :disabled="disabled"
  >
    <el-row :gutter="24">
      <el-col :span="widget.config.width"
              v-for="widget in props.form.widgetList"
              :key="widget.config.code">
        <component
            :is="getFieldName(widget)"
            :widget="widget"
            :key="widget.config.code"
            @widget-event="handleWidgetEvent"
        />
      </el-col>
    </el-row>
  </el-form>
</template>
<script setup lang="ts">
import { onMounted, onBeforeUnmount } from 'vue';
import { runWidgetActions } from './formAction.ts';
import type { BridgeWidgetConfig, WidgetEventPayload } from './formEvent.ts';

/**
 * 渲染消费的组件配置，事件桥接配置加栅格宽度
 */
interface FormViewWidgetConfig extends BridgeWidgetConfig {
  /**
   * el-col 栅格宽度
   */
  width?: number;
}

/**
 * 渲染消费的组件对象
 */
interface FormViewWidget {
  /**
   * 组件类型
   */
  type: string;

  /**
   * 组件配置
   */
  config: FormViewWidgetConfig;
}

/**
 * FormView 消费的最小表单模型，formConfig 只声明 el-form 用到的两项
 */
interface FormViewModel {
  /**
   * 表单级配置
   */
  formConfig: {
    /**
     * 标签位置
     */
    position?: 'left' | 'right' | 'top';

    /**
     * 控件尺寸
     */
    size?: 'large' | 'default' | 'small';
  };

  /**
   * 组件列表
   */
  widgetList: FormViewWidget[];
}

const props = withDefaults(defineProps<{
  /** 表单渲染模型，含配置与组件列表 */
  form?: FormViewModel;
  /** 是否整表禁用 */
  disabled?: boolean;
}>(), {
  form: () => ({ formConfig: {}, widgetList: [] }),
  disabled: false,
});

// 表单级事件：mounted 渲染完成、destroyed 卸载、widget-event 所有组件事件的汇总出口
// 业务页面按客户需求做表单定制时直接监听，例：
//   <form-view :form="formJson" @widget-event="handleWidgetEvent" @mounted="handleFormMounted" />
//   function handleWidgetEvent(payload) {
//     // payload: { widget, type, code, label, eventName, value, showValue, oldValue, config }
//     if (payload.eventName === 'change' && payload.code === 'fieldXxx') { ... }
//   }
const emit = defineEmits<{
  'widget-event': [payload: WidgetEventPayload];
  mounted: [form: FormViewModel];
  destroyed: [form: FormViewModel];
}>();

/**
 * 获取自定义组件名称
 * @param widget 组件对象
 * @returns 组件名称
 */
function getFieldName(widget: FormViewWidget): string {
  return "custom-"+widget.type;
}

/**
 * 处理组件事件：先执行设计器配置的声明式动作，再把事件抛给业务页面做自定义逻辑
 * @param payload 标准事件对象，含 widget、eventName、value、oldValue 等
 */
function handleWidgetEvent(payload: WidgetEventPayload): void {
  runWidgetActions(payload.widget, payload.eventName, props.form.widgetList, props.disabled);
  emit('widget-event', payload);
}

onMounted(() => {
  emit('mounted', props.form);
});

onBeforeUnmount(() => {
  emit('destroyed', props.form);
});

</script>
<style scoped lang="scss">
.form-inline {
  width: 100%;
}
</style>
