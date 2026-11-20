<template>
  <el-alert v-if="tipLines.length" type="info" :closable="false" show-icon>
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

<script setup>
import { computed } from 'vue'

const props = defineProps({
  tips: { type: Array, default: () => [] },
  warnTips: { type: Array, default: () => [] }
})

const tipLines = computed(() => {
  const lines = props.tips.map(text => ({ text, warn: false }))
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
