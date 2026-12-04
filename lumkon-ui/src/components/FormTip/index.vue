<template>
  <el-alert
      v-if="tipLines.length"
      type="info"
      :closable="false"
      show-icon
  >
    <template #title>
      <div class="form-tip">
        <div
            v-for="(tip, idx) in tipLines"
            :key="idx"
            :class="{ 'form-tip-warn': tip.warn }"
        >{{ tip.text }}</div>
      </div>
    </template>
  </el-alert>
</template>

<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  /**
   * 普通提示文案行
   */
  tips?: string[]

  /**
   * 警示提示文案行，渲染为警告色
   */
  warnTips?: string[]
}

const props = withDefaults(defineProps<Props>(), {
  tips: () => [],
  warnTips: () => []
})

/**
 * 提示行，文本与是否警示
 */
interface TipLine {
  /**
   * 提示文本
   */
  text: string

  /**
   * 是否警示色
   */
  warn: boolean
}

const tipLines = computed<TipLine[]>(() => {
  const lines: TipLine[] = props.tips.map(text => ({ text, warn: false }))
  props.warnTips.forEach(text => lines.push({ text, warn: true }))
  return lines
})
</script>

<style scoped lang="scss">
.form-tip {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  font-size: 12px;
  line-height: 1.6;
}

.form-tip-warn {
  color: $el-color-warning;
}
</style>
