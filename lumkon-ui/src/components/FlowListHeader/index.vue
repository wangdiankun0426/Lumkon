<template>
  <div class="flow-list-header">
    <div class="flow-list-header-left">
      <div class="flow-list-header-title">{{ props.title }}</div>
      <div
          v-if="props.subtitle"
          class="flow-list-header-subtitle"
      >{{ props.subtitle }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
interface Props {
  /**
   * 页面标题
   */
  title: string;

  /**
   * 页面副标题
   */
  subtitle?: string;
}

const props = withDefaults(defineProps<Props>(), {
  subtitle: '',
});
</script>

<style scoped lang="scss">
.flow-list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-sm $spacing-md;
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
</style>