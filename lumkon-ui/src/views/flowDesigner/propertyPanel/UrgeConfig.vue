<template>
  <div class="urge-config">
    <el-form-item label="定时催办">
      <el-switch
          :model-value="node.urgeEnabled === true"
          active-text="开启"
          inactive-text="关闭"
          @change="handleEnabledChange"
      />
    </el-form-item>
    <el-form-item
        v-if="node.urgeEnabled === true"
        label="催办间隔"
    >
      <el-input-number
          :model-value="node.urgeInterval || 8"
          :min="1"
          :max="720"
          :step="1"
          controls-position="right"
          @change="handleIntervalChange"
      />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">
import type { FlowNode } from '@/views/flowDesigner/nodes/index'

defineOptions({ name: 'UrgeConfig' })

const props = defineProps<{
  /** 当前节点，催办配置原地写回 */
  node: FlowNode;
}>()

/**
 * 切换定时催办开关，开启时写入默认间隔
 * @param val 开关回调值，绑定值为布尔故断言回布尔
 */
function handleEnabledChange(val: boolean | string | number): void {
  props.node.urgeEnabled = val as boolean
  if (val && !props.node.urgeInterval) {
    props.node.urgeInterval = 8
  }
}

/**
 * 修改催办间隔
 * @param val 间隔值，清空时为 undefined
 */
function handleIntervalChange(val: number | undefined): void {
  props.node.urgeInterval = val || 8
}
</script>

<style scoped lang="scss">
.urge-config {
  width: 100%;
}
</style>
