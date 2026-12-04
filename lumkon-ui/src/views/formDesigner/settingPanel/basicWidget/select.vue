<template>
  <el-form label-width="auto">
    <el-form-item label="字段名">
      <el-input
          v-model="props.config.code"
          readonly
      />
    </el-form-item>
    <el-form-item label="标题">
      <el-input
          v-model="props.config.label"
          clearable
      />
    </el-form-item>
    <el-form-item label="表单栅格">
      <el-slider
          v-model="props.config.width"
          :step="4"
          show-stops
          :min="0"
          :max="24"
      />
    </el-form-item>
    <el-form-item label="占位内容">
      <el-input v-model="props.config.placeholder" />
    </el-form-item>
    <el-form-item label="是否必填">
      <el-switch v-model="props.config.required" />
    </el-form-item>
    <el-form-item label="是否禁用">
      <el-switch v-model="props.config.disabled" />
    </el-form-item>
    <el-form-item label="是否隐藏">
      <el-switch v-model="props.config.hidden" />
    </el-form-item>
    <el-divider>
      选项
    </el-divider>
    <div v-for="(option, index) in props.config.options">
      <el-input
          v-model="option.value"
          placeholder="选项值"
          style="width: 70px; margin-right: 10px"
      />
      <span style="font-size: 20px">:</span>
      <el-input
          v-model="option.label"
          placeholder="选项标签"
          style="width: 150px; margin-left: 10px; margin-right: 10px"
      />
      <el-button
          text
          @click="handleDeleteOption(index)">
        <el-icon><Delete /></el-icon>
      </el-button>
    </div>
    <el-button
        text
        @click="handleAddOption">
      <el-icon><Plus /></el-icon>&nbsp;添加
    </el-button>
  </el-form>
</template>
<script setup lang="ts">
import type { WidgetConfig } from '../../formSchema';

defineOptions({
  name: "customSelectSetting"
});

/**
 * 设置面板编辑的选项行：值与文案按字符串编辑，历史布尔值经 el-input 转为字符串回显
 */
interface SettingOption {
  /**
   * 选项值
   */
  value?: string;

  /**
   * 展示文案
   */
  label?: string;

  /**
   * 其他扩展字段
   */
  [key: string]: unknown;
}

/**
 * 设置面板消费配置：选项类必填项，radio/select 种子与校验均保证存在
 */
interface SelectSettingConfig extends WidgetConfig {
  /**
   * 选项列表
   */
  options: SettingOption[];
}

const props = defineProps<{
  config: SelectSettingConfig;
}>()

/**
 * 删除选项
 * @param index 选项下标
 */
function handleDeleteOption(index: number): void {
  props.config.options.splice(index, 1);
}

/**
 * 添加选项
 */
function handleAddOption(): void {
  const option = {
    value: "",
    label: "",
  };
  props.config.options.push(option);
}

</script>
