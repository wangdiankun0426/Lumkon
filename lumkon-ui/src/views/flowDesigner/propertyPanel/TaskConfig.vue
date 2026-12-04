<template>
  <div class="task-config">
    <el-form-item
        label="节点任务"
        label-width="auto"
    >
      <el-button @click="addTask">
        <el-icon><Plus /></el-icon>添加任务
      </el-button>
    </el-form-item>
    <div
        v-for="(task, index) in nodeTasks"
        :key="index"
        class="task-item"
        :class="{ 'task-dragging': dragIndex === index }"
        draggable="true"
        @dragstart="handleDragStart(index)"
        @dragover.prevent
        @drop="handleDrop(index)"
        @dragend="dragIndex = null"
    >
      <div class="task-item-header">
        <span class="task-item-title"><el-icon><Rank /></el-icon>任务 {{ index + 1 }}</span>
        <el-button
            type="danger"
            text
            @click="removeTask(task)"
        >
          <el-icon>
            <Delete/>
          </el-icon>
        </el-button>
      </div>
      <el-form-item
          label="执行时机"
          label-width="66px"
      >
        <el-select v-model="task.executeType">
          <el-option
              label="节点开始执行"
              :value="1"
          />
          <el-option
              label="节点结束执行"
              :value="2"
          />
        </el-select>
      </el-form-item>
      <el-form-item
          label="任务模板"
          label-width="66px"
      >
        <el-select
            v-model="task.taskTemplateId"
            placeholder="请选择任务模板"
            @change="handleTemplateChange(task)"
        >
          <el-option
              v-for="template in templateList"
              :key="template.id"
              :label="template.name"
              :value="template.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item
          v-for="param in task.params"
          :key="param.code"
          :label="param.name"
          label-width="66px">
        <var-field
            clearable
            v-if="param.type === 2"
            v-model="param.value"
            placeholder="点击选择变量"
        />
        <el-input
            v-else
            v-model="param.value"
            :placeholder="'请输入' + param.name"
        />
      </el-form-item>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { pageTaskTemplateListAPI, listTaskTemplateParamAPI } from '@/api/task/template'
import { Delete } from "@element-plus/icons-vue";
import { isOk } from '@/types/api'
import type { FlowNode, FlowNodeTask } from '@/views/flowDesigner/nodes/index'
import VarField from '../var/VarField.vue'

defineOptions({ name: 'TaskConfig' })

/** 任务模板下拉项：后端行必有 id，映射时收口供 el-option 绑定 */
type TemplateOption = {
  /** 模板 id */
  id: number;
  /** 模板名称 */
  name?: string;
}

const props = defineProps<{
  // 当前节点
  node: FlowNode;
  // 全部节点任务配置（直接原地修改，随保存流程提交）
  tasks: FlowNodeTask[];
}>()

const templateList = ref<TemplateOption[]>([])
// 拖拽排序：当前节点任务列表中被拖拽项的索引
const dragIndex = ref<number | null>(null)

// 当前节点的任务配置
const nodeTasks = computed(() => props.tasks.filter(task => task.nodeId === props.node.id))

/**
 * 查询任务模板列表
 */
const loadTemplateList = () => {
  pageTaskTemplateListAPI({ pageNo: 1, pageSize: 100 }).then(res => {
    if (isOk(res) && res.data) {
      templateList.value = (res.data.rows || []).map(item => ({ id: item.id ?? 0, name: item.name }))
    }
  }).catch(() => {})
}
loadTemplateList()

/**
 * 添加任务配置
 */
const addTask = () => {
  props.tasks.push({ nodeId: props.node.id, taskTemplateId: '', taskTemplateName: '', executeType: 1, sort: props.tasks.filter(task => task.nodeId === props.node.id).length + 1, params: [] })
}

/**
 * 删除任务配置
 * @param task 任务配置
 */
const removeTask = (task: FlowNodeTask) => {
  const index = props.tasks.indexOf(task)
  if (index > -1) {
    props.tasks.splice(index, 1)
  }
}

/**
 * 拖拽开始
 * @param index 当前节点任务列表中的索引
 */
const handleDragStart = (index: number) => {
  dragIndex.value = index
}

/**
 * 拖拽放下：将拖拽任务移动到目标位置（操作全局任务配置数组）
 * @param index 当前节点任务列表中的目标索引
 */
const handleDrop = (index: number) => {
  if (dragIndex.value === null || dragIndex.value === index) {
    dragIndex.value = null
    return
  }
  const fromTask = nodeTasks.value[dragIndex.value]
  const targetTask = nodeTasks.value[index]
  if (!fromTask || !targetTask) return
  const fromIndex = props.tasks.indexOf(fromTask)
  const targetIndex = props.tasks.indexOf(targetTask)
  if (fromIndex > -1 && targetIndex > -1) {
    props.tasks.splice(fromIndex, 1)
    props.tasks.splice(targetIndex, 0, fromTask)
  }
  dragIndex.value = null
}

/**
 * 任务模板切换后重新加载模板参数
 * @param task 任务配置
 */
const handleTemplateChange = (task: FlowNodeTask) => {
  const template = templateList.value.find(item => item.id === task.taskTemplateId)
  task.taskTemplateName = template?.name ?? ''
  task.params = []
  if (!task.taskTemplateId) {
    return
  }
  listTaskTemplateParamAPI({ templateId: task.taskTemplateId }).then(res => {
    if (isOk(res) && res.data) {
      task.params = res.data.map(item => ({
        code: item.code,
        name: item.name,
        type: item.type,
        value: ''
      }))
    }
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.task-config {
  width: 100%;
}

.task-item {
  padding: 8px;
  margin-bottom: 8px;
  border: 1px solid $border-color-light;
  border-radius: 4px;
  background: $app-bg-sub;
  cursor: move;

  &.task-dragging {
    opacity: 0.5;
    border-style: dashed;
  }

  .task-item-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 4px;
    font-size: 13px;
    font-weight: 600;
    color: $color-text-primary;

    .task-item-title {
      display: flex;
      align-items: center;
      gap: 4px;
      font-weight: 400;
      color: $color-text-secondary;
    }
  }
}
</style>
