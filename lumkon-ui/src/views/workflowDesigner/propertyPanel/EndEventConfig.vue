<template>
  <div class="end-event-config">
    <el-divider>输出声明</el-divider>
    <el-form-item label="输出结果">
      <div class="map-list">
        <el-button
            type="primary"
            link
            size="small"
            class="map-add"
            @click="addOutput"
        >添加输出</el-button>
        <div
            v-for="(item, index) in form.config.outputs"
            :key="index"
            class="map-row"
        >
          <el-input
              v-model="item.key"
              class="map-name"
              placeholder="键名"
              clearable
              @change="emit('update')"
          />
          <var-field
              v-model="item.value"
              class="map-value"
              placeholder="点击选择变量"
              clearable
              @change="emit('update')"
          />
          <el-button
              type="danger"
              link
              size="small"
              @click="removeOutput(index)"
          >删除</el-button>
        </div>
      </div>
    </el-form-item>
    <el-divider>输出数据</el-divider>
    <div
        v-for="b in outputVar"
        :key="b.value"
        class="var-row"
    >
      <span class="var-label">{{ b.label }}</span>
      <code
          class="var-code"
          :title="b.value"
          v-text="b.value"
      ></code>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VarField from '../var/VarField.vue'
import { getNodeOutputs } from '../nodes/index'
import type { WfFormModel, WfNodeOutput } from '../nodes/index'

const props = defineProps<{ form: WfFormModel }>()
const emit = defineEmits<{ update: [] }>()

if (!Array.isArray(props.form.config.outputs)) {
  props.form.config.outputs = []
}

const outputVar = computed<WfNodeOutput[]>(() => getNodeOutputs(props.form))

function addOutput(): void {
  const rows = props.form.config.outputs || []
  rows.push({ key: '', value: '' })
  props.form.config.outputs = rows
  emit('update')
}

function removeOutput(index: number): void {
  props.form.config.outputs?.splice(index, 1)
  emit('update')
}
</script>

<style scoped lang="scss">
.map-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.map-add {
  align-self: flex-end;
}

.map-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.map-name {
  width: 120px;
  flex-shrink: 0;
}

.map-value {
  flex: 1;
}

.var-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px;
  .var-label {
    flex-shrink: 0;
    font-size: 13px;
    color: $color-text-primary;
  }
  .var-code {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    color: $app-primary;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
</style>