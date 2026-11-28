<template>
  <image class="icon-img" src="/static/icons/workflow.png" :style="iconStyle" mode="aspectFit"/>
</template>

<script setup lang="ts">
import { computed } from "vue"
import type { CSSProperties } from "vue"

interface Props {
  /**
   * 图标边长，单位 px
   */
  size?: number
}

const props = withDefaults(defineProps<Props>(), {
  size: 44
})

const iconStyle = computed<CSSProperties>(() => ({
  width: props.size + "px",
  height: props.size + "px",
  flexShrink: 0,
  display: "block"
}))
</script>
