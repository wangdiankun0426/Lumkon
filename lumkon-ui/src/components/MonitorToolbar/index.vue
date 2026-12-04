<template>
  <div class="monitor-toolbar">
    <el-select
      v-if="showNode"
      :model-value="nodeKey"
      class="monitor-toolbar__node"
      placeholder="请选择节点"
      @update:model-value="(value: string | number) => emit('update:nodeKey', value)"
    >
      <el-option
          v-if="allowAll"
          label="全部节点"
          value=""
      >
        <span class="monitor-toolbar__dot is-online"></span>
        <span>全部节点</span>
      </el-option>
      <el-option
        v-for="node in nodeList"
        :key="node.nodeKey"
        :label="node.nodeKey"
        :value="getNodeValue(node)"
        :disabled="!node.online"
      >
        <span
            class="monitor-toolbar__dot"
            :class="node.online ? 'is-online' : 'is-offline'"
        ></span>
        <span>{{ node.nodeKey }}</span>
        <span class="monitor-toolbar__state">{{ node.online ? '在线' : '离线' }}</span>
      </el-option>
    </el-select>
    <el-radio-group
      :model-value="range"
      size="small"
      @update:model-value="emitRange"
    >
      <el-radio-button
        v-for="option in RANGE_OPTIONS"
        :key="option.value"
        :value="option.value"
      >
        {{ option.label }}
      </el-radio-button>
    </el-radio-group>
  </div>
</template>

<script setup lang="ts">
import { RANGE_OPTIONS } from '@/utils/monitorUtil'
import type { MonitorNodeResult } from '@/api/monitor/monitor'

withDefaults(defineProps<{
  /** 是否显示节点选择下拉 */
  showNode?: boolean;
  /** 是否显示全部节点选项 */
  allowAll?: boolean;
  /** 节点列表 */
  nodeList?: MonitorNodeResult[];
  /** 当前选中节点 key */
  nodeKey?: string;
  /** 时间区间标识，对应 RANGE_OPTIONS */
  range?: string;
}>(), {
  showNode: true,
  allowAll: false,
  nodeList: () => [],
  nodeKey: '',
  range: '1h',
})

// 单选组与下拉回传的事件值为联合类型，父级按需取字符串
const emit = defineEmits<{
  'update:nodeKey': [value: string | number | boolean];
  'update:range': [value: string | number | boolean];
}>()

/**
 * el-option 的 value 类型不接受 undefined，nodeKey 后端列表必返，单点断言对齐
 * @param node 节点数据
 * @returns 节点 key
 */
function getNodeValue(node: MonitorNodeResult): string {
  return node.nodeKey as string;
}

/**
 * 单选组事件值声明含 undefined，实际选择只会回传选项值，透传前收口
 * @param value 单选组回传值
 */
function emitRange(value: string | number | boolean | undefined): void {
  emit('update:range', value as string | number | boolean);
}
</script>

<style scoped lang="scss">
.monitor-toolbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: $spacing-md;
  padding: $spacing-sm 0 $spacing-md;
  background-color: $app-bg-page;

  &__node {
    width: 260px;
  }

  &__dot {
    display: inline-block;
    width: 8px;
    height: 8px;
    margin-right: 6px;
    border-radius: 50%;

    &.is-online {
      background-color: $el-color-success;
    }

    &.is-offline {
      background-color: $el-color-info;
    }
  }

  &__state {
    float: right;
    color: $color-text-placeholder;
    font-size: 12px;
  }
}
</style>
