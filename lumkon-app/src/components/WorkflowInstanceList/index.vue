<template>
  <view
      v-if="instances && instances.length"
      class="workflow-instance-list"
  >
    <view
        v-for="item in instances"
        :key="item.objId"
        class="workflow-instance-item"
        @click="openDetail(item)"
    >
      <up-icon
          name="file-text-fill"
          size="18"
          :color="iconColor"
      ></up-icon>
      <view class="workflow-instance-content">
        <text class="workflow-instance-name">{{ item.objName || '工作流实例' }}</text>
        <text class="workflow-instance-desc">查看运行状态与节点详情</text>
      </view>
      <up-icon
          name="arrow-right"
          size="14"
          :color="arrowColor"
      ></up-icon>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ChatMsgAttRow } from '@/api/chat/msg'
import { useTheme } from '@/utils/useTheme'
import { getHeaderIconColor, getTertiaryColor } from '@/utils/themeUtil'

interface Props {
  /**
   * 工作流实例附件列表
   */
  instances?: ChatMsgAttRow[]
}

withDefaults(defineProps<Props>(), {
  instances: () => []
})

const { isDark } = useTheme()
const iconColor = computed(() => getHeaderIconColor(isDark.value))
const arrowColor = computed(() => getTertiaryColor(isDark.value))

/**
 * 跳转工作流实例实时详情
 * @param item 工作流实例附件
 */
function openDetail(item: ChatMsgAttRow) {
  if (!item || !item.objId) {
    return
  }
  uni.navigateTo({ url: '/pages/llm/wfInstanceDetail?id=' + item.objId })
}
</script>

<style scoped lang="scss">
.workflow-instance-list {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  margin-top: $spacing-sm;
  padding-top: $spacing-sm;
  border-top: 1px solid $app-border-light;
}

.workflow-instance-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding: $spacing-sm;
  border: 1px solid $app-border-light;
  border-radius: $radius-md;
  background-color: $app-bg-card;
}

.workflow-instance-content {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.workflow-instance-name {
  overflow: hidden;
  font-size: $font-size-sm;
  color: $app-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workflow-instance-desc {
  font-size: $font-size-caption;
  color: $app-text-secondary;
}
</style>
