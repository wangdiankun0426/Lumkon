<template>
  <div class="flow-list-header">
    <div class="flow-list-header-left">
      <div class="flow-list-header-title">{{ props.title }}</div>
      <div
          v-if="props.subtitle"
          class="flow-list-header-subtitle"
      >{{ props.subtitle }}</div>
    </div>
    <div class="flow-list-header-right">
      <el-input
          class="flow-list-header-search"
          :model-value="props.modelValue"
          :prefix-icon="Search"
          placeholder="搜索流程标题或编号"
          clearable
          @update:model-value="handleInput"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { Search } from '@element-plus/icons-vue';

interface Props {
  /**
   * 页面标题
   */
  title: string;

  /**
   * 页面副标题
   */
  subtitle?: string;

  /**
   * 关键词检索值
   */
  modelValue?: string;
}

const props = withDefaults(defineProps<Props>(), {
  subtitle: '',
  modelValue: '',
});

const emit = defineEmits<{
  /**
   * 同步关键词输入值
   */
  'update:modelValue': [value: string];

  /**
   * 关键词输入，交由页面做防抖查询
   */
  search: [value: string];
}>();

/**
 * 同步输入值并抛出检索事件
 * @param value 输入框当前值
 */
function handleInput(value: string): void {
  emit('update:modelValue', value);
  emit('search', value);
}
</script>

<style scoped lang="scss">
.flow-list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-xl;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.flow-list-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.flow-list-header-title {
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.flow-list-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.flow-list-header-right {
  display: flex;
  align-items: center;
}

.flow-list-header-search {
  width: 300px;
}
</style>