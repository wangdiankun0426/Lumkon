<template>
  <el-tabs v-model="activeName">
    <el-tab-pane name="componentSetting">
      <template #label>
        <span>组件设置</span>
      </template>
      <component
          v-if="widget"
          :is="getFieldSettingName(widget)"
          :key="widget.config.code"
          :config="widget.config"
      />
      <!--事件配置对所有组件类型同构，统一挂在选择的具体设置组件之后；key 加前缀避免与上面的组件同 key-->
      <widget-event-panel
          v-if="widget"
          :key="'event-' + widget.config.code"
          :widget="widget"
          :widget-list="props.designer.widgetList"
      />
    </el-tab-pane>
    <el-tab-pane name="formSetting">
      <template #label>
        <span>表单设置</span>
      </template>
      <el-form
          v-if="formConfig"
          label-width="auto"
      >
        <el-form-item
            label="对齐方式"
            label-position="right"
        >
          <el-radio-group v-model="formConfig.position">
            <el-radio-button value="left">靠左</el-radio-button>
            <el-radio-button value="right">靠右</el-radio-button>
            <el-radio-button value="top">靠上</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item
            label="组件大小"
            label-position="right"
        >
          <el-radio-group v-model="formConfig.size">
            <el-radio-button value="large">较大</el-radio-button>
            <el-radio-button value="default">默认</el-radio-button>
            <el-radio-button value="small">较小</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
    </el-tab-pane>
  </el-tabs>
</template>
<script setup lang="ts">
import {computed, ref} from 'vue';
import WidgetEventPanel from './widgetEventPanel.vue';
import type { DesignerState, FormWidget } from '../formSchema';

const props = defineProps<{
  designer: DesignerState;
}>()
const activeName = ref('componentSetting');
const selectedId = computed(() => props.designer.selectedId);
const widget = computed(() => selectedId.value === null ? null : props.designer.widgetList[selectedId.value] || null);
const formConfig = computed(() => props.designer.formConfig);

/**
 * 获取自定义组件配置组件名称
 * @param widget 选中组件
 * @returns 设置组件注册名
 */
function getFieldSettingName(widget: FormWidget): string {
  return "custom-"+widget.type+"-setting";
}
</script>
<style scoped lang="scss">
// 设置面板内的表单标签不加粗（覆盖全局 600 加粗，仅限设计器右侧面板）
:deep(.el-form-item__label) {
  font-weight: 400 !important;
}
</style>
