<template>
  <div
      v-if="instances && instances.length"
      class="workflow-instance-list"
  >
    <div
        v-for="item in instances"
        :key="item.objId"
        class="workflow-instance-item"
        @click="openDetail(item)"
    >
      <el-icon class="workflow-instance-icon"><Connection /></el-icon>
      <div class="workflow-instance-content">
        <div class="workflow-instance-name">{{ item.objName || '工作流实例' }}</div>
        <div class="workflow-instance-desc">查看运行状态与节点详情</div>
      </div>
      <el-icon class="workflow-instance-arrow"><ArrowRight /></el-icon>
    </div>
    <wf-instance-detail-dialog
        v-model="detailVisible"
        :instance-id="currentInstanceId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Connection, ArrowRight } from '@element-plus/icons-vue'
import WfInstanceDetailDialog from '@/components/WfInstanceDetailDialog/index.vue'
import type { ChatMsgAttRow } from '@/api/chat/msg'

withDefaults(defineProps<{
  // 工作流实例附件列表，元素对齐 ChatMsgAttRow，objId 为实例id
  instances?: ChatMsgAttRow[]
}>(), {
  instances: () => []
})

const detailVisible = ref<boolean>(false)
const currentInstanceId = ref<number | null>(null)

/**
 * 打开工作流实例实时详情
 * @param item 工作流实例附件
 */
function openDetail(item: ChatMsgAttRow): void {
  if (!item || !item.objId) {
    return
  }
  currentInstanceId.value = item.objId
  detailVisible.value = true
}
</script>

<style scoped lang="scss">
.workflow-instance-list {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  margin-top: $spacing-sm;
  padding-top: $spacing-sm;
  border-top: 1px solid $border-color-light;
}

.workflow-instance-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding: $spacing-sm;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  background-color: $bg-card;
  cursor: pointer;
  transition: $transition-fast;

  &:hover {
    border-color: $color-primary;
  }
}

.workflow-instance-icon {
  flex-shrink: 0;
  color: $color-primary;
}

.workflow-instance-content {
  flex: 1;
  min-width: 0;
}

.workflow-instance-name {
  overflow: hidden;
  color: $color-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workflow-instance-desc {
  color: $color-text-secondary;
}

.workflow-instance-arrow {
  flex-shrink: 0;
  color: $color-text-secondary;
}
</style>
